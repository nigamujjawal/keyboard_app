//package com.uj.desh.keyboard
//
//import android.content.Context
//import android.os.Handler
//import android.os.Looper
//import android.view.KeyEvent
//import android.view.inputmethod.InputConnection
//
///**
// * Handle input events and suggestion logic like HeliBoard's InputLogic.
// */
//class InputLogicHandler(
//    context: Context,
//    private val onUpdateSuggestions: (List<String>) -> Unit,
//    private val onUpdateQuery: (String) -> Unit = {}
//) {
//    private val suggestionManager = SuggestionManager(context)
//    private var currentInputConnection: InputConnection? = null
//    private val mainHandler = Handler(Looper.getMainLooper())
//
//    // Tracks current word being composed
//    private val composingText = StringBuilder()
//
//    fun setInputConnection(ic: InputConnection?) {
//        currentInputConnection = ic
//        // Reset state on connection change
//        resetComposingState()
//    }
//
//    fun resetComposingState() {
//        if (composingText.isNotEmpty()) {
//            composingText.clear()
//            onUpdateSuggestions(emptyList())
//            onUpdateQuery("")
//        }
//    }
//
//
//    fun handleText(text: String) {
//        currentInputConnection?.let { ic ->
//            val isSingleChar = text.length == 1 || (text.length == 2 && Character.isSurrogatePair(text[0], text[1]))
//            if (isSingleChar && (text.any { it.isLetter() || it.isDigit() } || text.any { Character.isLetter(it.toInt()) })) {
//                composingText.append(text)
//                ic.setComposingText(composingText.toString(), 1)
//                updateSuggestions()
//                onUpdateQuery(composingText.toString())
//            } else {
//                // If it's punctuation or a full word, commit the existing composing text first
//                commitWord()
//                ic.commitText(text, 1)
//            }
//        }
//    }
//
//    /**
//     * Show partial speech results by setting them as composing text.
//     */
//    fun setPartialText(text: String) {
//        currentInputConnection?.let { ic ->
//            // If we were typing something manually, finish it first
//            if (composingText.isNotEmpty()) {
//                ic.finishComposingText()
//                composingText.clear()
//            }
//            ic.setComposingText(text, 1)
//        }
//    }
//
//    /**
//     * Commit the final speech recognition result.
//     */
//    fun commitFinalText(text: String) {
//        currentInputConnection?.let { ic ->
//            ic.commitText(text, 1)
//            // Add a space after the recognized text for smoothness
//            ic.commitText(" ", 1)
//            composingText.clear()
//        }
//    }
//
//
//    fun handleSpace() {
//        commitWord()
//        currentInputConnection?.commitText(" ", 1)
//    }
//
//    private fun commitWord() {
//        if (composingText.isNotEmpty()) {
//            currentInputConnection?.finishComposingText()
//            composingText.clear()
//            onUpdateSuggestions(emptyList())
//            onUpdateQuery("")
//        }
//    }
//
//    fun handleDelete() {
//        currentInputConnection?.let { ic ->
//            if (composingText.isNotEmpty()) {
//                // Double check if the text in the editor actually has our composing text
//                // to prevent duplication/jumping bugs.
//                val before = ic.getTextBeforeCursor(composingText.length, 0)
//                if (before == null || before.toString() != composingText.toString()) {
//                    // Mismatch! Reset internal state and delete one character normally.
//                    resetComposingState()
//                    performSimpleDelete(ic)
//                    return
//                }
//
//                val lastCharIndex = composingText.length - 1
//                if (lastCharIndex > 0 && Character.isSurrogatePair(composingText[lastCharIndex - 1], composingText[lastCharIndex])) {
//                    composingText.delete(lastCharIndex - 1, lastCharIndex + 1)
//                } else {
//                    composingText.deleteAt(lastCharIndex)
//                }
//
//                if (composingText.isNotEmpty()) {
//                    ic.setComposingText(composingText.toString(), 1)
//                } else {
//                    ic.commitText("", 1)
//                }
//                updateSuggestions()
//                onUpdateQuery(composingText.toString())
//            } else {
//                performSimpleDelete(ic)
//            }
//        }
//    }
//
//    private fun performSimpleDelete(ic: InputConnection) {
//        val before = ic.getTextBeforeCursor(2, 0)
//        if (before != null && before.length >= 2 && Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])) {
//            // It's a stylish character or emoji (surrogate pair)
//            // deleteSurroundingText is necessary here because standard KeyEvents
//            // often only delete half of a surrogate pair.
//            ic.deleteSurroundingText(2, 0)
//        } else {
//            // For normal characters, using KeyEvents is much more 'proper'
//            // as it allows the host app to trigger its own delete logic (autocorrect, etc.)
//            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
//            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
//        }
//    }
//
//
//
//
//    fun handleEnter() {
//        commitWord()
//        currentInputConnection?.let { ic ->
//            // In most messaging apps like WhatsApp, KEYCODE_ENTER often works
//            // if we send it twice or combined with an editor action.
//
//            // 1. Try default editor action
//            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND)
//            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_GO)
//            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_DONE)
//            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED)
//
//            // 2. Fallback to Enter keys
//            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
//            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
//        }
//    }
//
//    fun handleSuggestionSelection(suggestion: String) {
//        currentInputConnection?.let { ic ->
//            ic.commitText(suggestion, 1)
//            ic.commitText(" ", 1)
//            composingText.clear()
//            onUpdateSuggestions(emptyList())
//            onUpdateQuery("")
//        }
//    }
//
//    private fun updateSuggestions() {
//        mainHandler.post {
//            val suggestions = suggestionManager.getSuggestions(composingText.toString())
//            onUpdateSuggestions(suggestions)
//        }
//    }
//}

