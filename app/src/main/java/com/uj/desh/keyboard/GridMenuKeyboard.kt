package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GridMenuKeyboard(
    onSectionSelect: (String) -> Unit,
    onLayoutSelect: (String) -> Unit,
    textColor: Color,
    currentLayout: String,
    heightScale: Float = 1.0f
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Feature Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().height(140.dp),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val features = listOf(
                "Emoji" to Icons.Default.EmojiEmotions,
                "GIF" to Icons.Default.Gif,
                "Stickers" to Icons.Default.AddReaction,
                "Clipboard" to Icons.AutoMirrored.Filled.Assignment,
                "Text Sticker" to Icons.Default.ChatBubbleOutline,
                "Translate" to Icons.Default.Translate,
                "Location" to Icons.Default.LocationOn,
                "Themes" to Icons.Default.Palette,
                "Number Pad" to Icons.Default.TableChart,
                "Shayari" to Icons.Default.AutoStories,
                "Jokes" to Icons.Default.SentimentVerySatisfied,
                "Settings" to Icons.Default.Settings
            )
            items(features.size) { index ->
                val (label, icon) = features[index]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(textColor.copy(alpha = 0.05f))
                        .clickable { onSectionSelect(label) }
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        icon,
                        null,
                        tint = when(label) {
                            "Shayari" -> Color(0xFFE91E63)
                            "Jokes" -> Color(0xFFFF9800)
                            "Location" -> Color(0xFF4CAF50)
                            "GIF" -> Color(0xFF2196F3)
                            else -> textColor.copy(0.7f)
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        label,
                        fontSize = 10.sp,
                        color = textColor.copy(0.8f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = textColor.copy(0.1f), modifier = Modifier.padding(horizontal = 4.dp))
        
        Text(
            "Change Keyboard Layout",
            color = textColor.copy(0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp)
        )

        // Layout Selection Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            val layouts = listOf(
                "abc \u2192 \u0939\u093F\u0902\u0926\u0940",
                "English",
                "\u0905\u0915\u094D\u0937\u0930",
                "Handwriting"
            )
            items(layouts.size) { index ->
                val layout = layouts[index]
                val isSelected = layout == currentLayout
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp) // Slightly shorter to fit everything
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) GboardTeal.copy(0.12f) else textColor.copy(0.04f))
                        .border(1.dp, if (isSelected) GboardTeal else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onLayoutSelect(layout) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (layout.contains("Handwriting")) "\u0905" else if(layout.contains("abc")) "a b c" else layout,
                            color = if (isSelected) GboardTeal else textColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isSelected) {
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            tint = GboardTeal,
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
