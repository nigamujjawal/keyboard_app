package com.uj.desh.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun TranslationKeyboard(
    inputText: String,
    resultText: String,
    sourceLang: String,
    targetLang: String,
    onSwap: () -> Unit,
    onClose: () -> Unit,
    onInsert: () -> Unit,
    textColor: Color,
    themeBgColor: Color,
    onKeyPress: (String) -> Unit,
    heightScale: Float = 1.0f,
    keyColor: Color = Color.White,
    funcKeyColor: Color = Color(0xFFDADCE0),
    showBorders: Boolean = true,
    onFeedback: (String) -> Unit = {},
    onNavigateFeature: (String) -> Unit = {},
    keyboardHeight: androidx.compose.ui.unit.Dp = (280 * heightScale).dp
) {
    var isLocalShiftActive by remember { mutableStateOf(false) }
    var isLocalSymbolsActive by remember { mutableStateOf(false) }

    val sourceLangName = if (sourceLang == TranslateLanguage.ENGLISH) "English" else "Hindi"
    val targetLangName = if (targetLang == TranslateLanguage.ENGLISH) "English" else "Hindi"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(keyboardHeight)
            .background(themeBgColor)
    ) {
        // 1. Language selector bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(textColor.copy(alpha = 0.03f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSwap() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sourceLangName,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                contentDescription = "Swap Languages",
                tint = textColor.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onSwap() }
            )
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSwap() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = targetLangName,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        HorizontalDivider(color = textColor.copy(alpha = 0.08f), thickness = 0.5.dp)

        // 2. Translation input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = textColor.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onClose() }
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = "Type here to translate...",
                        color = textColor.copy(0.4f),
                        fontSize = 14.sp
                    )
                } else {
                    Text(
                        text = inputText,
                        color = textColor,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            if (inputText.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = "Clear",
                    tint = textColor.copy(0.5f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onKeyPress("CLEAR") }
                )
            }
            
            if (resultText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GboardTeal)
                        .clickable { onInsert() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Insert", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HorizontalDivider(color = textColor.copy(alpha = 0.08f), thickness = 0.5.dp)

        val availableHeight = keyboardHeight - 83.dp
        val dynamicKeyHeight = remember(availableHeight) {
            ((availableHeight - 18.dp) / 4).coerceAtLeast(30.dp)
        }

        // 4. Standard Keyboard Keys
        Box(modifier = Modifier.weight(1f)) {
            CompositionLocalProvider(LocalKeyHeight provides dynamicKeyHeight) {
                if (isLocalSymbolsActive) {
                    SymbolsKeyboard(
                        onKeyPress = onKeyPress,
                        onDelete = { onKeyPress("\b") },
                        onSpace = { onKeyPress(" ") },
                        onBack = { isLocalSymbolsActive = false },
                        keyColor = keyColor,
                        textColor = textColor,
                        funcKeyColor = funcKeyColor,
                        onFeedback = onFeedback,
                        showBorders = showBorders
                    )
                } else {
                    EnglishKeyboard(
                        onKeyPress = onKeyPress,
                        isShiftActive = isLocalShiftActive,
                        onShiftChange = { active, _ -> isLocalShiftActive = active },
                        onDelete = { onKeyPress("\b") },
                        onSpace = { onKeyPress(" ") },
                        onEnter = onInsert,
                        onSymbols = { isLocalSymbolsActive = true },
                        onLanguageSwitch = {},
                        keyColor = keyColor,
                        textColor = textColor,
                        funcKeyColor = funcKeyColor,
                        onFeedback = onFeedback,
                        onEmoji = { onNavigateFeature("Emoji") },
                        showBorders = showBorders
                    )
                }
            }
        }
    }
}
