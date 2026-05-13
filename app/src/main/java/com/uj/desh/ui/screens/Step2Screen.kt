package com.uj.desh.ui.screens

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.*

data class KeyboardOption(
    val name: String,
    val subtitle: String,
    val id: String,
    val emoji: String = ""
)

data class KeyboardInfoCompose(
    val id: String,
    val label: String,
    val packageName: String
)

@Composable
fun Step2SelectKeyboardScreen(
    onSelectKeyboard: (String) -> Unit,
    onNavigateToStep3: () -> Unit,
    onSkip: () -> Unit,
    enabledKeyboardsInfo: List<KeyboardInfoCompose> = emptyList()
) {
    var showKeyboardDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // TextToSpeech state
    var textToSpeech by remember { mutableStateOf<TextToSpeech?>(null) }

    // ✅ NEW: Audio muted state
    var isMuted by remember { mutableStateOf(false) }

    // Initialize TextToSpeech when screen is first opened
    LaunchedEffect(Unit) {
        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Play guidance audio automatically when screen opens (only if not muted)
                if (!isMuted) {
                    playGuidanceAudio(textToSpeech, context)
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
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Section with Logo and Title
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 100.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Logo
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        color = Color(0xFF1B4D3E),
                        shape = RoundedCornerShape(32.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "अ",
                    fontSize = 60.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // App Name
            Text(
                text = "Desh Hindi Keyboard",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.Black
            )
        }

        // Spacer to push content
        Spacer(modifier = Modifier.weight(0.5f))

        // Step 2 Heading with Audio Mute/Unmute Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Step 2",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            // ✅ CHANGED: Audio Mute/Unmute Button
            IconButton(
                onClick = {
                    isMuted = !isMuted

                    if (!isMuted) {
                        // When unmuted, play guidance audio
                        if (textToSpeech != null) {
                            playGuidanceAudio(textToSpeech, context)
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
        }

        // Select Keyboard Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { showKeyboardDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2D7A5E)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Select Keyboard",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.5f))
    }

    // Keyboard Selection Dialog
    if (showKeyboardDialog) {
        KeyboardSelectionDialog(
            onSelectKeyboard = { keyboardId, packageName ->
                showKeyboardDialog = false

                // Validate and navigate to Step3 only if com.uj.desh is selected
                if (packageName == "com.uj.desh") {
                    // Just call the callbacks, no audio here
                    onSelectKeyboard(keyboardId)
                    onNavigateToStep3()
                    // Success audio will play on Step 3
                } else {
                    // Show error message if wrong keyboard selected
                    Toast.makeText(
                        context,
                        "Please select Desh Hindi Keyboard (com.uj.desh)",
                        Toast.LENGTH_SHORT
                    ).show()

                    // ✅ Play error audio only if not muted
                    if (!isMuted) {
                        playErrorAudio(textToSpeech, context)
                    }
                }
            },
            onDismiss = { showKeyboardDialog = false },
            enabledKeyboardsInfo = enabledKeyboardsInfo
        )
    }
}

@Composable
fun KeyboardSelectionDialog(
    onSelectKeyboard: (String, String) -> Unit,
    onDismiss: () -> Unit,
    enabledKeyboardsInfo: List<KeyboardInfoCompose> = emptyList()
) {
    var selectedKeyboard by remember { mutableStateOf("") }
    var selectedPackageName by remember { mutableStateOf("") }

    // Convert KeyboardInfoCompose to KeyboardOption for display
    val keyboardOptions = enabledKeyboardsInfo.map { keyboardInfo ->
        KeyboardOption(
            name = keyboardInfo.label,
            subtitle = keyboardInfo.packageName,
            id = keyboardInfo.id,
            emoji = ""
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Dialog Title
                Text(
                    text = "Change Keyboard",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                // Scrollable List of Keyboards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (keyboardOptions.isEmpty()) {
                        Text(
                            text = "No keyboards available",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        keyboardOptions.forEach { keyboard ->
                            KeyboardOptionItem(
                                keyboard = keyboard,
                                isSelected = selectedKeyboard == keyboard.id,
                                onClick = {
                                    selectedKeyboard = keyboard.id
                                    selectedPackageName = keyboard.subtitle
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            color = Color(0xFF00BCD4)
                        )
                    }

                    Button(
                        onClick = {
                            if (selectedKeyboard.isNotEmpty()) {
                                onSelectKeyboard(selectedKeyboard, selectedPackageName)
                            }
                        },
                        enabled = selectedKeyboard.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2D7A5E),
                            disabledContainerColor = Color.Gray
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Select",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardOptionItem(
    keyboard: KeyboardOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .background(
                if (isSelected) Color(0xFFE8F5E9) else Color(0xFFFAFAFA)
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFE8F5E9) else Color(0xFFFAFAFA)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 4.dp else 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = keyboard.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    if (keyboard.emoji.isNotEmpty()) {
                        Text(
                            text = keyboard.emoji,
                            fontSize = 16.sp
                        )
                    }
                }

                if (keyboard.subtitle.isNotEmpty()) {
                    Text(
                        text = keyboard.subtitle,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            // Radio Button
            RadioButton(
                selected = isSelected,
                onClick = { onClick() },
                colors = RadioButtonDefaults.colors(
                    selectedColor = Color(0xFF00BCD4),
                    unselectedColor = Color.LightGray
                )
            )
        }
    }
}

// Text-to-Speech Helper Functions
private fun playGuidanceAudio(textToSpeech: TextToSpeech?, context: Context) {
    textToSpeech?.let {
        it.language = Locale("hi", "IN")
        it.setPitch(1.0f)
        it.setSpeechRate(0.9f)

        val text = "अब नीचे दिए 'Select Keyboard' बटन पर क्लिक करें। उसके बाद 'Desh Hindi Keyboard' को चुनें और 'Select' बटन पर क्लिक करें।"
        it.speak(text, TextToSpeech.QUEUE_FLUSH, null)
    }
}

private fun playErrorAudio(textToSpeech: TextToSpeech?, context: Context) {
    textToSpeech?.let {
        it.language = Locale("hi", "IN")
        it.setPitch(1.0f)
        it.setSpeechRate(0.9f)

        val text = "कृपया सही कीबोर्ड चुनें - Desh Hindi Keyboard। दोबारा कोशिश करें।"
        it.speak(text, TextToSpeech.QUEUE_FLUSH, null)
    }
}