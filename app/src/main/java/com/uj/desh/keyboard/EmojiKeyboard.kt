package com.uj.desh.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmojiKeyboard(
    onEmojiPress: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: (String) -> Unit,
    onDelete: () -> Unit = {},
    fontViewModel: FontViewModel = remember { FontViewModel() },
    recentViewModel: RecentEmojiViewModel? = null,
    heightScale: Float = 1.0f
) {
    var selectedCategory by remember { mutableStateOf("Recent") }

    val categories = remember {
        val list = mutableListOf("Recent")
        list.addAll(EmojiData.categories.keys)
        list
    }

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp).padding(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) GboardTeal.copy(0.15f) else Color.Transparent)
                            .clickable { selectedCategory = category; onFeedback("CAT_$category") }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (category == "Recent") "🕒" else category,
                            color = if (isSelected) GboardTeal else textColor.copy(0.6f),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            IconButton(
                onClick = { onFeedback("CLOSE"); onBack() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    null,
                    tint = textColor.copy(0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            val emojis = remember(selectedCategory, recentViewModel?.recentEmojis?.size) {
                if (selectedCategory == "Recent") {
                    recentViewModel?.recentEmojis ?: emptyList()
                } else {
                    EmojiData.categories[selectedCategory] ?: emptyList()
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(emojis.size, key = { index -> "${selectedCategory}_$index" }) { index ->
                    val emoji = emojis[index]
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { 
                                onEmojiPress(emoji)
                                onFeedback(emoji)
                                recentViewModel?.addEmoji(emoji)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 24.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback("ABC"); onBack() }, funcKeyColor) {
                Text(fontViewModel.applyFont("ABC"), fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(5f)) // Spacer
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp))
            }
        }
    }
}
