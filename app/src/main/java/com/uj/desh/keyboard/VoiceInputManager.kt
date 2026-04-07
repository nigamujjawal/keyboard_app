package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

/**
 * Manages speech recognition using Android's SpeechRecognizer.
 */
class VoiceInputManager(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onStateChange: (VoiceState) -> Unit
) : RecognitionListener {

    enum class VoiceState {
        IDLE, LISTENING, PROCESSING, ERROR
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private val recognizerIntent: Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition not available on this device")
            return
        }

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(this@VoiceInputManager)
                startListening(recognizerIntent)
            }
            onStateChange(VoiceState.LISTENING)
        } catch (e: Exception) {
            Log.e("VoiceInputManager", "Error starting speech recognition: ${e.message}")
            onError(e.message ?: "Unknown error")
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        onStateChange(VoiceState.IDLE)
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    // RecognitionListener Implementations
    override fun onReadyForSpeech(params: Bundle?) {
        Log.d("VoiceInputManager", "Ready for speech")
    }

    override fun onBeginningOfSpeech() {
        Log.d("VoiceInputManager", "Beginning of speech")
    }

    override fun onRmsChanged(rmsdB: Float) {
        // Can be used for audio visualization if needed
    }

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {
        onStateChange(VoiceState.PROCESSING)
    }

    override fun onError(error: Int) {
        val message = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No match found"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Speech recognition error: $error"
        }
        Log.e("VoiceInputManager", "Error: $message")
        onError(message)
        onStateChange(VoiceState.ERROR)
    }

    override fun onResults(results: Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            onResult(matches[0])
        }
        onStateChange(VoiceState.IDLE)
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            onPartialResult(matches[0])
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}
}
