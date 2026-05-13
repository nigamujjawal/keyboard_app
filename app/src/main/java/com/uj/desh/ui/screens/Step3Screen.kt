package com.uj.desh.ui.screens

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.*

@Composable
fun Step3KeyboardReadyScreen(
    onDone: () -> Unit
) {
    val context = LocalContext.current

    // TextToSpeech state
    var textToSpeech by remember { mutableStateOf<TextToSpeech?>(null) }

    // ✅ NEW: Audio muted state
    var isMuted by remember { mutableStateOf(false) }

    // Initialize TextToSpeech and play success audio when screen opens
    LaunchedEffect(Unit) {
        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Play success audio automatically when screen opens (only if not muted)
                if (!isMuted) {
                    playSuccessAudio(textToSpeech, context)
                }
            }
        }
    }

    // Cleanup TextToSpeech when composable is disposed
    DisposableEffect(Unit) {
        onDispose {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(120.dp))

        // Checkmark Icon
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    color = Color(0xFF2D7A5E),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Success",
                tint = Color.White,
                modifier = Modifier.size(60.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Success Message
        Text(
            text = "Keyboard is ready",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1B4D3E),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Description
        Text(
            text = "Your Desh Hindi Keyboard is now ready to use",
            fontSize = 16.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ✅ CHANGED: Audio Mute/Unmute Button
        IconButton(
            onClick = {
                isMuted = !isMuted

                if (!isMuted) {
                    // When unmuted, play success audio
                    if (textToSpeech != null) {
                        playSuccessAudio(textToSpeech, context)
                    }
                } else {
                    // When muted, stop any playing audio
                    textToSpeech?.stop()
                }
            },
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = Color(0xFFE0F2F1),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                contentDescription = if (isMuted) "Unmute Audio" else "Mute Audio",
                tint = Color(0xFF00BCD4),
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Done Button
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2D7A5E)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Done",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(250.dp))
    }
}

// Text-to-Speech Helper Function
private fun playSuccessAudio(textToSpeech: TextToSpeech?, context: Context) {
    textToSpeech?.let {
        it.language = Locale("hi", "IN")
        it.setPitch(1.0f)
        it.setSpeechRate(0.9f)

        val text = "शानदार! आपने सही कीबोर्ड चुना है। अब आगे के स्टेप पर जाएं।"
        it.speak(text, TextToSpeech.QUEUE_FLUSH, null)
    }
}