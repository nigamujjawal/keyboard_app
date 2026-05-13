package com.uj.desh.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
    val previewType: PreviewType,
    val isSelected: Boolean = false
)

enum class PreviewType {
    HINDI, ENGLISH, HANDWRITING, AKSHAR, VOICE
}

val layoutItems = listOf(
    LayoutItem("hindi",       "abc → हिंदी",   PreviewType.HINDI,       isSelected = true),
    LayoutItem("english",     "English",         PreviewType.ENGLISH,     isSelected = false),
    LayoutItem("handwriting", "Handwriting",     PreviewType.HANDWRITING, isSelected = false),
    LayoutItem("akshar",      "अक्षर",           PreviewType.AKSHAR,      isSelected = false),
    LayoutItem("voice",       "Voice typing",    PreviewType.VOICE,       isSelected = false),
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
    var selectedTab    by remember { mutableStateOf(0) }       // 0=Layouts 1=Themes 2=Settings
    var testInputText by remember { mutableStateOf("") }

    val green = Color(0xFF2D7A5E)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(green, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("अ", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Desh Hindi Keyboard",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF1B1B1B)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Default.HelpOutline, null, tint = Color.Gray) }
                    IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, null, tint = Color.Gray) }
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
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement   = Arrangement.spacedBy(12.dp)
            ) {
                // First 4 items
                items(layoutItems.take(4)) { item ->
                    val isSelected = selectedLayout.contains(item.label, ignoreCase = true) || selectedLayout == item.id
                    LayoutCard(
                        item = item.copy(isSelected = isSelected),
                        green = green,
                        onClick = {
                            selectedLayout = item.label
                            settings.selectedLayout = item.label
                        }
                    )
                }

                // Voice typing — spans full width
                item(span = { GridItemSpan(2) }) {
                    Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                        val isVoiceSelected = selectedLayout.contains("Voice", ignoreCase = true)
                        LayoutCard(
                            item = layoutItems.last().copy(isSelected = isVoiceSelected),
                            green = green,
                            onClick = {
                                selectedLayout = "Voice typing"
                                settings.selectedLayout = "Voice typing"
                            },
                            modifier = Modifier.width(180.dp)
                        )
                    }
                }
            }

            // ── Interactive Section (at the bottom of grid) ──
            Surface(
                modifier = Modifier.fillMaxWidth().background(Color.White),
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = testInputText,
                        onValueChange = { testInputText = it },
                        modifier = Modifier
                            .fillMaxWidth(),
                        placeholder = { Text("Tap to see keyboard", color = Color.Gray) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = green,
                            unfocusedBorderColor = Color.LightGray,
                            focusedContainerColor = Color(0xFFF5F5F5),
                            unfocusedContainerColor = Color(0xFFF5F5F5)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = {
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                            imm.showInputMethodPicker()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Switch Input Mode", color = green, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun LayoutCard(
    item: LayoutItem,
    green: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .border(
                width = if (item.isSelected) 2.dp else 1.dp,
                color  = if (item.isSelected) green else Color(0xFFEEEEEE),
                shape  = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(Color(0xFF1A1A1A))
            ) {
                // Real Previews
                when (item.previewType) {
                    PreviewType.HINDI -> HindiPreview()
                    PreviewType.ENGLISH -> EnglishPreview()
                    PreviewType.HANDWRITING -> HandwritingPreview()
                    PreviewType.AKSHAR -> AksharPreview()
                    PreviewType.VOICE -> VoicePreview()
                }

                if (item.isSelected) {
                    Box(modifier = Modifier.fillMaxSize().background(green.copy(alpha = 0.2f)))
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .background(green, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (item.isSelected) green else Color.White)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isSelected) Color.White else Color.Black
                )
            }
        }
    }
}

// ── Previews ──
@Composable fun HindiPreview() { Box(Modifier.fillMaxSize()) { Text("नमस्ते", color = Color.White, modifier = Modifier.align(Alignment.Center)) } }
@Composable fun EnglishPreview() { Box(Modifier.fillMaxSize()) { Text("Hello", color = Color.White, modifier = Modifier.align(Alignment.Center)) } }
@Composable fun HandwritingPreview() { Box(Modifier.fillMaxSize(), Alignment.Center) { Text("ॐ", fontSize = 32.sp, color = Color.Gray) } }
@Composable fun AksharPreview() { Box(Modifier.fillMaxSize(), Alignment.Center) { Text("अ आ इ", color = Color.White) } }
@Composable fun VoicePreview() { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Default.Mic, null, tint = Color.Gray, modifier = Modifier.size(48.dp)) } }

@Composable
fun HomeBottomNav(selectedTab: Int, onTabSelected: (Int) -> Unit, green: Color) {
    NavigationBar(containerColor = Color.White) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = { Icon(painterResource(id = R.drawable.ic_keyboard), null) },
            label = { Text("Layouts") },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = green, selectedTextColor = green, indicatorColor = green.copy(alpha = 0.1f))
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Default.Palette, null) },
            label = { Text("Themes") },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = green, selectedTextColor = green, indicatorColor = green.copy(alpha = 0.1f))
        )
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = { Icon(Icons.Default.Settings, null) },
            label = { Text("Settings") },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = green, selectedTextColor = green, indicatorColor = green.copy(alpha = 0.1f))
        )
    }
}

private fun playSuccessAudio(textToSpeech: TextToSpeech?, context: Context) {
    textToSpeech?.let {
        try {
            it.language = Locale("hi", "IN")
            it.setPitch(1.0f)
            it.setSpeechRate(0.9f)

            val text = "देश हिंदी कीबोर्ड का इस्तेमाल आप किसी भी ऐप में कर सकते हैं"
            it.speak(text, TextToSpeech.QUEUE_FLUSH, null)
            Log.d("TTS", "Audio playback started")
        } catch (e: Exception) {
            Log.e("TTS", "Error playing audio: ${e.message}")
        }
    }
}