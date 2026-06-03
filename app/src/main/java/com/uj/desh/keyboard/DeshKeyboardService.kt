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
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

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
    private var currentImeAction by mutableStateOf(EditorInfo.IME_ACTION_UNSPECIFIED)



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
                    Toast.makeText(this@DeshKeyboardService, "Delivering GIF...", Toast.LENGTH_SHORT).show()
                    processIncomingGif(uri)
                }
            }
        }
    }

    private val micReadyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.uj.desh.MIC_READY") {
                Log.d(TAG, "!!! Microphone permission granted, starting voice listening !!!")
                handleVoiceClick()
            }
        }
    }

    private fun processIncomingGif(uri: Uri) {
        Log.i(TAG, "!!! PROCESSING INCOMING GIF: $uri !!!")

        scope.launch(Dispatchers.IO) {
            try {
                // ALWAYS copy to external cache - WhatsApp and other apps can read this reliably
                val targetDir = File(externalCacheDir ?: cacheDir, "shared_gifs").apply { mkdirs() }
                val fileName = "send_gif_${System.currentTimeMillis()}.gif"
                val sharedFile = File(targetDir, fileName)

                // Copy from any source (file:// or content://) to external cache
                val inputStream = when (uri.scheme) {
                    "file" -> {
                        val srcFile = File(uri.path ?: "")
                        if (srcFile.exists()) srcFile.inputStream() else null
                    }
                    "content" -> contentResolver.openInputStream(uri)
                    else -> null
                }

                if (inputStream == null) {
                    Log.e(TAG, "Cannot open source: $uri")
                    return@launch
                }

                inputStream.use { input ->
                    FileOutputStream(sharedFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (!sharedFile.exists() || sharedFile.length() == 0L) {
                    Log.e(TAG, "Failed to copy GIF to shared file")
                    return@launch
                }

                Log.i(TAG, "GIF copied to: ${sharedFile.absolutePath} (${sharedFile.length()} bytes)")

                // Create a FRESH FileProvider URI from external cache
                val freshUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    sharedFile
                )

                withContext(Dispatchers.Main) {
                    if (currentInputConnection != null) {
                        Log.i(TAG, "InputConnection available - committing GIF now!")
                        commitLocalGifWithRetry(freshUri, "Captured GIF")
                    } else {
                        Log.i(TAG, "InputConnection null - saving for later delivery")
                        pendingGifUri = freshUri
                        pendingGifDesc = "Captured GIF"

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            requestShowSelf(0)
                        }

                        // Retry after keyboard appears
                        commitLocalGifWithRetry(freshUri, "Captured GIF")
                    }
                    SharedState.isNewGifAvailable = false
                    SharedState.pendingGifUri = null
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

        scope.launch {
            try {
                val repo = ClientAppRepository(this@DeshKeyboardService)
                repo.loadApps()?.let { apps ->
                    promotedViewModel.loadRemoteApps(apps)
                    Log.d(TAG, "Promoted apps loaded from remote: ${apps.size}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load promoted apps: ${e.message}")
                // ViewModel keeps using hardcoded fallback — no crash
            }
        }

        // Ensure SuggestionEngine is initialized (idempotent - safe to call even if App.onCreate already did it)
        SuggestionEngine.init(this)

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

        val micFilter = IntentFilter("com.uj.desh.MIC_READY")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(micReadyReceiver, micFilter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(micReadyReceiver, micFilter)
        }
        Log.i(TAG, "!!! Location system initialized !!!")
        Log.i(TAG, "!!! GIF communication system initialized !!!")

        speechToTextHandler = SpeechToTextHandler(this).apply {
            setCallback(object : SpeechToTextCallback {
                override fun onSpeechResult(result: String) {
                    inputLogicHandler.commitFinalText(result)
                    // Auto-restart for continuous listening if view is still open and not manually paused
                    if (voiceViewModel.isVoiceVisible && voiceViewModel.voiceState != STTState.IDLE) {
                        scope.launch {
                            // Fast restart to keep it seamless
                            delay(200)
                            if (voiceViewModel.isVoiceVisible && voiceViewModel.voiceState != STTState.IDLE) {
                                speechToTextHandler?.startListening(getSpeechLanguageCode())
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

                    if (voiceViewModel.isVoiceVisible && isRecoverable && voiceViewModel.voiceState != STTState.IDLE) {
                        scope.launch {
                            delay(200)
                            if (voiceViewModel.isVoiceVisible && voiceViewModel.voiceState != STTState.IDLE) {
                                speechToTextHandler?.startListening(getSpeechLanguageCode())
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
                    if (voiceViewModel.voiceState != STTState.LISTENING && voiceViewModel.voiceState != STTState.IDLE) {
                        voiceViewModel.onStateChange(STTState.LISTENING)
                    }
                }

                override fun onListeningEnded() {
                    // If we are in continuous mode, don't show "Processing" unless it's a manual stop
                    if (voiceViewModel.voiceState == STTState.IDLE) {
                        // It's a manual stop, keep it IDLE/OFF
                    } else if (voiceViewModel.isVoiceVisible) {
                        // Keep it looking like it's listening to the user
                    } else if (voiceViewModel.voiceState == STTState.LISTENING) {
                        voiceViewModel.onStateChange(STTState.PROCESSING)
                    }
                }

                override fun onPartialResults(partial: String) {
                    if (voiceViewModel.voiceState != STTState.IDLE) {
                        voiceViewModel.updatePartialText(partial)
                        inputLogicHandler.setPartialText(partial)
                    }
                }

                override fun onRmsChanged(rmsdB: Float) {
                    if (voiceViewModel.voiceState != STTState.IDLE) {
                        voiceViewModel.updateVolume(rmsdB)
                    }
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
                    onCommitContent = { uri, desc, mime -> handleContentCommit(uri, desc, mime) },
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
                    recentEmojiViewModel = recentEmojiViewModel,
                    onPhoneticModeChange = { isPhonetic -> inputLogicHandler.isPhoneticMode = isPhonetic },
                    onCut = { inputLogicHandler.performCut() },
                    onCopy = { inputLogicHandler.performCopy() },
                    onPaste = { inputLogicHandler.performPaste() },
                    onSelectAll = { inputLogicHandler.performSelectAll() },
                    onClearSelection = { inputLogicHandler.clearSelection() },
                    imeAction = currentImeAction
                )
            }
        }

        Log.d(TAG, "✅ Keyboard view created")
        return composeView!!
    }

    /**
     * Unified handler for all inline content (GIFs, WebP stickers, etc.)
     * - WebP stickers from our app: send directly (already have valid FileProvider URI)
     * - GIFs from external sources: copy to external cache first
     */
    private fun handleContentCommit(uri: Uri, description: String, mimeType: String) {
        Log.i(TAG, "📦 Content commit: $uri ($mimeType)")

        // Stickers from our TextStickerViewModel already have a valid FileProvider URI
        // Skip redundant file copy — send directly for instant delivery
        if (uri.authority == "com.uj.desh.fileprovider" && (mimeType == "image/png" || mimeType == "image/webp")) {
            Log.d(TAG, "✅ Direct sticker send — skipping file copy")
            Toast.makeText(this, "📤 Sending Sticker...", Toast.LENGTH_SHORT).show()
            commitLocalGifWithRetry(uri, description, mimeType)
            return
        }

        // For GIFs and other content, copy to external cache for safe sharing
        scope.launch(Dispatchers.IO) {
            try {
                val ext = when {
                    mimeType.contains("png") || uri.toString().endsWith(".png", true) -> "png"
                    mimeType.contains("webp") || uri.toString().endsWith(".webp", true) -> "webp"
                    else -> "gif"
                }
                val finalMime = when(ext) {
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    else -> "image/gif"
                }

                val outDir = File(externalCacheDir, "shared_media").apply { mkdirs() }
                val handoverFile = File(outDir, "sticker_${System.currentTimeMillis()}.$ext")

                val inputStream = try {
                    when (uri.scheme) {
                        "content", "android.resource" -> contentResolver.openInputStream(uri)
                        "file" -> File(uri.path ?: "").inputStream()
                        else -> {
                            // Network URL
                            val conn = URL(uri.toString()).openConnection()
                            conn.connectTimeout = 5000
                            conn.readTimeout = 5000
                            conn.getInputStream()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open content stream for $uri: ${e.message}")
                    null
                }

                inputStream?.use { input ->
                    FileOutputStream(handoverFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (!handoverFile.exists() || handoverFile.length() == 0L) {
                    Log.e(TAG, "Content file preparation failed")
                    return@launch
                }

                val finalUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    handoverFile
                )

                withContext(Dispatchers.Main) {
                    commitLocalGifWithRetry(finalUri, description, finalMime)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Content delivery error: ${e.message}")
            }
        }
    }

    private fun checkAndCommitPendingMedia() {
        val prefs = getSharedPreferences("media_prefs", MODE_PRIVATE)
        val hasNewMedia = prefs.getBoolean("has_new_media", false)
        val uriStr = prefs.getString("latest_media_uri", null)
        val pendingUri = if (uriStr != null) Uri.parse(uriStr) else pendingGifUri

        if (hasNewMedia && pendingUri != null) {
            Log.i(TAG, "!!! 🚀 SUPER-PRIORITY: Delivering pending media !!!")

            // Clear flags immediately to prevent loops
            prefs.edit().putBoolean("has_new_media", false).apply()
            pendingGifUri = null

            // Route through processIncomingGif to ensure proper external cache copy
            processIncomingGif(pendingUri)
        }
    }


    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleOwner?.javaClass?.getMethod("onResume")?.invoke(lifecycleOwner)
        inputLogicHandler.setInputConnection(currentInputConnection, info)
        currentImeAction = (info?.imeOptions ?: EditorInfo.IME_ACTION_UNSPECIFIED) and EditorInfo.IME_MASK_ACTION
        promotedViewModel.currentPackageName = info?.packageName ?: ""

        // Reset keyboard UI to main typing screen when reopened/shown
        SharedState.onResetKeyboard?.invoke()
        SharedState.onSelectionChanged?.invoke(false)

        // Check for media immediately on view start
        checkAndCommitPendingMedia()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        inputLogicHandler.setInputConnection(currentInputConnection, attribute)
        currentImeAction = (attribute?.imeOptions ?: EditorInfo.IME_ACTION_UNSPECIFIED) and EditorInfo.IME_MASK_ACTION
        promotedViewModel.currentPackageName = attribute?.packageName ?: ""
        // Also check on basic input start
        checkAndCommitPendingMedia()
    }


    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)

        // Delegate cursor tracking to InputLogicHandler — it detects when user
        // taps in the middle of text and properly finishes composing to prevent
        // existing text from disappearing when typing resumes.
        inputLogicHandler.onCursorMoved(newSelStart, newSelEnd, candidatesStart, candidatesEnd)

        // Track and notify Compose UI about selection state changes
        SharedState.onSelectionChanged?.invoke(newSelStart != newSelEnd)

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
            val maxAttempts = if (mimeType == "image/webp" || mimeType == "image/png") 3 else 10
            var success = false

            while (attempts < maxAttempts && !success) {
                attempts++
                val ic = currentInputConnection
                val editorInfo = currentInputEditorInfo

                if (ic == null || editorInfo == null) {
                    Log.w(TAG, "Attempt $attempts/$maxAttempts: Waiting for app focus...")
                    delay(if (mimeType == "image/webp" || mimeType == "image/png") 200L else 800L)
                    continue
                }

                try {
                    val ctx = applicationContext
                    val finalUri = if (localUri.scheme == "file") {
                        FileProvider.getUriForFile(ctx, "com.uj.desh.fileprovider", File(localUri.path!!))
                    } else {
                        localUri
                    }

                    // Grant read permission to the target app
                    val targetPackage = editorInfo.packageName
                    if (targetPackage != null) {
                        try {
                            ctx.grantUriPermission(targetPackage, finalUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } catch (e: Exception) {
                            Log.w(TAG, "Permission grant: ${e.message}")
                        }
                    }

                    // Check what MIME types the editor supports
                    val supportedMimes = EditorInfoCompat.getContentMimeTypes(editorInfo)
                    Log.d(TAG, "Editor ($targetPackage) supports: ${supportedMimes.joinToString()}, sending: $mimeType")

                    // Build ClipDescription with multiple MIME types for maximum compatibility
                    val mimeTypesToTry = when (mimeType) {
                        "image/gif" -> arrayOf("image/gif", "image/*")
                        "image/webp" -> arrayOf("image/webp", "image/png", "image/*")
                        "image/png" -> arrayOf("image/png", "image/webp", "image/*")
                        else -> arrayOf(mimeType, "image/*")
                    }

                    val contentInfo = InputContentInfoCompat(
                        finalUri,
                        ClipDescription(description, mimeTypesToTry),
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
                        Log.d(TAG, "✅ GIF committed successfully on attempt $attempts!")
                        success = true
                        withContext(Dispatchers.Main) {
                            Toast.makeText(ctx, "✅ Sent!", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Log.w(TAG, "❌ commitContent returned false on attempt $attempts")
                        // Use adaptive delay: start short, increase on retries
                        delay(300 + (attempts * 200L).coerceAtMost(1500L))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Attempt $attempts failed: ${e.message}")
                    delay(300 + (attempts * 200L).coerceAtMost(1500L))
                }
            }

            if (!success) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@DeshKeyboardService, "This app doesn't support inline GIFs", Toast.LENGTH_SHORT).show()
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


    private fun getSpeechLanguageCode(): String {
        val layout = KeyboardSettings(this).selectedLayout.lowercase()
        val isHindi = inputLogicHandler.isPhoneticMode ||
                      layout.contains("hindi") ||
                      layout.contains("हिंदी") ||
                      layout.contains("अक्षर")
        return if (isHindi) "hi-IN" else "en-US"
    }

    private fun handleVoiceClick() {
        if (voiceViewModel.voiceState == STTState.LISTENING) {
            voiceViewModel.onStateChange(STTState.IDLE)
            speechToTextHandler?.stopListening()
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(this, PermissionRequestActivity::class.java).apply {
                putExtra("request_mic", true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            startActivity(intent)
            return
        }

        voiceViewModel.onStateChange(STTState.LISTENING)
        speechToTextHandler?.startListening(getSpeechLanguageCode())
    }

    override fun onDestroy() {
        instance = null
        try {
            unregisterReceiver(gifResultReceiver)
            unregisterReceiver(locationReadyReceiver)
            unregisterReceiver(micReadyReceiver)
        } catch (ignore: Exception) {}
        speechToTextHandler?.destroy()
        (inputLogicHandler as? InputLogicHandler)?.destroy()
        scope.cancel()
        lifecycleOwner?.javaClass?.getMethod("onDestroy")?.invoke(lifecycleOwner)
        viewModelStoreOwner.viewModelStore.clear()
        composeView = null
        super.onDestroy()
    }
}