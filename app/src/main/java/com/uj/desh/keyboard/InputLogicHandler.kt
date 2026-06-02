package com.uj.desh.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * PERFORMANCE-OPTIMISED InputLogicHandler
 *
 * Fixes vs previous version:
 * 1. True debounce with Job cancellation — last keystroke always wins.
 * 2. Word snapshot before background dispatch — no data race on composingText.
 * 3. Tracks secondLastCommittedWord for trigram/bigram-2 APIs in HeliSuggest/NgramPredictor.
 * 4. beginBatchEdit/endBatchEdit wraps multi-step IC operations → one render frame.
 * 5. deleteSurroundingText instead of sendKeyEvent for non-composing deletes.
 * 6. Reduced debounce 80ms → 60ms for snappier suggestions.
 * 7. LRU cache keyed per-word, thread-safe with synchronized{}.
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
    private val coroutineScope = CoroutineScope(Dispatchers.IO)

    private val composingText = StringBuilder()
    private var lastCommittedWord: String? = null
    // FIX: track second-to-last word for HeliSuggest / NgramPredictor bigram-2 APIs
    private var secondLastCommittedWord: String? = null

    @Volatile private var isSelectingSuggestion = false

    // True debounce via Job cancellation
    private var suggestionJob: Job? = null
    private val suggestionDebounceMs = 60L

    // Thread-safe LRU cache
    private val cachedSuggestions = LinkedHashMap<String, List<String>>(16, 0.75f, true)
    private val maxCacheSize = 60

    private val emptySuggestionsList = emptyList<String>()

    // ── helpers to keep word history in sync ────────────────────────────────
    private fun commitWord(word: String) {
        secondLastCommittedWord = lastCommittedWord
        lastCommittedWord = word
    }

    // ────────────────────────────────────────────────────────────────────────

    fun setInputConnection(ic: InputConnection?, editorInfo: EditorInfo? = null) {
        currentInputConnection = ic
        if (editorInfo != null) currentEditorInfo = editorInfo
        composingText.clear()
        lastCommittedWord = null
        secondLastCommittedWord = null
        suggestionJob?.cancel()
        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    fun resetComposingState() {
        if (composingText.isNotEmpty()) composingText.clear()
        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    fun onCursorMoved(newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        if (isSelectingSuggestion) return
        if (composingText.isEmpty()) return
        if (candidatesStart == -1 && candidatesEnd == -1) { resetComposingState(); return }
        if (newSelStart != candidatesEnd || newSelEnd != candidatesEnd) {
            currentInputConnection?.finishComposingText()
            resetComposingState()
        }
    }

    fun handleText(text: String) {
        val ic = currentInputConnection ?: return

        val isSingleChar = text.length == 1 ||
                (text.length == 2 && Character.isSurrogatePair(text[0], text[1]))

        if (isSingleChar && (text[0].isLetterOrDigit() || Character.isLetter(text[0].code))) {
            composingText.append(text)
            ic.setComposingText(composingText.toString(), 1)
            updateSuggestionsDebounced()
            onUpdateQuery(composingText.toString())
        } else {
            if (composingText.isNotEmpty()) {
                val word = composingText.toString()
                ic.beginBatchEdit()
                heliSuggest.onWordCommitted(word, lastCommittedWord, secondLastCommittedWord)
                commitWord(word)
                ic.finishComposingText()
                ic.commitText(text, 1)
                ic.endBatchEdit()
                composingText.clear()
            } else {
                ic.commitText(text, 1)
            }
            updateSuggestionsDebounced(forceUpdate = true)
            onUpdateQuery("")
        }
    }

    /**
     * True debounce: cancel pending job → relaunch → wait → compute.
     * Snapshot composingText/prevWords NOW on main thread (no race).
     */
    private fun updateSuggestionsDebounced(forceUpdate: Boolean = false) {
        suggestionJob?.cancel()
        val wordSnapshot  = composingText.toString()
        val prevWord      = lastCommittedWord
        val secondPrevWord = secondLastCommittedWord

        suggestionJob = coroutineScope.launch {
            if (!forceUpdate) delay(suggestionDebounceMs)

            val cached = synchronized(cachedSuggestions) { cachedSuggestions[wordSnapshot] }
            if (cached != null) { mainHandler.post { onUpdateSuggestions(cached) }; return@launch }

            val suggestions = if (wordSnapshot.isNotEmpty()) {
                val engineSuggestions = SuggestionEngine.suggest(wordSnapshot)
                val heliSuggestions   = heliSuggest.getSuggestions(
                    wordSnapshot, prevWord, isPhoneticMode, secondPrevWord
                )
                (engineSuggestions + heliSuggestions).distinct().take(5)
            } else {
                heliSuggest.getSuggestions("", prevWord, isPhoneticMode, secondPrevWord)
            }

            synchronized(cachedSuggestions) {
                if (cachedSuggestions.size >= maxCacheSize)
                    cachedSuggestions.entries.iterator().let { it.next(); it.remove() }
                cachedSuggestions[wordSnapshot] = suggestions
            }
            mainHandler.post { onUpdateSuggestions(suggestions) }
        }
    }

    fun setPartialText(text: String) {
        val ic = currentInputConnection ?: return
        if (composingText.isNotEmpty()) { ic.finishComposingText(); composingText.clear() }
        ic.setComposingText(text, 1)
    }

    fun commitFinalText(text: String) {
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        ic.commitText(text, 1)
        ic.commitText(" ", 1)
        ic.endBatchEdit()

        heliSuggest.onWordCommitted(text, lastCommittedWord, secondLastCommittedWord)
        commitWord(text)
        composingText.clear()
        synchronized(cachedSuggestions) { cachedSuggestions.clear() }
        updateSuggestionsDebounced(forceUpdate = true)
    }

    fun handleSpace() {
        val ic = currentInputConnection ?: return

        ic.beginBatchEdit()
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
            heliSuggest.onWordCommitted(committedWord, lastCommittedWord, secondLastCommittedWord)
            commitWord(committedWord)
        }
        ic.commitText(" ", 1)
        ic.endBatchEdit()

        updateSuggestionsDebounced(forceUpdate = true)
        onUpdateQuery("")
    }

    fun handleDelete() {
        val ic = currentInputConnection ?: return

        if (composingText.isNotEmpty()) {
            val before = ic.getTextBeforeCursor(composingText.length, 0)
            if (before == null || before.toString() != composingText.toString()) {
                composingText.clear()
                onUpdateSuggestions(emptySuggestionsList)
                onUpdateQuery("")
                performSimpleDelete(ic)
                return
            }

            val lastIdx = composingText.length - 1
            if (lastIdx > 0 &&
                Character.isSurrogatePair(composingText[lastIdx - 1], composingText[lastIdx])) {
                composingText.delete(lastIdx - 1, lastIdx + 1)
            } else {
                composingText.deleteCharAt(lastIdx)
            }

            if (composingText.isNotEmpty()) ic.setComposingText(composingText.toString(), 1)
            else ic.commitText("", 1)

            updateSuggestionsDebounced()
            onUpdateQuery(composingText.toString())
        } else {
            performSimpleDelete(ic)
            lastCommittedWord = null
            updateSuggestionsDebounced()
        }
    }

    private fun performSimpleDelete(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(2, 0)
        if (before != null && before.length >= 2 &&
            Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])) {
            ic.deleteSurroundingText(2, 0)
        } else {
            // deleteSurroundingText is faster than sendKeyEvent (no IME dispatch pipeline)
            ic.deleteSurroundingText(1, 0)
        }
    }

    fun handleEnter() {
        val ic = currentInputConnection ?: return

        ic.beginBatchEdit()
        if (composingText.isNotEmpty()) {
            val word = composingText.toString()
            var committedWord = word
            if (isPhoneticMode && PhoneticTransliterator.hasMapping(word)) {
                committedWord = PhoneticTransliterator.transliterate(word)
                ic.commitText(committedWord, 1)
            } else {
                ic.finishComposingText()
            }
            heliSuggest.onWordCommitted(committedWord, lastCommittedWord, secondLastCommittedWord)
            commitWord(committedWord)
            composingText.clear()
        }

        val info = currentEditorInfo
        if (info != null) {
            val imeAction = info.imeOptions and EditorInfo.IME_MASK_ACTION
            val isMultiLine = (info.inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0
            if (isMultiLine) {
                ic.commitText("\n", 1)
                ic.endBatchEdit()
                return
            }
            when (imeAction) {
                EditorInfo.IME_ACTION_SEND,
                EditorInfo.IME_ACTION_GO,
                EditorInfo.IME_ACTION_SEARCH,
                EditorInfo.IME_ACTION_DONE,
                EditorInfo.IME_ACTION_NEXT -> {
                    ic.performEditorAction(imeAction)
                    ic.endBatchEdit()
                    return
                }
            }
        }
        ic.commitText("\n", 1)
        ic.endBatchEdit()

        onUpdateSuggestions(emptySuggestionsList)
        onUpdateQuery("")
    }

    fun handleSuggestionSelection(suggestion: String) {
        val ic = currentInputConnection ?: return
        isSelectingSuggestion = true
        try {
            ic.beginBatchEdit()
            if (composingText.isNotEmpty()) {
                ic.setComposingText(suggestion, 1)
                ic.finishComposingText()
            } else {
                ic.commitText(suggestion, 1)
            }
            ic.commitText(" ", 1)
            ic.endBatchEdit()

            heliSuggest.onWordCommitted(suggestion, lastCommittedWord, secondLastCommittedWord)
            commitWord(suggestion)
        } finally {
            isSelectingSuggestion = false
            composingText.clear()
            synchronized(cachedSuggestions) { cachedSuggestions.clear() }
        }

        updateSuggestionsDebounced(forceUpdate = true)
        onUpdateQuery("")
    }

    fun destroy() {
        suggestionJob?.cancel()
        coroutineScope.cancel()
        synchronized(cachedSuggestions) { cachedSuggestions.clear() }
    }
}