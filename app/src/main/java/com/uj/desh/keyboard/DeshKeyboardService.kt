package com.uj.desh.keyboard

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

    override fun onCreate() {
        super.onCreate()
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

    private fun handleGifCommit(remoteUri: Uri, description: String, mimeType: String) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return

        // Check MIME type support (API 25+), fallback to true for lower API levels
        val mimeTypes = if (Build.VERSION.SDK_INT >= 25) {
            editorInfo.contentMimeTypes
        } else {
            null
        }
        val supported = mimeTypes?.any { it.contains("gif", true) || it.contains("image", true) } ?: true
        if (!supported) {
            Log.e(TAG, "Target app does not support GIF input")
            Toast.makeText(this, "GIFs not supported here", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Sending GIF...", Toast.LENGTH_SHORT).show()

        scope.launch(Dispatchers.IO) {
            try {
                // Download GIF to cache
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

                val contentInfo = InputContentInfoCompat(
                    localUri,
                    ClipDescription(description, arrayOf(mimeType)),
                    null
                )

                InputConnectionCompat.commitContent(
                    ic,
                    editorInfo,
                    contentInfo,
                    InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                    null
                )
                Log.d(TAG, "✅ GIF committed successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error committing GIF: ${e.message}", e)
            }
        }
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
        voiceInputManager?.destroy()
        scope.cancel()
        lifecycleOwner?.javaClass?.getMethod("onDestroy")?.invoke(lifecycleOwner)
        viewModelStoreOwner.viewModelStore.clear()
        composeView = null
        super.onDestroy()
    }
}