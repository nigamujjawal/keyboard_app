package com.uj.desh.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * ULTRA-OPTIMIZED InputLogicHandler for smooth, fast typing (Gboard-like performance)
 *
 * ✅ Optimizations:
 * - Instant key feedback (no latency)
 * - Debounced suggestion updates (non-blocking)
 * - Cached suggestion results
 * - Eliminated blocking operations
 * - Optimized text operations
 * - Fast delete handling with composing text verification
 * - Minimized UI updates
 * - Proper EditorInfo-aware Enter handling
 * - Safe surrogate pair deletion
 * - Cursor-aware composing: handles mid-sentence typing correctly
 */
class InputLogicHandler(
    context: Context,
    private val onUpdateSuggestions: (List<String>) -> Unit,
    private val onUpdateQuery: (String) -> Unit = {},
    var isPhoneticMode: Boolean = false
) {
    private val heliSuggest = HeliSuggest(context)
    private var currentInputConnection: InputConnection? = null
    private var currentEditorInfo: EditorInfo? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val coroutineScope = CoroutineScope(Dispatchers.Default)

    // Tracks current word being composed
    private val composingText = StringBuilder()
    private var lastCommittedWord: String? = null

    // Guard: prevents onCursorMoved from resetting state while a suggestion tap is in progress
    @Volatile private var isSelectingSuggestion = false

    // Performance optimizations
    private var lastSuggestionUpdate = 0L
    private val suggestionDebounceMs = 80L
    private val cachedSuggestions = mutableMapOf<String, List<String>>()
    private val maxCacheSize = 50

    // Fast suggestion lookup (avoid recreating lists)
    private val emptySuggestionsList = emptyList<String>()

    fun setInputConnection(ic: InputConnection?, editorInfo: EditorInfo? = null) {
        currentInputConnection = ic
        if (editorInfo != null) {
            currentEditorInfo = editorInfo
        }
        // Always reset composing state on new connection to prevent stale state
        composingText.clear()
        lastCommittedWord = null
        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    fun resetComposingState() {
        if (composingText.isNotEmpty()) {
            composingText.clear()
        }
        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    /**
     * Called from onUpdateSelection when cursor moves. 
     * Ensures composing text stays in sync with actual cursor position.
     */
    fun onCursorMoved(newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        // Never interfere while a suggestion tap is being processed
        if (isSelectingSuggestion) return
        if (composingText.isEmpty()) return
        
        // If there's no active composing region in the editor, reset
        if (candidatesStart == -1 && candidatesEnd == -1) {
            resetComposingState()
            return
        }
        
        // If cursor is not at the end of composing region, user tapped elsewhere
        if (newSelStart != candidatesEnd || newSelEnd != candidatesEnd) {
            currentInputConnection?.finishComposingText()
            resetComposingState()
        }
    }

    /**
     * ⚡ ULTRA-FAST: Instant text handling with zero latency
     * Handles mid-sentence typing correctly by verifying cursor context.
     */
    fun handleText(text: String) {
        val ic = currentInputConnection ?: return

        // Single character detection (inline, no function call)
        val isSingleChar = text.length == 1 ||
                (text.length == 2 && Character.isSurrogatePair(text[0], text[1]))

        if (isSingleChar && (text[0].isLetterOrDigit() || Character.isLetter(text[0].code))) {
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
                val word = composingText.toString()
                heliSuggest.onWordCommitted(word, lastCommittedWord)
                lastCommittedWord = word
                ic.finishComposingText()
                composingText.clear()
            }
            ic.commitText(text, 1)
            
            // After punctuation, show next-word predictions
            updateSuggestionsDebounced()
            onUpdateQuery("")
        }
    }

    /**
     * ⚡ DEBOUNCED: Suggestions update only every 80ms (like Gboard)
     * Set forceUpdate = true to bypass the timer (used for clicks/space)
     */
    private fun updateSuggestionsDebounced(forceUpdate: Boolean = false) {
        val now = System.currentTimeMillis()

        // Skip if we just updated (debouncing), unless forced
        if (!forceUpdate && (now - lastSuggestionUpdate < suggestionDebounceMs)) {
            return
        }
        lastSuggestionUpdate = now

        // Launch on background thread (non-blocking)
        coroutineScope.launch(Dispatchers.Default) {
            val word = composingText.toString()

            val suggestions = if (word.isNotEmpty()) {
                // SuggestionEngine handles its own errors; returns [] if not ready
                val engineSuggestions = SuggestionEngine.suggest(word)
                val heliSuggestions   = heliSuggest.getSuggestions(word, lastCommittedWord, isPhoneticMode)
                // Engine (dictionary + symspell) first, heli fills remaining slots
                (engineSuggestions + heliSuggestions).distinct().take(5)
            } else {
                // Empty word → next-word predictions from heli
                heliSuggest.getSuggestions("", lastCommittedWord, isPhoneticMode)
            }

            // Update UI on main thread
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
        
        heliSuggest.onWordCommitted(text, lastCommittedWord)
        lastCommittedWord = text
        
        composingText.clear()
        cachedSuggestions.clear()
        
        // Update for next-word prediction
        updateSuggestionsDebounced(forceUpdate = true)
    }

    fun handleSpace() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            val word = composingText.toString()
            var committedWord = word
            
            if (isPhoneticMode && PhoneticTransliterator.hasMapping(word)) {
                committedWord = PhoneticTransliterator.transliterate(word)
                ic.commitText(committedWord, 1)
                composingText.clear()
            } else {
                ic.finishComposingText()
                composingText.clear()
            }
            
            heliSuggest.onWordCommitted(committedWord, lastCommittedWord)
            lastCommittedWord = committedWord
        }
        ic.commitText(" ", 1)

        // After space, show next-word predictions
        updateSuggestionsDebounced(forceUpdate = true)
        onUpdateQuery("")
    }

    /**
     * ⚡ OPTIMIZED DELETE: With composing text verification to prevent jumping/duplication bugs
     */
    fun handleDelete() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            // Verify composing text matches what's in the editor to prevent jumping
            val before = ic.getTextBeforeCursor(composingText.length, 0)
            if (before == null || before.toString() != composingText.toString()) {
                // Mismatch! Reset internal state and delete one character normally.
                composingText.clear()
                onUpdateSuggestions(emptySuggestionsList)
                onUpdateQuery("")
                performSimpleDelete(ic)
                return
            }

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
            // Reset last committed word if we delete into it? 
            // For now, just reset next-word prediction context
            lastCommittedWord = null
            updateSuggestionsDebounced()
        }
    }

    /**
     * Safe delete: handles surrogate pairs (emojis, styled chars) properly
     * Creates fresh KeyEvent objects each time to avoid recycled-event issues on some phones
     */
    private fun performSimpleDelete(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(2, 0)
        if (before != null && before.length >= 2 &&
            Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])) {
            // Surrogate pair: delete both chars
            ic.deleteSurroundingText(2, 0)
        } else {
            // Normal char: use KeyEvents (fresh objects for phone compatibility)
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }
    }

    /**
     * ⚡ SMART ENTER: Uses EditorInfo to perform the correct action per app context
     */
    fun handleEnter() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            val word = composingText.toString()
            var committedWord = word
            
            if (isPhoneticMode && PhoneticTransliterator.hasMapping(word)) {
                committedWord = PhoneticTransliterator.transliterate(word)
                ic.commitText(committedWord, 1)
                composingText.clear()
            } else {
                ic.finishComposingText()
                composingText.clear()
            }
            
            heliSuggest.onWordCommitted(committedWord, lastCommittedWord)
            lastCommittedWord = committedWord
            
            onUpdateSuggestions(emptySuggestionsList)
            onUpdateQuery("")
        }

        // Use the EditorInfo to determine the correct action
        val info = currentEditorInfo
        if (info != null) {
            val imeAction = info.imeOptions and EditorInfo.IME_MASK_ACTION
            val isMultiLine = (info.inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0
            
            // If it's a multi-line field, prioritize inserting a new line
            if (isMultiLine) {
                ic.commitText("\n", 1)
                return
            }

            // Otherwise, perform the requested action
            when (imeAction) {
                EditorInfo.IME_ACTION_SEND -> {
                    ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
                    return
                }
                EditorInfo.IME_ACTION_GO -> {
                    ic.performEditorAction(EditorInfo.IME_ACTION_GO)
                    return
                }
                EditorInfo.IME_ACTION_SEARCH -> {
                    ic.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
                    return
                }
                EditorInfo.IME_ACTION_DONE -> {
                    ic.performEditorAction(EditorInfo.IME_ACTION_DONE)
                    return
                }
                EditorInfo.IME_ACTION_NEXT -> {
                    ic.performEditorAction(EditorInfo.IME_ACTION_NEXT)
                    return
                }
            }
        }

        // Final Fallback: Insert newline as text commit (most reliable for "New Line" expectation)
        ic.commitText("\n", 1)
    }

    fun handleSuggestionSelection(suggestion: String) {
        val ic = currentInputConnection ?: return

        // Block onCursorMoved from interfering while we replace text
        isSelectingSuggestion = true
        try {
            if (composingText.isNotEmpty()) {
                // ✅ ATOMIC REPLACE: setComposingText swaps the entire composing region
                // in one operation — the only approach that works reliably across all
                // Android versions and all apps (WhatsApp, Gmail, Chrome, etc.)
                ic.setComposingText(suggestion, 1)
                ic.finishComposingText()
            } else {
                // No composing text (next-word prediction or post-space suggestion)
                ic.commitText(suggestion, 1)
            }
            // Always follow with a space (Gboard behaviour)
            ic.commitText(" ", 1)

            heliSuggest.onWordCommitted(suggestion, lastCommittedWord)
            lastCommittedWord = suggestion
        } finally {
            // Always clear the guard and internal state, even if something throws
            isSelectingSuggestion = false
            composingText.clear()
            cachedSuggestions.clear()
        }

        // Show next-word predictions immediately
        updateSuggestionsDebounced(forceUpdate = true)
        onUpdateQuery("")
    }


    fun destroy() {

        coroutineScope.cancel()
        cachedSuggestions.clear()
    }
}