package com.uj.desh.ui.screens

import android.content.Intent
import android.provider.Settings
import android.provider.Settings.Secure
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val OnboardingBackgroundBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color(0xFF2DBA67),
        0.22f to Color(0xFF2DBA67),
        0.48f to Color(0xFF8FDEB0),
        0.78f to Color(0xFFDDF4E6),
        1.00f to Color(0xFFFFFFFF)
    )
)

// Helper to manage TextToSpeech for onboarding
private var onboardingTTS: TextToSpeech? = null

fun initializeOnboardingTTS(context: android.content.Context) {
    if (onboardingTTS == null) {
        onboardingTTS = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                onboardingTTS?.let {
                    it.language = java.util.Locale("hi", "IN")
                    it.setPitch(1.0f)
                    it.setSpeechRate(0.9f)
                }
            }
        }
    }
}

fun disposeOnboardingTTS() {
    try {
        onboardingTTS?.stop()
        onboardingTTS?.shutdown()
    } catch (e: Exception) {
        Log.e("OnboardingTTS", "Error disposing TTS: ${e.message}")
    } finally {
        onboardingTTS = null
    }
}

fun playOnboardingAudio(text: String) {
    try {
        // use 4-arg overload to avoid deprecated 3-arg call
        onboardingTTS?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "onboard_utterance")
    } catch (e: Exception) {
        Log.e("OnboardingTTS", "Error playing audio: ${e.message}")
    }
}


// ============ SPLASH SCREEN ============
@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2000) // Show splash for 2 seconds
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OnboardingBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Keyboard Icon
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⌨",
                    fontSize = 60.sp,
                    color = Color(0xFF4CAF50)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Global Keyboard",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

