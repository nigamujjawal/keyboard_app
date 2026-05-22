package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

/**
 * Manages speech recognition lifecycle as per HeliBoard approach.
 */
class SpeechToTextHandler(
    private val mContext: Context
) : RecognitionListener {

    private var mSpeechRecognizer: SpeechRecognizer? = null
    private var mCallback: SpeechToTextCallback? = null
    private var mIsListening = false

    private val mRecognizerIntent: Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        // Try to increase silence timeout (supported on some devices/Google versions)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
    }

    /**
     * Start listening for speech input.
     */
    fun startListening(languageCode: String = "en-US") {
        Log.d("SpeechToTextHandler", "startListening called with language: $languageCode")
        if (!SpeechRecognizer.isRecognitionAvailable(mContext)) {
            Log.e("SpeechToTextHandler", "Speech recognition NOT available on this device")
            mCallback?.onSpeechError("Speech recognition not available")
            return
        }

        try {
            // Cancel any current session first to ensure a fresh state
            mSpeechRecognizer?.cancel()
            
            if (mSpeechRecognizer == null) {
                initializeSpeechRecognizer()
            }
            
            mRecognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            mRecognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
            mRecognizerIntent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, languageCode)
            
            mSpeechRecognizer?.startListening(mRecognizerIntent)
            mIsListening = true
            mCallback?.onListeningStarted()
            Log.d("SpeechToTextHandler", "startListening successful")
        } catch (e: Exception) {
            Log.e("SpeechToTextHandler", "Error starting speech recognition: ${e.message}")
            mCallback?.onSpeechError(e.message ?: "Unknown error")
            // If it crashed, destroy it so it can be re-initialized next time
            destroy()
        }
    }

    /**
     * Stop listening for speech input.
     */
    fun stopListening() {
        Log.d("SpeechToTextHandler", "stopListening called")
        mSpeechRecognizer?.stopListening()
        mIsListening = false
    }

    /**
     * Set the callback for speech events.
     */
    fun setCallback(callback: SpeechToTextCallback) {
        mCallback = callback
    }

    /**
     * Destroy resources when no longer needed.
     */
    fun destroy() {
        if (mSpeechRecognizer != null) {
            Log.d("SpeechToTextHandler", "fully destroying recognizer")
            mSpeechRecognizer?.cancel()
            mSpeechRecognizer?.destroy()
            mSpeechRecognizer = null
        }
        mIsListening = false
    }

    private fun initializeSpeechRecognizer() {
        Log.d("SpeechToTextHandler", "initializing speech recognizer")
        mSpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(mContext)
        mSpeechRecognizer?.setRecognitionListener(this)
    }

    /**
     * Get user-readable error message from error code.
     */
    private fun getErrorMessage(errorCode: Int): String {
        return when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No match found"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Speech recognition error: $errorCode"
        }
    }

    // RecognitionListener implementation
    override fun onReadyForSpeech(params: Bundle?) {
        Log.d("SpeechToTextHandler", "onReadyForSpeech")
    }

    override fun onBeginningOfSpeech() {
        Log.d("SpeechToTextHandler", "onBeginningOfSpeech")
    }

    override fun onRmsChanged(rmsdB: Float) {
        mCallback?.onRmsChanged(rmsdB)
    }

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {
        Log.d("SpeechToTextHandler", "onEndOfSpeech")
        mIsListening = false
        mCallback?.onListeningEnded()
    }

    override fun onError(error: Int) {
        val errorMessage = getErrorMessage(error)
        Log.e("SpeechToTextHandler", "onError: $errorMessage ($error)")
        mCallback?.onSpeechError(errorMessage)
        mIsListening = false
        mCallback?.onListeningEnded()
        
        // On some devices, ERROR_CLIENT or ERROR_RECOGNIZER_BUSY requires a full recreation
        if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
            destroy()
        }
    }

    override fun onResults(results: Bundle?) {
        Log.d("SpeechToTextHandler", "onResults")
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            Log.d("SpeechToTextHandler", "Result found: ${matches[0]}")
            mCallback?.onSpeechResult(matches[0])
        } else {
            Log.d("SpeechToTextHandler", "No results found in onResults")
        }
        mIsListening = false
        mCallback?.onListeningEnded()
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            mCallback?.onPartialResults(matches[0])
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}
}
