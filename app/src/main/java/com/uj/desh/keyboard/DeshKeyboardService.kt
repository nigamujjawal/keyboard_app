package com.uj.desh.keyboard

import android.inputmethodservice.InputMethodService
import android.util.Log
import android.view.KeyEvent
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

private const val TAG = "DeshKeyboard"

class DeshKeyboardService : InputMethodService() {

    private val lifecycleOwner = KeyboardLifecycleOwner()
    private val viewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private var composeView: ComposeView? = null
    
    // HeliBoard-style Input Logic Handler
    private lateinit var inputLogicHandler: InputLogicHandler
    private val currentSuggestions = mutableStateListOf<String>()

    override fun onCreate() {
        super.onCreate()
        lifecycleOwner.onCreate()
        
        inputLogicHandler = InputLogicHandler(this) { suggestions ->
            currentSuggestions.clear()
            currentSuggestions.addAll(suggestions)
        }

        window.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            Log.d(TAG, "✅ DecorView owners set in onCreate")
        }
    }

    override fun onCreateInputView(): View {
        lifecycleOwner.onResume()

        window.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }

        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)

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
                    onSuggestionClick = { suggestion -> inputLogicHandler.handleSuggestionSelection(suggestion) }
                )
            }
        }

        Log.d(TAG, "✅ Keyboard view created")
        return composeView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleOwner.onResume()
        inputLogicHandler.setInputConnection(currentInputConnection)

        window.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        lifecycleOwner.onPause()
        inputLogicHandler.setInputConnection(null)
    }

    override fun onDestroy() {
        lifecycleOwner.onDestroy()
        viewModelStoreOwner.viewModelStore.clear()
        composeView = null
        super.onDestroy()
    }
}