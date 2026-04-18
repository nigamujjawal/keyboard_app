package com.uj.desh.keyboard

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel

/**
 * States for Speech-to-Text integration.
 */
enum class STTState {
    IDLE, LISTENING, PROCESSING, ERROR
}

/**
 * ViewModel for Voice Typing feature.
 */
class VoiceViewModel : ViewModel() {
    
    var voiceState by mutableStateOf(STTState.IDLE)
        private set

    var isVoiceVisible by mutableStateOf(false)
    
    var partialText by mutableStateOf("")
        private set
        
    var errorMessage by mutableStateOf<String?>(null)
        private set

    var volumeLevel by mutableStateOf(0f)
        private set

    fun onStateChange(state: STTState) {
        voiceState = state
        if (state == STTState.LISTENING) {
            errorMessage = null
            partialText = ""
            volumeLevel = 0f
        }
    }

    fun updatePartialText(text: String) {
        partialText = text
    }

    fun updateVolume(rms: Float) {
        // Normalize RMS values (usually -2 to 10 or similar) to 0.0 to 1.0 range
        val normalized = (rms + 2f) / 12f
        volumeLevel = normalized.coerceIn(0f, 1f)
    }

    fun setError(message: String) {
        errorMessage = message
        voiceState = STTState.ERROR
    }
}