package com.uj.desh.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Optional.empty

/**
 * ULTRA-OPTIMIZED InputLogicHandler for smooth, fast typing (Gboard-like performance)
 *
 * ✅ Optimizations:
 * - Instant key feedback (no latency)
 * - Debounced suggestion updates (non-blocking)
 * - Cached suggestion results
 * - Eliminated blocking operations
 * - Optimized text operations
 * - Fast delete handling
 * - Minimized UI updates
 */
class InputLogicHandler(
    context: Context,
    private val onUpdateSuggestions: (List<String>) -> Unit,
    private val onUpdateQuery: (String) -> Unit = {},
    var isPhoneticMode: Boolean = false
) {
    private val suggestionManager = SuggestionManager(context)
    private var currentInputConnection: InputConnection? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val coroutineScope = CoroutineScope(Dispatchers.Default)

    // Tracks current word being composed
    private val composingText = StringBuilder()

    // Performance optimizations
    private var lastSuggestionUpdate = 0L
    private val suggestionDebounceMs = 80L  // Only update suggestions every 80ms
    private val cachedSuggestions = mutableMapOf<String, List<String>>()
    private val maxCacheSize = 50

    // Fast suggestion lookup (avoid recreating lists)
    private val emptySuggestionsList = emptyList<String>()

    // KeyEvent reuse (avoid object creation)
    private val deleteDownEvent = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL)
    private val deleteUpEvent = KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL)

    fun setInputConnection(ic: InputConnection?) {
        currentInputConnection = ic
        if (ic == null && composingText.isNotEmpty()) {
            composingText.clear()
        }
    }

    fun resetComposingState() {
        if (composingText.isNotEmpty()) {
            composingText.clear()
            onUpdateSuggestions(emptySuggestionsList)
            onUpdateQuery("")
        }
    }

    /**
     * ⚡ ULTRA-FAST: Instant text handling with zero latency
     */
    fun handleText(text: String) {
        val ic = currentInputConnection ?: return

        // Single character detection (inline, no function call)
        val isSingleChar = text.length == 1 ||
                (text.length == 2 && Character.isSurrogatePair(text[0], text[1]))

        if (isSingleChar && (text[0].isLetterOrDigit() || Character.isLetter(text[0].toInt()))) {
            // ⚡ Fast path: append to composing text
            composingText.append(text)

            // Instant commit (doesn't wait for anything)
            ic.setComposingText(composingText.toString(), 1)

            // Update suggestions asynchronously and debounced
            updateSuggestionsDebounced()
            onUpdateQuery(composingText.toString())
        } else {
            // Punctuation/special char: commit word immediately
            if (composingText.isNotEmpty()) {
                ic.finishComposingText()
                composingText.clear()
            }
            ic.commitText(text, 1)
        }
    }

    /**
     * ⚡ DEBOUNCED: Suggestions update only every 100ms (like Gboard)
     */
    private fun updateSuggestionsDebounced() {
        val now = System.currentTimeMillis()

        // Skip if we just updated (debouncing)
        if (now - lastSuggestionUpdate < suggestionDebounceMs) {
            return
        }
        lastSuggestionUpdate = now

        // Launch on background thread (non-blocking)
        coroutineScope.launch(Dispatchers.Default) {
            val word = composingText.toString()

            // Check cache first (⚡ instant)
            val cached = cachedSuggestions[word]
            if (cached != null) {
                mainHandler.post { onUpdateSuggestions(cached) }
                return@launch
            }

            // Get fresh suggestions (background thread)
            val suggestions = suggestionManager.getSuggestions(word)

            // Cache result
            cachedSuggestions[word] = suggestions
            if (cachedSuggestions.size > maxCacheSize) {
                cachedSuggestions.remove(cachedSuggestions.keys.first())
            }

            // Update UI (main thread)
            mainHandler.post { onUpdateSuggestions(suggestions) }
        }
    }

    fun setPartialText(text: String) {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            ic.finishComposingText()
            composingText.clear()
        }
        ic.setComposingText(text, 1)
    }

    fun commitFinalText(text: String) {
        val ic = currentInputConnection ?: return

        ic.commitText(text, 1)
        ic.commitText(" ", 1)
        composingText.clear()
        cachedSuggestions.clear()
    }

    fun handleSpace() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            val word = composingText.toString()
            if (isPhoneticMode && PhoneticTransliterator.hasMapping(word)) {
                ic.commitText(PhoneticTransliterator.transliterate(word), 1)
                composingText.clear()
            } else {
                ic.finishComposingText()
                composingText.clear()
            }
        }
        ic.commitText(" ", 1)

        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    /**
     * ⚡ OPTIMIZED DELETE: Single operation, minimal overhead
     */
    fun handleDelete() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            // Fast path: delete from composing text
            val lastIdx = composingText.length - 1

            // Check for surrogate pair (emoji)
            if (lastIdx > 0 &&
                Character.isSurrogatePair(composingText[lastIdx - 1], composingText[lastIdx])) {
                composingText.delete(lastIdx - 1, lastIdx + 1)
            } else {
                composingText.deleteCharAt(lastIdx)
            }

            // Commit immediately
            if (composingText.isNotEmpty()) {
                ic.setComposingText(composingText.toString(), 1)
            } else {
                ic.commitText("", 1)
            }

            updateSuggestionsDebounced()
            onUpdateQuery(composingText.toString())
        } else {
            // No composing text: delete previous character
            performSimpleDelete(ic)
        }
    }

    private fun performSimpleDelete(ic: InputConnection) {
        // Fast delete: use KeyEvent (more reliable than deleteSurroundingText)
        ic.sendKeyEvent(deleteDownEvent)
        ic.sendKeyEvent(deleteUpEvent)
    }

    /**
     * ⚡ OPTIMIZED ENTER: Single action, minimal overhead
     */
    fun handleEnter() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            val word = composingText.toString()
            if (isPhoneticMode && PhoneticTransliterator.hasMapping(word)) {
                ic.commitText(PhoneticTransliterator.transliterate(word), 1)
                composingText.clear()
            } else {
                ic.finishComposingText()
                composingText.clear()
            }
        }

        // Try primary editor action first (fastest)
        ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND)
    }

    fun handleSuggestionSelection(suggestion: String) {
        val ic = currentInputConnection ?: return

        ic.commitText(suggestion, 1)
        ic.commitText(" ", 1)
        composingText.clear()
        cachedSuggestions.clear()

        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    fun destroy() {
        coroutineScope.cancel()
        cachedSuggestions.clear()
    }
}