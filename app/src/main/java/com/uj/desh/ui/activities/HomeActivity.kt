package com.uj.desh.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.R
import com.uj.desh.keyboard.KeyboardSettings
import java.util.*

class HomeActivity : ComponentActivity() {
    private var textToSpeech: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // TextToSpeech initialize करो
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                Log.d("TTS", "TextToSpeech initialized successfully")
                // Audio play करो जब initialization complete हो
                playSuccessAudio(textToSpeech, this)
            } else {
                Log.e("TTS", "TextToSpeech initialization failed")
            }
        }

        setContent {
            HomeScreen(
                onThemesClick = {
                    startActivity(Intent(this, ThemeActivity::class.java))
                },
                onSettingsClick = {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                context = this
            )
        }
    }

    override fun onDestroy() {
        // TextToSpeech को cleanup करो
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}

// ─── Data ────────────────────────────────────────────────────────────────────

data class LayoutItem(
    val id: String,
    val label: String,
    val description: String,
    val previewType: PreviewType,
    val badge: String? = null,
    val isSelected: Boolean = false
)

enum class PreviewType {
    HINDI, ENGLISH, HANDWRITING, AKSHAR, VOICE
}

val layoutItems = listOf(
    LayoutItem(
        id = "hindi",
        label = "abc → हिंदी",
        description = "Type phonetically in English and get Hindi suggestions.",
        previewType = PreviewType.HINDI,
        badge = "Recommended",
        isSelected = true
    ),
    LayoutItem(
        id = "english",
        label = "English",
        description = "Classic English QWERTY keyboard for fast typing.",
        previewType = PreviewType.ENGLISH,
        isSelected = false
    ),
    LayoutItem(
        id = "handwriting",
        label = "Handwriting",
        description = "Write in Hindi using your finger and let us recognize it.",
        previewType = PreviewType.HANDWRITING,
        isSelected = false
    ),
    LayoutItem(
        id = "akshar",
        label = "अक्षर",
        description = "Traditional Hindi keyboard with all Hindi alphabets.",
        previewType = PreviewType.AKSHAR,
        isSelected = false
    ),
    LayoutItem(
        id = "voice",
        label = "Voice typing",
        description = "Speak in Hindi or English and convert to text.",
        previewType = PreviewType.VOICE,
        isSelected = false
    ),
)

// ─── Main Screen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onThemesClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    context: Context
) {
    val settings = remember { KeyboardSettings(context) }
    var selectedLayout by remember { mutableStateOf(settings.selectedLayout) }
    var selectedTab by remember { mutableStateOf(0) }       // 0=Layouts 1=Themes 2=Settings
    var testInputText by remember { mutableStateOf("") }

    val green = Color(0xFF2D7A5E)
    val lightGreen = Color(0xFFE8F5E9)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(green, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("G", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Global Keyboard",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF1B1B1B)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.HelpOutline, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.MoreVert, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            HomeBottomNav(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    if (tab == 1) onThemesClick()
                    if (tab == 2) onSettingsClick()
                },
                green = green
            )
        },
        containerColor = Color(0xFFFAFAFA)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Welcome Banner
            item {
                WelcomeBanner(lightGreen)
            }

            // Keyboard Layout Section Header
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Dashboard,
                            contentDescription = null,
                            tint = green,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Choose Your Keyboard Layout",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B1B1B)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Select the layout that suits your typing style",
                        fontSize = 13.sp,
                        color = Color(0xFF999999),
                        modifier = Modifier.padding(start = 34.dp)
                    )
                }
            }

            // Layout Cards
            items(layoutItems) { item ->
                val isSelected = selectedLayout.contains(item.label, ignoreCase = true) || selectedLayout == item.id
                LayoutCardHorizontal(
                    item = item.copy(isSelected = isSelected),
                    green = green,
                    onClick = {
                        selectedLayout = item.label
                        settings.selectedLayout = item.label
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Input Testing Section
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp,
                    color = Color.White
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = testInputText,
                            onValueChange = { testInputText = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Tap to see keyboard", color = Color(0xFFCCCCCC)) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = green,
                                unfocusedBorderColor = Color(0xFFEEEEEE),
                                focusedContainerColor = Color(0xFFF5F5F5),
                                unfocusedContainerColor = Color(0xFFF5F5F5)
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showInputMethodPicker()
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Switch Input Mode", color = green, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Bottom Spacing
            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun WelcomeBanner(lightGreen: Color) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(16.dp),
        color = lightGreen,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Hi, Welcome to Global Keyboard! 👋",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B1B1B),
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Type in Hindi, English, or use Voice typing with ease. Choose your preferred keyboard layout below.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555),
                    lineHeight = 18.sp
                )
            }
            // Keyboard Icon
            Text(
                "G",
                fontSize = 48.sp,
                color = Color(0xFF2D7A5E),
                modifier = Modifier.padding(start = 16.dp)
            )
        }
    }
}