// ============ STEP 1 SCREEN ============
@Composable
fun Step1Screen(
    onSetupClick: () -> Unit
) {
    val context = LocalContext.current

    // Initialize TTS and play audio on screen entry
    LaunchedEffect(Unit) {
        initializeOnboardingTTS(context)
        delay(500)
        playOnboardingAudio("पहले कीबोर्ड सेटअप करें")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnboardingBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top
    ) {
        // Step 1 Heading
        Text(
            text = "Step 1",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Title
        Text(
            text = "Enable your keyboard",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Description
        Text(
            text = "Turn on our keyboard to start creating faster, smarter, and personalized messages instantly.",
            fontSize = 16.sp,
            color = Color.Black,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Setup Button
        Button(
            onClick = {
                playOnboardingAudio("ग्लोबल कीबोर्ड चुनें")
                onSetupClick()
            },
            modifier = Modifier
                .wrapContentWidth()
                .height(44.dp)
                .padding(end = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Setup Keyboard",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF4CAF50)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Phone Screen Image Mockup
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp)
                .background(
                    color = Color(0xFF1A1A1A),
                    shape = RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 12.dp)
            ) {
                // Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "17:03",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "●",
                            fontSize = 8.sp,
                            color = Color.White
                        )
                        Text(
                            text = "●",
                            fontSize = 8.sp,
                            color = Color(0xFFFF4444)
                        )
                    }
                }

                Divider(
                    color = Color(0xFF333333),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                // Keyboard Settings Content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    // Back Button and Title
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "< ",
                            fontSize = 18.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Keyboard",
                            fontSize = 18.sp,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Default Keyboard Section
                    KeyboardListItem(
                        title = "Default keyboard",
                        subtitle = "Samsung Keyboard",
                        isEnabled = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "All",
                        fontSize = 12.sp,
                        color = Color(0xFF888888),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    KeyboardListItem(
                        title = "Samsung Keyboard",
                        subtitle = "English (India)",
                        isEnabled = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    KeyboardListItem(
                        title = "Google Voice Typing",
                        subtitle = "Automatic",
                        isEnabled = false
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    KeyboardListItem(
                        title = "Global Keyboard",
                        subtitle = "हिंदी",
                        isEnabled = false
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    KeyboardListItem(
                        title = "Gboard",
                        subtitle = "English (India)",
                        isEnabled = false
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    KeyboardListItem(
                        title = "Snapchat keyboard",
                        subtitle = "English (India)",
                        isEnabled = false
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardListItem(
    title: String,
    subtitle: String,
    isEnabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFF2A2A2A),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF888888)
            )
        }

        // Toggle Switch
        Box(
            modifier = Modifier
                .size(40.dp, 24.dp)
                .background(
                    color = if (isEnabled) Color(0xFF4CAF50) else Color(0xFF555555),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = if (isEnabled) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(2.dp)
            )
        }
    }
}

// ============ STEP 2 SCREEN - CHOOSE INPUT METHOD ============
@Composable
fun Step2Screen(
    onKeyboardSelected: () -> Unit
) {
    val context = LocalContext.current

    // Play audio on Step 2 entry
    LaunchedEffect(Unit) {
        delay(800)
        playOnboardingAudio("अब अपने कीबोर्ड को enable करें")
        delay(2500)
        // Open change keyboard dialog after audio
        val inputMethodManager = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        inputMethodManager.showInputMethodPicker()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnboardingBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top
    ) {
        // Step 2 Heading
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Step 2",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Title
        Text(
            text = "Enable your keyboard",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Description
        Text(
            text = "Turn on our keyboard to start creating faster, smarter, and personalized messages instantly.",
            fontSize = 16.sp,
            color = Color.Black,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Clickable Button to open keyboard dialog
        Button(
            onClick = {
                playOnboardingAudio("ग्लोबल कीबोर्ड चुनें")
                // Open Android Change Keyboard dialog
                val inputMethodManager = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                inputMethodManager.showInputMethodPicker()
            },
            modifier = Modifier
                .wrapContentWidth()
                .height(44.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Enable your keyboard",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF4CAF50)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Phone Screen Mockup showing the dialog
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .background(
                    color = Color(0xFF1A1A1A),
                    shape = RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 12.dp)
            ) {
                // Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "17:03",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "●",
                            fontSize = 8.sp,
                            color = Color.White
                        )
                        Text(
                            text = "●",
                            fontSize = 8.sp,
                            color = Color(0xFFFF4444)
                        )
                    }
                }

                Divider(
                    color = Color(0xFF333333),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                // Change Keyboard Dialog Preview
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = Color.White,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "Change Keyboard",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        // Global Keyboard Option
                        SelectableKeyboardOptionLight(
                            label = "हिंदी",
                            title = "Global Keyboard",
                            isSelected = false
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Gboard Option (Selected)
                        SelectableKeyboardOptionLight(
                            label = "English (UK)",
                            title = "Gboard",
                            isSelected = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Global Option
                        SelectableKeyboardOptionLight(
                            label = "English (United States)",
                            title = "Global Keyboard",
                            isSelected = false
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Cancel Button
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            color = Color(0xFF00BCD4),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableKeyboardOptionLight(
    label: String,
    title: String,
    isSelected: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Radio Button
        Box(
            modifier = Modifier
                .size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = Color(0xFF00BCD4),
                                shape = RoundedCornerShape(5.dp)
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(
                                color = Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                    )
                }
            }
        }

        // Text
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black
            )
            Text(
                text = label,
                fontSize = 14.sp,
                color = Color(0xFF999999)
            )
        }
    }
}

// ============ COMPLETION SCREEN ============
@Composable
fun CompletionScreen(onNavigateHome: () -> Unit) {

    LaunchedEffect(Unit) {
        delay(500)
        playOnboardingAudio("ग्लोबल कीबोर्ड में आपका स्वागत है")
        delay(3500) // Wait for audio + completion message
        onNavigateHome()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnboardingBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        // Phone Screen with Keyboard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .background(
                    color = Color(0xFF1A1A1A),
                    shape = RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "17:03",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "●",
                            fontSize = 8.sp,
                            color = Color.White
                        )
                        Text(
                            text = "●",
                            fontSize = 8.sp,
                            color = Color(0xFFFF4444)
                        )
                    }
                }

                // Keyboard Display
                KeyboardDisplay()
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Completion Message
        Text(
            text = "You are all done",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Your Global Keyboard is fully set up and ready to use. Start typing faster and smarter in Hindi.",
            fontSize = 16.sp,
            color = Color.Black,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Loading indicator
        CircularProgressIndicator(
            color = Color.Black,
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Redirecting to home...",
            fontSize = 14.sp,
            color = Color.Black
        )
    }
}

@Composable
private fun KeyboardDisplay() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFF2C2C2C),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .padding(8.dp)
    ) {
        // Top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = Color(0xFF444444),
                        shape = RoundedCornerShape(6.dp)
                    )
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = Color(0xFF444444),
                        shape = RoundedCornerShape(6.dp)
                    )
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = Color(0xFF444444),
                        shape = RoundedCornerShape(6.dp)
                    )
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = Color(0xFF444444),
                        shape = RoundedCornerShape(6.dp)
                    )
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Keyboard rows - simplified
        repeat(3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(10) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                color = Color(0xFF444444),
                                shape = RoundedCornerShape(4.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ('A' + (it % 26)).toString(),
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Bottom row with special keys
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = Color(0xFF5A6A7A),
                        shape = RoundedCornerShape(4.dp)
                    )
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = Color(0xFF444444),
                        shape = RoundedCornerShape(4.dp)
                    )
            )
            Text(
                text = "English",
                fontSize = 10.sp,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = Color(0xFF5A6A7A),
                        shape = RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}

