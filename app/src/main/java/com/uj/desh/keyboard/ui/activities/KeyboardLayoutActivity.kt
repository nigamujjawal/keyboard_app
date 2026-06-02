package com.uj.desh.ui.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class KeyboardLayoutActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KeyboardLayoutActivityScreen(
                onBackClick = { finish() }
            )
        }
    }
}

@Composable
private fun KeyboardLayoutActivityScreen(
    onBackClick: () -> Unit
) {
    var selectedLayout by remember { mutableStateOf("English") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Top App Bar
        @OptIn(ExperimentalMaterial3Api::class)
        TopAppBar(
            title = { Text("Keyboard Layouts", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Main Layouts Section
            item {
                Text(
                    text = "Layout Modes",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(mainLayouts) { layout ->
                LayoutCard(
                    layout = layout,
                    isSelected = selectedLayout == layout.name,
                    onClick = { selectedLayout = layout.name }
                )
            }

            // Additional Layouts Section
            item {
                Text(
                    text = "Additional Layouts",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            items(additionalLayouts) { layout ->
                LayoutCard(
                    layout = layout,
                    isSelected = selectedLayout == layout.name,
                    onClick = { selectedLayout = layout.name }
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun LayoutCard(
    layout: KeyboardLayout,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color(0xFF2D7A5E) else Color(0xFFDDDDDD),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF0F9F6) else Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 4.dp else 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = layout.icon,
                        fontSize = 20.sp
                    )
                    Column {
                        Text(
                            text = layout.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (layout.subtitle.isNotEmpty()) {
                            Text(
                                text = layout.subtitle,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                if (layout.preview.isNotEmpty()) {
                    Text(
                        text = layout.preview,
                        fontSize = 11.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            color = Color(0xFF2D7A5E),
                            shape = RoundedCornerShape(50.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

data class KeyboardLayout(
    val name: String,
    val subtitle: String = "",
    val icon: String = "",
    val preview: String = ""
)

val mainLayouts = listOf(
    KeyboardLayout(
        name = "English",
        subtitle = "QWERTY Layout",
        icon = "🔤",
        preview = "Q W E R T Y U I O P"
    ),
    KeyboardLayout(
        name = "Hindi",
        subtitle = "Devanagari Script",
        icon = "अ",
        preview = "अ आ इ ई उ ऊ ए ऐ ओ"
    ),
    KeyboardLayout(
        name = "Handwriting",
        subtitle = "Write with finger",
        icon = "✍️",
        preview = "Write here using your finger"
    ),
    KeyboardLayout(
        name = "Voice Typing",
        subtitle = "Speak and convert",
        icon = "🎤",
        preview = "English हिंदी Hinglish"
    )
)

val additionalLayouts = listOf(
    KeyboardLayout(
        name = "Numpad",
        subtitle = "Numbers & Symbols",
        icon = "1️⃣",
        preview = "1 2 3 4 5 6 7 8 9 0 + - * /"
    ),
    KeyboardLayout(
        name = "Symbol Pad",
        subtitle = "Special characters",
        icon = "!️",
        preview = "! @ # $ % ^ & * ( ) - = [ ] { }"
    ),
    KeyboardLayout(
        name = "Emoji Pad",
        subtitle = "Emojis & stickers",
        icon = "😊",
        preview = "😀 😃 😄 😁 😆 😅 🤣 😂"
    ),
    KeyboardLayout(
        name = "Function Pad",
        subtitle = "Special functions",
        icon = "⌘",
        preview = "SHIFT CTRL ALT HOME END DEL"
    ),
    KeyboardLayout(
        name = "T9 Input",
        subtitle = "Multi-tap typing",
        icon = "📱",
        preview = "2=ABC 3=DEF 4=GHI 5=JKL"
    ),
    KeyboardLayout(
        name = "Transliteration",
        subtitle = "Type2 Hindi phonetically",
        icon = "🔤",
        preview = "abc → हिंदी"
    )
)