@Composable
fun LayoutCardHorizontal(
    item: LayoutItem,
    green: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isSelected) green.copy(alpha = 0.05f) else Color.White
        ),
        border = BorderStroke(
            width = if (item.isSelected) 2.dp else 1.dp,
            color = if (item.isSelected) green else Color(0xFFEEEEEE)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Preview Section
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(Color(0xFF1A1A1A), RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (item.previewType) {
                    PreviewType.HINDI -> {
                        Text("नमस्ते", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    PreviewType.ENGLISH -> {
                        Text("Hello", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    PreviewType.HANDWRITING -> {
                        Text("ॐ", fontSize = 28.sp, color = Color(0xFF666666))
                    }
                    PreviewType.AKSHAR -> {
                        Text("अ आ", color = Color.White, fontSize = 12.sp)
                    }
                    PreviewType.VOICE -> {
                        Icon(Icons.Default.Mic, null, tint = Color(0xFF666666), modifier = Modifier.size(36.dp))
                    }
                }
            }

            // Content Section
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.label,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B1B1B)
                    )
                    if (item.badge != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.padding(0.dp)
                        ) {
                            Text(
                                item.badge!!,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.description,
                    fontSize = 12.sp,
                    color = Color(0xFF777777),
                    lineHeight = 16.sp
                )
            }

            // Selection Indicator
            if (item.isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = green,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Icon(
                    Icons.Default.RadioButtonUnchecked,
                    null,
                    tint = Color(0xFFCCCCCC),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun HomeBottomNav(selectedTab: Int, onTabSelected: (Int) -> Unit, green: Color) {
    NavigationBar(
        containerColor = Color.White
    ) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = { Icon(Icons.Default.Dashboard, null, modifier = Modifier.size(24.dp)) },
            label = { Text("Layouts", fontSize = 12.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = green,
                selectedTextColor = green,
                indicatorColor = green.copy(alpha = 0.1f),
                unselectedIconColor = Color(0xFFBBBBBB),
                unselectedTextColor = Color(0xFFBBBBBB)
            )
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Default.Palette, null, modifier = Modifier.size(24.dp)) },
            label = { Text("Themes", fontSize = 12.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = green,
                selectedTextColor = green,
                indicatorColor = green.copy(alpha = 0.1f),
                unselectedIconColor = Color(0xFFBBBBBB),
                unselectedTextColor = Color(0xFFBBBBBB)
            )
        )
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = { Icon(Icons.Default.Settings, null, modifier = Modifier.size(24.dp)) },
            label = { Text("Settings", fontSize = 12.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = green,
                selectedTextColor = green,
                indicatorColor = green.copy(alpha = 0.1f),
                unselectedIconColor = Color(0xFFBBBBBB),
                unselectedTextColor = Color(0xFFBBBBBB)
            )
        )
    }
}

private fun playSuccessAudio(textToSpeech: TextToSpeech?, context: Context) {
    textToSpeech?.let {
        try {
            it.language = Locale("hi", "IN")
            it.setPitch(1.0f)
            it.setSpeechRate(0.9f)

            val text = "Global कीबोर्ड का इस्तेमाल आप किसी भी ऐप में कर सकते हैं"
            // use 4-arg speak to avoid deprecated overload
            it.speak(text, TextToSpeech.QUEUE_FLUSH, null, "home_success_utterance")
            Log.d("TTS", "Audio playback started")
        } catch (e: Exception) {
            Log.e("TTS", "Error playing audio: ${e.message}")
        }
    }
}