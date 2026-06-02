package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    
    val ring1Scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring1_scale"
    )
    
    val ring2Scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring2_scale"
    )
    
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

                // Central Mic with Pulse & Status Badge
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val isListening = voiceViewModel.voiceState == STTState.LISTENING
                    
                    Box(
                        modifier = Modifier.size(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isListening) {
                            // Outer Ring
                            Box(
                                modifier = Modifier
                                    .size((80 * ring2Scale).dp)
                                    .background(Color(0xFFE4F1F6).copy(alpha = 0.6f), CircleShape)
                            )

                            // Middle Ring
                            Box(
                                modifier = Modifier
                                    .size((80 * ring1Scale).dp)
                                    .background(Color(0xFF98C5DF).copy(alpha = 0.8f), CircleShape)
                            )
                        }

                        // The Blue Mic Button
                        val darkBlue = Color(0xFF2B5EAE)
                        val lightBlueIcon = Color(0xFFA2BCE8)

                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(if (isListening) darkBlue else textColor.copy(0.1f))
                                .clickable { onToggle() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = if (isListening) lightBlueIcon else textColor.copy(0.5f),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Clear visual indicator badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isListening) Color(0xFFE8F5E9) else Color(0xFFFFEBEE))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        color = if (isListening) Color(0xFF4CAF50) else Color(0xFFF44336),
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isListening) "MIC ON" else "MIC OFF",
                                color = if (isListening) Color(0xFF2E7D32) else Color(0xFFC62828),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
