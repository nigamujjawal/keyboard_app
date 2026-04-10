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
import android.content.ClipDescription
import android.net.Uri
import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager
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
    
    // Voice Typing
    private var voiceInputManager: VoiceInputManager? = null
    private lateinit var voiceViewModel: VoiceViewModel
    private lateinit var promotedViewModel: PromotedSuggestionViewModel
    private lateinit var locationViewModel: LocationViewModel
    private lateinit var locationRepository: LocationRepository

    private var pendingGifUri: Uri? = null
    private var pendingGifDesc: String? = null
    private var pendingLocationMessage: String? = null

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
                val file = if (uri.scheme == "file") File(uri.path ?: "") else null

                val sharedFile = File(cacheDir, "shared_gif.gif")
                
                if (file != null && file.exists()) {
                    file.inputStream().use { input ->
                        FileOutputStream(sharedFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                } else if (uri.scheme == "content") {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(sharedFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                Log.i(TAG, "GIF copied to shared cache: ${sharedFile.length()} bytes")

                val sharedUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    sharedFile
                )

                withContext(Dispatchers.Main) {
                    if (currentInputConnection != null) {
                        // Keyboard is active - commit immediately
                        Log.i(TAG, "InputConnection available - committing now!")
                        commitLocalGif(sharedUri, "Captured GIF")
                    } else {
                        // Keyboard is behind camera - store as pending, will auto-send on next focus
                        Log.i(TAG, "InputConnection null - storing as pending GIF")
                        pendingGifUri = sharedUri
                        pendingGifDesc = "Captured GIF"
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process GIF: ${e.message}")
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
        inputLogicHandler = InputLogicHandler(
            context = this,
            onUpdateSuggestions = { suggestions ->
                currentSuggestions.clear()
                currentSuggestions.addAll(suggestions)
            },
            onUpdateQuery = { query ->
                promotedViewModel.searchQuery = query
            }
        )

        voiceViewModel = VoiceViewModel()
        
        locationRepository = LocationRepository(this)
        locationViewModel = LocationViewModel(locationRepository)
        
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

        voiceInputManager = VoiceInputManager(
            context = this,
            onResult = { result ->
                inputLogicHandler.handleText(result)
            },
            onPartialResult = { partial ->
                voiceViewModel.updatePartialText(partial)
            },
            onError = { error ->
                voiceViewModel.setError(error)
                Log.e(TAG, "Voice Error: $error")
            },
            onStateChange = { state ->
                voiceViewModel.onStateChange(state)
            }
        )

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

        // Duplicate registration removed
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
                    promotedViewModel = promotedViewModel
                )
            }
        }

        Log.d(TAG, "✅ Keyboard view created")
        return composeView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleOwner?.javaClass?.getMethod("onResume")?.invoke(lifecycleOwner)
        inputLogicHandler.setInputConnection(currentInputConnection)
        promotedViewModel.currentPackageName = info?.packageName ?: ""

        // Bulletproof Check: Use SharedPreferences to recover GIF if process was killed
        val prefs = getSharedPreferences("gif_prefs", MODE_PRIVATE)
        val hasNewGif = prefs.getBoolean("has_new_gif", false) || SharedState.isNewGifAvailable
        
        if (hasNewGif) {
            val uriStr = prefs.getString("latest_gif_uri", null) ?: SharedState.pendingGifUri?.toString()
            
            // Clear storage immediately
            prefs.edit().apply {
                putBoolean("has_new_gif", false)
                remove("latest_gif_uri")
                apply()
            }
            SharedState.isNewGifAvailable = false
            SharedState.pendingGifUri = null

            if (uriStr != null) {
                val uri = Uri.parse(uriStr)
                Log.i(TAG, "!!! Pending GIF detected on keyboard show - processing immediately !!!")
                scope.launch {
                    delay(200) // Short delay to let keyboard fully attach its InputConnection
                    processIncomingGif(uri)
                }
            }
        }

        // Process existing local pending GIF (legacy fallback)
        pendingGifUri?.let { uri ->
            Log.d(TAG, "Processing local pending GIF on focus return")
            commitLocalGif(uri, pendingGifDesc ?: "GIF")
            pendingGifUri = null
            pendingGifDesc = null
        }

        // Process pending location message
        pendingLocationMessage?.let { message ->
            Log.d(TAG, "Processing pending location message on focus return")
            scope.launch {
                delay(300) // Give more time for IC to stabilize
                inputLogicHandler.handleText(message)
                delay(100)
                inputLogicHandler.handleEnter()
            }
            pendingLocationMessage = null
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

    private fun commitLocalGif(localUri: Uri, description: String) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return

        try {
            // Debug: Show what the app supports
            val mimeTypes = if (Build.VERSION.SDK_INT >= 25) editorInfo.contentMimeTypes else null
            Log.d(TAG, "Editor supports: ${mimeTypes?.joinToString()}")
            
            // Explicitly grant permission to the target app
            val targetPackage = editorInfo.packageName
            if (targetPackage != null) {
                grantUriPermission(targetPackage, localUri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                Log.d(TAG, "Granted URI permission to $targetPackage")
            }

            val contentInfo = InputContentInfoCompat(
                localUri,
                ClipDescription(description, arrayOf("image/gif")),
                null
            )

            InputConnectionCompat.commitContent(
                ic,
                editorInfo,
                contentInfo,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null
            )
            Log.d(TAG, "✅ Local GIF committed successfully: $localUri")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to commit GIF: ${e.message}")
            Toast.makeText(this, "GIF send failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun handleGifCommit(remoteUri: Uri, description: String, mimeType: String) {
        val editorInfo = currentInputEditorInfo ?: return

        // Check MIME type support
        val mimeTypes = if (Build.VERSION.SDK_INT >= 25) editorInfo.contentMimeTypes else null
        val supported = mimeTypes?.any { it.contains("gif", true) || it.contains("image", true) } ?: true
        if (!supported) {
            Toast.makeText(this, "GIFs not supported here", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Sending GIF...", Toast.LENGTH_SHORT).show()

        scope.launch(Dispatchers.IO) {
            try {
                val cacheFile = File(cacheDir, "shared_gif.gif")
                URL(remoteUri.toString()).openStream().use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                }

                val localUri = FileProvider.getUriForFile(
                    this@DeshKeyboardService,
                    "com.uj.desh.fileprovider",
                    cacheFile
                )

                withContext(Dispatchers.Main) {
                    commitLocalGif(localUri, description)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error committing GIF: ${e.message}", e)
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
        if (voiceViewModel.voiceState == VoiceInputManager.VoiceState.LISTENING) {
            voiceInputManager?.stopListening()
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Please enable Microphone permission in Settings", Toast.LENGTH_LONG).show()
            return
        }

        voiceInputManager?.startListening()
    }

    override fun onDestroy() {
        instance = null
        try {
            unregisterReceiver(gifResultReceiver)
            unregisterReceiver(locationReadyReceiver)
        } catch (e: Exception) {}
        voiceInputManager?.destroy()
        scope.cancel()
        lifecycleOwner?.javaClass?.getMethod("onDestroy")?.invoke(lifecycleOwner)
        viewModelStoreOwner.viewModelStore.clear()
        composeView = null
        super.onDestroy()
    }
}