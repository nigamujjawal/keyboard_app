package com.uj.desh.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.inputmethod.InputConnection

/**
 * Handle input events and suggestion logic like HeliBoard's InputLogic.
 */
class InputLogicHandler(
    context: Context,
    private val onUpdateSuggestions: (List<String>) -> Unit,
    private val onUpdateQuery: (String) -> Unit = {}
) {
    private val suggestionManager = SuggestionManager(context)
    private var currentInputConnection: InputConnection? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    
    // Tracks current word being composed
    private val composingText = StringBuilder()

    fun setInputConnection(ic: InputConnection?) {
        currentInputConnection = ic
        // Reset state on connection change
        composingText.clear()
        onUpdateSuggestions(emptyList())
        onUpdateQuery("")
    }

    fun handleText(text: String) {
        currentInputConnection?.let { ic ->
            if (text.length == 1 && (text[0].isLetter() || text[0].isDigit())) {
                composingText.append(text)
                ic.setComposingText(composingText.toString(), 1)
                updateSuggestions()
                onUpdateQuery(composingText.toString())
            } else {
                // If it's punctuation or a full word, commit the existing composing text first
                commitWord()
                ic.commitText(text, 1)
            }
        }
    }

    fun handleSpace() {
        commitWord()
        currentInputConnection?.commitText(" ", 1)
    }

    private fun commitWord() {
        if (composingText.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            composingText.clear()
            onUpdateSuggestions(emptyList())
            onUpdateQuery("")
        }
    }

    fun handleDelete() {
        if (composingText.isNotEmpty()) {
            composingText.deleteAt(composingText.length - 1)
            if (composingText.isNotEmpty()) {
                currentInputConnection?.setComposingText(composingText.toString(), 1)
            } else {
                currentInputConnection?.commitText("", 1)
            }
            updateSuggestions()
            onUpdateQuery(composingText.toString())
        } else {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
    }

    fun handleEnter() {
        commitWord()
        currentInputConnection?.let { ic ->
            // In most messaging apps like WhatsApp, KEYCODE_ENTER often works 
            // if we send it twice or combined with an editor action.
            
            // 1. Try default editor action
            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND)
            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_GO)
            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_DONE)
            ic.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED)
            
            // 2. Fallback to Enter keys
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    fun handleSuggestionSelection(suggestion: String) {
        currentInputConnection?.let { ic ->
            ic.commitText(suggestion, 1)
            ic.commitText(" ", 1)
            composingText.clear()
            onUpdateSuggestions(emptyList())
            onUpdateQuery("")
        }
    }

    private fun updateSuggestions() {
        mainHandler.post {
            val suggestions = suggestionManager.getSuggestions(composingText.toString())
            onUpdateSuggestions(suggestions)
        }
    }
}
