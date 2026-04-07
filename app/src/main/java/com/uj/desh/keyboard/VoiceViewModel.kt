package com.uj.desh.keyboard

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel

/**
 * ViewModel for Voice Typing feature.
 */
class VoiceViewModel : ViewModel() {
    
    var voiceState by mutableStateOf(VoiceInputManager.VoiceState.IDLE)
        private set
    
    var partialText by mutableStateOf("")
        private set
        
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun onStateChange(state: VoiceInputManager.VoiceState) {
        voiceState = state
        if (state == VoiceInputManager.VoiceState.LISTENING) {
            errorMessage = null
            partialText = ""
        }
    }

    fun updatePartialText(text: String) {
        partialText = text
    }

    fun setError(message: String) {
        errorMessage = message
    }
}