// ============ MAIN ONBOARDING WITH COMPLETE NAVIGATION ============
@Composable
fun OnboardingMainScreen(
    onOnboardingComplete: () -> Unit
) {
    var currentScreen by remember { mutableStateOf("splash") }
    val context = LocalContext.current

    // Monitor for keyboard changes and auto-transition
    LaunchedEffect(currentScreen) {
        when (currentScreen) {
            "step1" -> {
                // Check every 500ms if Desh keyboard is ENABLED (added to system) on Step 1
                while (true) {
                    delay(500)
                    val inputMethodManager = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    val enabledMethods = inputMethodManager.enabledInputMethodList
                    val isDeshEnabled = enabledMethods.any {
                        it.packageName.contains("desh", ignoreCase = true)
                    }

                    if (isDeshEnabled) {
                        currentScreen = "step2"
                        break
                    }
                }
            }
            "step2" -> {
                // Check every 500ms if Desh is set as CURRENT/DEFAULT keyboard on Step 2
                // Only transition if user has SELECTED Desh, not just enabled it
                while (true) {
                    delay(500)
                    try {
                        val currentInputMethod = Secure.getString(context.contentResolver, Secure.DEFAULT_INPUT_METHOD) ?: ""
                        val isDeshCurrentKeyboard = currentInputMethod.contains("desh", ignoreCase = true)

                        if (isDeshCurrentKeyboard) {
                            currentScreen = "completion"
                            break
                        }
                    } catch (@Suppress("UNUSED") e: Exception) {
                        // Silently continue checking
                    }
                }
            }
            else -> {}
        }
    }

    when (currentScreen) {
        "splash" -> {
            SplashScreen(
                onSplashFinished = {
                    currentScreen = "step1"
                }
            )
        }
        "step1" -> {
            Step1Screen(
                onSetupClick = {
                    // Open Android Keyboard Settings
                    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
                    context.startActivity(intent)
                    // Transition will happen automatically in the keyboard status check
                }
            )
        }
        "step2" -> {
            Step2Screen(
                onKeyboardSelected = {
                    currentScreen = "completion"
                }
            )
        }
        "completion" -> {
            CompletionScreen(
                onNavigateHome = {
                    onOnboardingComplete()
                }
            )
        }
    }
}

// ============ DATA CLASS ============
data class KeyboardInfoCompose(
    val id: String,
    val label: String,
    val packageName: String
)