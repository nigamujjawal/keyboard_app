package com.uj.desh.keyboard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.inputmethodservice.InputMethodService
import android.util.Log
import android.os.Build
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.compose.runtime.mutableStateListOf
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import android.content.ClipDescription
import android.net.Uri
import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*

private const val TAG = "DeshKeyboard"

class DeshKeyboardService : InputMethodService() {

    companion object {
        @Volatile
        var instance: DeshKeyboardService? = null
    }

    private var lifecycleOwner: Any? = null
    private val viewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private var composeView: ComposeView? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    // ...existing code...
    private lateinit var inputLogicHandler: InputLogicHandler
    private val currentSuggestions = mutableStateListOf<String>()
    
    // Speech to Text
    private var speechToTextHandler: SpeechToTextHandler? = null
    private lateinit var voiceViewModel: VoiceViewModel
    private lateinit var promotedViewModel: PromotedSuggestionViewModel
    private lateinit var locationViewModel: LocationViewModel
    private lateinit var locationRepository: LocationRepository

    private var pendingGifUri: Uri? = null
    private var pendingGifDesc: String? = null
    private var pendingLocationMessage: String? = null

    private lateinit var textStickerViewModel: TextStickerViewModel
    private lateinit var shayariViewModel: ShayariViewModel
    private lateinit var jokesViewModel: JokesViewModel
    private lateinit var clipboardHistoryViewModel: ClipboardHistoryViewModel
    private lateinit var recentEmojiViewModel: RecentEmojiViewModel
    private var isTextStickerActive by mutableStateOf(false)



