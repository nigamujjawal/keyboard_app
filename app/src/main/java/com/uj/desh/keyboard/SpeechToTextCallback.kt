package com.uj.desh.keyboard

/**
 * Interface to notify the keyboard of speech events.
 */
interface SpeechToTextCallback {
    /**
     * Called when text is successfully recognized.
     */
    fun onSpeechResult(result: String)

    /**
     * Called when an error occurs during recognition.
     */
    fun onSpeechError(error: String)

    /**
     * Called when the recognizer has started listening.
     */
    fun onListeningStarted()

    /**
     * Called when the recognizer has stopped listening.
     */
    fun onListeningEnded()
    
    /**
     * Optional: Called when volume levels change.
     */
    fun onRmsChanged(rmsdB: Float) {}
    
    /**
     * Optional: Called when partial results are available.
     */
    fun onPartialResults(partial: String) {}
}
