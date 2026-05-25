package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.ui.activities.SettingsActivity

@Composable
fun VoiceRow(
    voiceViewModel: VoiceViewModel,
    textColor: Color,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onExit: () -> Unit,
    heightScale: Float = 1.0f
) {
    val context = LocalContext.current
    val googleBlue = Color(0xFF1A73E8)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
            .background(if (textColor == Color.White) Color(0xFF1F1F1F) else Color(0xFFF1F3F4)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor.copy(0.7f), modifier = Modifier.size(24.dp))
                }
                
                Text(
                    text = when (voiceViewModel.voiceState) {
                        STTState.LISTENING -> "Tap to pause"
                        STTState.PROCESSING -> "Processing..."
                        STTState.ERROR -> "Try again"
                        else -> "Speak now"
                    },
                    modifier = Modifier.weight(1f),
                    color = textColor.copy(0.8f),
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Normal
                )
                
                // Balance for the back arrow
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Main Area with Mic and Side Buttons
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings Icon
                IconButton(
                    onClick = { 
                        context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Settings, null, tint = textColor.copy(0.6f), modifier = Modifier.size(28.dp))
                }

                // Central Mic with Pulse
                Box(contentAlignment = Alignment.Center) {
                    if (voiceViewModel.voiceState == STTState.LISTENING) {
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        repeat(2) { i ->
                            val scale by infiniteTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = 2.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1200, delayMillis = i * 600, easing = LinearOutSlowInEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "pulse_$i"
                            )
                            val alpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1200, delayMillis = i * 600, easing = LinearOutSlowInEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "alpha_$i"
                            )
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        this.alpha = alpha
                                    }
                                    .background(googleBlue, CircleShape)
                            )
                        }
                    }

                    // The Blue Mic Button
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(if (voiceViewModel.voiceState == STTState.LISTENING) googleBlue else textColor.copy(0.1f))
                            .clickable { onToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (voiceViewModel.voiceState == STTState.LISTENING) Color.White else textColor.copy(0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Delete/Backspace Icon
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor.copy(0.6f), modifier = Modifier.size(28.dp))
                }
            }
            
            // Bottom Logo/Status
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (voiceViewModel.partialText.isNotEmpty()) {
                    Text(
                        text = voiceViewModel.partialText,
                        color = textColor.copy(0.5f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                Text(
                    text = "Global Keyboard",
                    color = textColor.copy(0.4f),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Normal
                )
            }
        }
    }
}