    private val locationReadyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.uj.desh.LOCATION_READY") {
                handleShareLocation()
            }
        }
    }

    private val gifResultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.uj.desh.GIF_READY" || SharedState.isNewGifAvailable) {
                val uri: Uri? = intent?.data ?: SharedState.pendingGifUri
                if (uri != null) {
                    processIncomingGif(uri)
                }
            }
        }
    }

    private fun processIncomingGif(uri: Uri) {
        Log.i(TAG, "!!! PROCESSING INCOMING GIF: $uri !!!")
        
        scope.launch(Dispatchers.IO) {
            try {
                // Use external cache dir if available, as some apps (WhatsApp) handle it better
                val targetDir = externalCacheDir ?: cacheDir
                val fileName = "captured_gif_${System.currentTimeMillis()}.gif"
                val sharedFile = File(targetDir, fileName)
                
                // Copy the GIF to a stable location for FileProvider
                if (uri.scheme == "file") {
                    val srcFile = File(uri.path ?: "")
                    if (srcFile.exists()) {
                        srcFile.inputStream().use { input ->
                            FileOutputStream(sharedFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    } else {
                        Log.e(TAG, "Source file does not exist: $uri")
                        return@launch
                    }
                } else if (uri.scheme == "content") {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(sharedFile).use { output ->
                            input.copyTo(output)
                        }
                    } ?: run {
                        Log.e(TAG, "Failed to open input stream for content URI: $uri")
                        return@launch
                    }
                }

                if (!sharedFile.exists() || sharedFile.length() == 0L) {
                    Log.e(TAG, "Failed to copy GIF to shared file")
                    return@launch
                }

                val sharedUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    sharedFile
                )

                withContext(Dispatchers.Main) {
                    if (currentInputConnection != null) {
                        Log.i(TAG, "InputConnection available - committing now!")
                        commitLocalGifWithRetry(sharedUri, "Captured GIF")
                    } else {
                        Log.i(TAG, "InputConnection null - forcing keyboard show")
                        pendingGifUri = sharedUri
                        pendingGifDesc = "Captured GIF"
                        
                        // Force the keyboard to appear IMMEDIATELY
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            requestShowSelf(0)
                        }
                        
                        // Also try a direct retry loop in case requestShowSelf is delayed
                        commitLocalGifWithRetry(sharedUri, "Captured GIF")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process GIF: ${e.message}", e)
            }
        }
    }



    override fun onCreate() {
        super.onCreate()
        instance = this
        FileManager.cleanTempGifs(this)
        // Initialize lifecycleOwner here - try-catch for safety
        try {
            lifecycleOwner = Class.forName("com.uj.desh.keyboard.KeyboardLifecycleOwner")
                .getDeclaredConstructor().newInstance()
            lifecycleOwner?.javaClass?.getMethod("onCreate")?.invoke(lifecycleOwner)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize lifecycleOwner: ${e.message}")
        }

        promotedViewModel = PromotedSuggestionViewModel()
        voiceViewModel = VoiceViewModel()
        locationRepository = LocationRepository(this)
        locationViewModel = LocationViewModel(locationRepository)
        textStickerViewModel = TextStickerViewModel()
        shayariViewModel = ShayariViewModel()
        jokesViewModel = JokesViewModel()
        clipboardHistoryViewModel = ClipboardHistoryViewModel(this)
        recentEmojiViewModel = RecentEmojiViewModel(this)

        inputLogicHandler = InputLogicHandler(
            context = this,
            onUpdateSuggestions = { suggestions ->
                currentSuggestions.clear()
                currentSuggestions.addAll(suggestions)
            },
            onUpdateQuery = { query ->
                promotedViewModel.searchQuery = query
                textStickerViewModel.inputText = query
            }
        )
        
        // Register the receiver for captured GIFs - streamlined registration
        val gifFilter = IntentFilter("com.uj.desh.GIF_READY")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(gifResultReceiver, gifFilter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(gifResultReceiver, gifFilter)
        }
        
        val locFilter = IntentFilter("com.uj.desh.LOCATION_READY")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(locationReadyReceiver, locFilter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(locationReadyReceiver, locFilter)
        }
        Log.i(TAG, "!!! Location system initialized !!!")
        Log.i(TAG, "!!! GIF communication system initialized !!!")

        speechToTextHandler = SpeechToTextHandler(this).apply {
            setCallback(object : SpeechToTextCallback {
                override fun onSpeechResult(result: String) {
                    inputLogicHandler.commitFinalText(result)
                    // Auto-restart for continuous listening if view is still open
                    if (voiceViewModel.isVoiceVisible) {
                        scope.launch {
                            // Fast restart to keep it seamless
                            delay(200) 
                            if (voiceViewModel.isVoiceVisible) {
                                // DO NOT change state to IDLE/PROCESSING here, keep it LISTENING in UI
                                speechToTextHandler?.startListening()
                            }
                        }
                    } else {
                        voiceViewModel.onStateChange(STTState.IDLE)
                    }
                }

                override fun onSpeechError(error: String) {
                    // Automatically restart for common temporary timeout or match errors in continuous mode
                    val isRecoverable = error.contains("timeout", ignoreCase = true) || 
                                      error.contains("No match", ignoreCase = true) ||
                                      error.contains("Network", ignoreCase = true)

                    if (voiceViewModel.isVoiceVisible && isRecoverable) {
                        scope.launch {
                            delay(200)
                            if (voiceViewModel.isVoiceVisible) {
                                speechToTextHandler?.startListening()
                            }
                        }
                    } else {
                        voiceViewModel.setError(error)
                        inputLogicHandler.setPartialText("")
                        Log.e(TAG, "Speech Error: $error")
                    }
                }

                override fun onListeningStarted() {
                    // Only update if we aren't already listening (prevents UI flicker)
                    if (voiceViewModel.voiceState != STTState.LISTENING) {
                        voiceViewModel.onStateChange(STTState.LISTENING)
                    }
                }

                override fun onListeningEnded() {
                    // If we are in continuous mode, don't show "Processing" unless it's a manual stop
                    if (voiceViewModel.isVoiceVisible) {
                        // Keep it looking like it's listening to the user
                    } else if (voiceViewModel.voiceState == STTState.LISTENING) {
                        voiceViewModel.onStateChange(STTState.PROCESSING)
                    }
                }

                override fun onPartialResults(partial: String) {
                    voiceViewModel.updatePartialText(partial)
                    inputLogicHandler.setPartialText(partial)
                }
                
                override fun onRmsChanged(rmsdB: Float) {
                    voiceViewModel.updateVolume(rmsdB)
                }
            })
        }

        window.window?.decorView?.let { decorView ->
            if (lifecycleOwner != null) {
                try {
                    decorView.setViewTreeLifecycleOwner(lifecycleOwner as androidx.lifecycle.LifecycleOwner)
                    decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                    decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner as androidx.savedstate.SavedStateRegistryOwner)
                    Log.d(TAG, "✅ DecorView owners set in onCreate")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set decor view owners: ${e.message}")
                }
            }
        }

        // Clipboard listener
        val clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboardManager.addPrimaryClipChangedListener {
            val clip = clipboardManager.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).text?.toString()?.let { 
                    clipboardHistoryViewModel.addClip(it)
                }
            }
        }
        
        Log.i(TAG, "!!! Clipboard history tracking enabled !!!")
    }

    override fun onCreateInputView(): View {
        lifecycleOwner?.javaClass?.getMethod("onResume")?.invoke(lifecycleOwner)

        window.window?.decorView?.let { decorView ->
            if (lifecycleOwner != null) {
                try {
                    decorView.setViewTreeLifecycleOwner(lifecycleOwner as androidx.lifecycle.LifecycleOwner)
                    decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                    decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner as androidx.savedstate.SavedStateRegistryOwner)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set decorView owners: ${e.message}")
                }
            }
        }

        composeView = ComposeView(this).apply {
            if (lifecycleOwner != null) {
                try {
                    setViewTreeLifecycleOwner(lifecycleOwner as androidx.lifecycle.LifecycleOwner)
                    setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                    setViewTreeSavedStateRegistryOwner(lifecycleOwner as androidx.savedstate.SavedStateRegistryOwner)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set compose view owners: ${e.message}")
                }
            }

            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnDetachedFromWindow
            )

            setContent {
                DeshKeyboardUIScreen(
                    onKeyPress = { key: String -> inputLogicHandler.handleText(key) },
                    onDelete = { inputLogicHandler.handleDelete() },
                    onSpace = { inputLogicHandler.handleSpace() },
                    onEnter = { inputLogicHandler.handleEnter() },
                    suggestions = currentSuggestions,
                    onSuggestionClick = { suggestion -> inputLogicHandler.handleSuggestionSelection(suggestion) },
                    onCommitContent = { uri, desc, mime -> handleGifCommit(uri, desc, mime) },
                    onMicClick = { handleVoiceClick() },
                    onCreateGifClick = { launchGifCapture() },
                    onShareLocationClick = { handleShareLocation() },
                    promotedViewModel = promotedViewModel,
                    textStickerViewModel = textStickerViewModel,
                    isTextStickerActive = isTextStickerActive,
                    onTextStickerToggle = { isTextStickerActive = it },
                    shayariViewModel = shayariViewModel,
                    jokesViewModel = jokesViewModel,
                    clipboardHistoryViewModel = clipboardHistoryViewModel,
                    recentEmojiViewModel = recentEmojiViewModel
                )
            }
        }

        Log.d(TAG, "✅ Keyboard view created")
        return composeView!!
    }

    private fun handleTextStickerCommit(uri: Uri, description: String, mimeType: String) {
        Log.i(TAG, "📝 Text Sticker received: $uri ($mimeType)")

        val editorInfo = currentInputEditorInfo ?: return

        val mimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        Log.d(TAG, "Editor supports: ${mimeTypes.joinToString()}, sending: $mimeType")

        scope.launch(Dispatchers.IO) {
            try {
                // Prepare the sticker file for delivery
                val ext = if (mimeType.contains("png")) "png" else "webp"
                val outDir = File(filesDir, "shared_media").apply { mkdirs() }
                val handoverFile = File(outDir, "text_sticker_${System.currentTimeMillis()}.$ext")

                // Copy the sticker to the shared location
                val inputStream = try {
                    if (uri.scheme == "content" || uri.scheme == "android.resource") {
                        contentResolver.openInputStream(uri)
                    } else if (uri.scheme == "file") {
                        File(uri.path ?: "").inputStream()
                    } else {
                        URL(uri.toString()).openStream()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open sticker stream: ${e.message}")
                    null
                }

                inputStream?.use { input ->
                    FileOutputStream(handoverFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (!handoverFile.exists() || handoverFile.length() == 0L) {
                    Log.e(TAG, "Sticker file preparation failed")
                    return@launch
                }

                val finalUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    handoverFile
                )

                withContext(Dispatchers.Main) {
                    // Store for recovery if focus is lost
                    getSharedPreferences("media_prefs", MODE_PRIVATE).edit()
                        .putString("latest_media_uri", finalUri.toString())
                        .putString("latest_media_mime", mimeType)
                        .putBoolean("has_new_media", true)
                        .apply()

                    commitLocalGifWithRetry(finalUri, description, mimeType)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Text sticker delivery error: ${e.message}")
            }
        }
    }
    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleOwner?.javaClass?.getMethod("onResume")?.invoke(lifecycleOwner)
        inputLogicHandler.setInputConnection(currentInputConnection)
        promotedViewModel.currentPackageName = info?.packageName ?: ""

        // ─── GIF & Sticker Recovery Logic (IMMEDIATE) ───
        val prefs = getSharedPreferences("media_prefs", MODE_PRIVATE) // Unified media prefs
        val hasNewMedia = prefs.getBoolean("has_new_media", false)
        
        if (hasNewMedia || pendingGifUri != null) {
            val uriStr = if (hasNewMedia) prefs.getString("latest_media_uri", null) else null
            val mimeType = if (hasNewMedia) prefs.getString("latest_media_mime", "image/gif") else "image/gif"
            val desc = if (hasNewMedia) "Sticker/GIF" else (pendingGifDesc ?: "Captured Media")
            
            // Clear all flags immediately to avoid double processing
            prefs.edit().putBoolean("has_new_media", false).remove("latest_media_uri").remove("latest_media_mime").apply()
            
            val uriToProcess = if (uriStr != null) Uri.parse(uriStr) else pendingGifUri
            
            if (uriToProcess != null) {
                Log.i(TAG, "!!! Delivering Pending Media ($mimeType) on focus !!!")
                commitLocalGifWithRetry(uriToProcess, desc, mimeType ?: "image/gif")
                pendingGifUri = null
            }
        }


        // ─── Location Recovery Logic (IMMEDIATE) ───
        pendingLocationMessage?.let { message ->
            Log.d(TAG, "Delivering pending location message on focus")
            scope.launch {
                delay(600) // Give app more time to focus
                inputLogicHandler.handleText(message)
                delay(100)
                inputLogicHandler.handleEnter()
            }
            pendingLocationMessage = null
        }
    }


    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        
        // If the selection has changed and it's not where we expect the composing text to be,
        // we should reset our internal composing state to prevent jumping.
        // candidatesStart/End at -1 means there's no active composing region in the editor.
        if (candidatesStart == -1 && candidatesEnd == -1) {
            inputLogicHandler.resetComposingState()
        }

        window.window?.decorView?.let { decorView ->
            if (lifecycleOwner != null) {
                try {
                    decorView.setViewTreeLifecycleOwner(lifecycleOwner as androidx.lifecycle.LifecycleOwner)
                    decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                    decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner as androidx.savedstate.SavedStateRegistryOwner)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set decorView owners: ${e.message}")
                }
            }
        }
    }


    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        lifecycleOwner?.javaClass?.getMethod("onPause")?.invoke(lifecycleOwner)
        inputLogicHandler.setInputConnection(null)
    }

    private fun commitLocalGifWithRetry(localUri: Uri, description: String, mimeType: String = "image/gif") {
        scope.launch {
            var attempts = 0
            // ✅ For WebP stickers, try only once with instant send
            val maxAttempts = if (mimeType == "image/webp") 1 else 10
            var success = false

            while (attempts < maxAttempts && !success) {
                attempts++
                val ic = currentInputConnection
                val editorInfo = currentInputEditorInfo

                if (ic == null || editorInfo == null) {
                    if (mimeType == "image/webp") {
                        // ✅ For stickers, don't wait - try immediately
                        Log.w(TAG, "⚠️ WebP Sticker: App not focused, attempting send anyway...")
                        delay(100)  // Minimal delay for WebP stickers
                    } else {
                        Log.w(TAG, "Attempt $attempts: Waiting for app focus...")
                        delay(1000)
                    }
                    continue
                }

                try {
                    val ctx = applicationContext
                    val finalUri = if (localUri.scheme == "file") {
                        val file = File(localUri.path!!)
                        FileProvider.getUriForFile(ctx, "com.uj.desh.fileprovider", file)
                    } else {
                        localUri
                    }

                    // Grant permission to target app
                    val targetPackage = editorInfo.packageName
                    if (targetPackage != null) {
                        try {
                            ctx.grantUriPermission(targetPackage, finalUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } catch (e: Exception) {
                            Log.e(TAG, "Permission grant failed: ${e.message}")
                        }
                    }

                    // ✅ Use correct MIME type for text stickers
                    val finalMimeType = when {
                        mimeType == "image/gif" -> "image/gif"
                        mimeType == "image/png" -> "image/png"
                        mimeType == "image/webp" -> "image/webp"
                        else -> "image/*"
                    }

                    val contentInfo = InputContentInfoCompat(
                        finalUri,
                        ClipDescription(description, arrayOf(finalMimeType)),
                        null
                    )

                    val result = InputConnectionCompat.commitContent(
                        ic,
                        editorInfo,
                        contentInfo,
                        InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                        null
                    )

                    if (result) {
                        Log.d(TAG, "✅ Content committed successfully: $mimeType")
                        success = true
                        withContext(Dispatchers.Main) {
                            Toast.makeText(ctx, "✅ Sticker Sent!", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Log.w(TAG, "❌ App rejected commitContent, attempting Intent Fallback...")
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = finalMimeType
                                putExtra(Intent.EXTRA_STREAM, finalUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                setPackage(editorInfo.packageName)
                            }
                            ctx.startActivity(shareIntent)
                            success = true
                        } catch (e: Exception) {
                            Log.e(TAG, "Intent Fallback failed: ${e.message}")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Attempt $attempts failed: ${e.message}")
                    delay(500)
                }
            }

            if (!success) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@DeshKeyboardService, "Failed to send media", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    @Suppress("UNUSED_PARAMETER")
    private fun commitLocalGif(localUri: Uri, description: String) {
        // Legacy method, redirects to retry logic
        commitLocalGifWithRetry(localUri, description)
    }

    @Suppress("UNUSED_PARAMETER")
    private fun handleGifCommit(remoteUri: Uri, description: String, mimeType: String) {
        val editorInfo = currentInputEditorInfo ?: return

        // Log supported types for debugging but DON'T block the attempt
        val mimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        Log.d(TAG, "Editor supports: ${mimeTypes.joinToString()}, sending: $mimeType")
        
        // ✅ For WebP stickers from our app, send directly without copying
        if (mimeType == "image/webp" && remoteUri.authority == "com.uj.desh.fileprovider") {
            Log.d(TAG, "✅ INSTANT STICKER SEND: $mimeType - Skipping file copy for instant delivery")
            Toast.makeText(this, "📤 Sending Sticker...", Toast.LENGTH_SHORT).show()
            commitLocalGifWithRetry(remoteUri, description, mimeType)
            return
        }

        scope.launch(Dispatchers.IO) {
            try {
                // 2. Prepare handover file (internal shared_media)
                val ext = if (mimeType.contains("png")) "png" else if (mimeType.contains("webp")) "webp" else "gif"
                val outDir = File(filesDir, "shared_media").apply { mkdirs() }
                val handoverFile = File(outDir, "sticker_delivery.$ext")

                // 3. Robust input stream handling (Handles content://, file:// and http://)
                val inputStream = try {
                    if (remoteUri.scheme == "content" || remoteUri.scheme == "android.resource") {
                        contentResolver.openInputStream(remoteUri)
                    } else if (remoteUri.scheme == "file") {
                        File(remoteUri.path ?: "").inputStream()
                    } else {
                        URL(remoteUri.toString()).openStream()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open input stream for $remoteUri: ${e.message}")
                    null
                }

                inputStream?.use { input ->
                    FileOutputStream(handoverFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (!handoverFile.exists() || handoverFile.length() == 0L) {
                    Log.e(TAG, "Handover file preparation failed")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@DeshKeyboardService, "Sticker delivery failed", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val finalUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    handoverFile
                )

                withContext(Dispatchers.Main) {
                    // Update persistence for focus shift recovery
                    getSharedPreferences("media_prefs", MODE_PRIVATE).edit()
                        .putString("latest_media_uri", finalUri.toString())
                        .putString("latest_media_mime", mimeType)
                        .putBoolean("has_new_media", true)
                        .apply()
                        
                    commitLocalGifWithRetry(finalUri, description, mimeType)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Critical media delivery error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@DeshKeyboardService, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun launchGifCapture() {
        val intent = Intent(this, GifCaptureActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
        }
        startActivity(intent)
    }

    private fun handleShareLocation() {
        locationViewModel.shareLocation(
            context = this,
            onLocationFetched = { message ->
                val ic = currentInputConnection
                if (ic != null) {
                    inputLogicHandler.handleText(message)
                    scope.launch {
                        delay(200)
                        inputLogicHandler.handleEnter()
                    }
                } else {
                    // Keyboard is likely hidden due to permission activity
                    Log.d(TAG, "IC is null, storing location message as pending")
                    pendingLocationMessage = message
                }
            },
            onPermissionRequired = {
                val intent = Intent(this, PermissionRequestActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                }
                startActivity(intent)
            }
        )
    }


    private fun handleVoiceClick() {
        if (voiceViewModel.voiceState == STTState.LISTENING) {
            speechToTextHandler?.stopListening()
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Please enable Microphone permission in Settings", Toast.LENGTH_LONG).show()
            return
        }

        speechToTextHandler?.startListening()
    }

    override fun onDestroy() {
        instance = null
        try {
            unregisterReceiver(gifResultReceiver)
            unregisterReceiver(locationReadyReceiver)
        } catch (ignore: Exception) {}
        speechToTextHandler?.destroy()
        scope.cancel()
        lifecycleOwner?.javaClass?.getMethod("onDestroy")?.invoke(lifecycleOwner)
        viewModelStoreOwner.viewModelStore.clear()
        composeView = null
        super.onDestroy()
    }
}