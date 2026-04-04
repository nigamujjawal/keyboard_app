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
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

private const val TAG = "DeshKeyboard"

class DeshKeyboardService : InputMethodService() {

    private val lifecycleOwner = KeyboardLifecycleOwner()
    private val viewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private var composeView: ComposeView? = null

    override fun onCreate() {
        super.onCreate()
        lifecycleOwner.onCreate()

        // ✅ KEY FIX: window attach hone ke baad decorView pe set karo
        window.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            Log.d(TAG, "✅ DecorView owners set in onCreate")
        }
    }

    override fun onCreateInputView(): View {
        lifecycleOwner.onResume()

        // ✅ Har baar fresh set karo jab view bane
        window.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            Log.d(TAG, "✅ DecorView owners set in onCreateInputView")
        }

        composeView = ComposeView(this).apply {
            // ✅ ComposeView pe bhi set karo (double safety)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)

            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnDetachedFromWindow
            )

            setContent {
                DeshKeyboardUIScreen(
                    onKeyPress = { key: String -> handleKeyPress(key) },
                    onDelete = { handleDelete() },
                    onSpace = { handleSpace() },
                    onEnter = { handleEnter() }
                )
            }
        }

        Log.d(TAG, "✅ Keyboard view created")
        return composeView!!
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleOwner.onResume()

        // ✅ Yahan bhi set karo - har baar keyboard show ho
        window.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(lifecycleOwner)
            decorView.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decorView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        lifecycleOwner.onPause()
    }

    override fun onDestroy() {
        lifecycleOwner.onDestroy()
        viewModelStoreOwner.viewModelStore.clear()
        composeView = null
        super.onDestroy()
    }

    private fun handleKeyPress(key: String) {
        currentInputConnection?.commitText(key, 1)
    }

    private fun handleDelete() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun handleSpace() {
        currentInputConnection?.commitText(" ", 1)
    }

    private fun handleEnter() {
        currentInputConnection?.run {
            sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }
}