package com.uj.desh.keyboard

import android.view.inputmethod.EditorInfo

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance

@Composable
fun AksharKeyboard(
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onSymbols: () -> Unit,
    onLanguageSwitch: () -> Unit,
    keyColor: Color,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: (String) -> Unit,
    onEmoji: () -> Unit,
    showBorders: Boolean = true,
    fontViewModel: FontViewModel = remember { FontViewModel() },
    funcKeyTextColor: Color = textColor
,
    imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED) {
    val vowelToMatraMap = remember {
        mapOf(
            "अ" to "",
            "आ" to "\u093e",
            "इ" to "\u093f",
            "ई" to "\u0940",
            "उ" to "\u0941",
            "ऊ" to "\u0942",
            "ए" to "\u0947",
            "ऐ" to "\u0948",
            "ओ" to "\u094b",
            "औ" to "\u094c",
            "ं" to "\u0902",
            "ँ" to "\u0901",
            "ऋ" to "\u0943",
            "ः" to "\u0903",
            "्" to "\u094d"
        )
    }

    var activeConsonant by remember { mutableStateOf<String?>(null) }

    val row1 = listOf("अ", "आ", "इ", "ई", "उ", "ऊ", "ए", "ऐ", "ओ", "औ")
    val row2 = listOf("क", "ख", "ग", "घ", "च", "छ", "ज", "झ", "ं", "ँ")
    val row3 = listOf("ट", "ठ", "ड", "ढ", "ण", "त", "थ", "द", "ध", "न")
    val row4 = listOf("प", "फ", "ब", "भ", "म", "य", "र", "ल", "व", "श")
    val row5Letters = listOf("ष", "स", "ह", "ज्ञ", "क्ष", "श्र", "ऋ", "ः", "्")

    val isDarkTheme = textColor.luminance() > 0.5f
    val greenColor = if (isDarkTheme) Color(0xFF4DB6AC) else Color(0xFF00796B)

    @Composable
    fun LetterKey(
        char: String,
        modifier: Modifier = Modifier,
        hint: String = "",
        onLongClick: (() -> Unit)? = null
    ) {
        val isVowel = char in vowelToMatraMap
        val displayText = if (isVowel && activeConsonant != null) {
            val matra = vowelToMatraMap[char] ?: ""
            activeConsonant!! + matra
        } else {
            char
        }
        val keyTextColor = if (isVowel) greenColor else textColor

        GboardKey(
            text = fontViewModel.applyFont(displayText),
            hint = hint,
            modifier = modifier,
            onClick = {
                if (isVowel) {
                    if (activeConsonant != null) {
                        val matra = vowelToMatraMap[char] ?: ""
                        if (matra.isNotEmpty()) {
                            onKeyPress(matra)
                        }
                    } else {
                        onKeyPress(char)
                    }
                    activeConsonant = null
                } else {
                    onKeyPress(char)
                    activeConsonant = char
                }
            },
            bgColor = keyColor,
            textColor = keyTextColor,
            onFeedback = onFeedback,
            showBorders = showBorders,
            onLongClick = onLongClick
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Row 1
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row1.forEach { char ->
                LetterKey(char = char, modifier = Modifier.weight(1f))
            }
        }

        // Row 2
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row2.forEach { char ->
                val hint = when (char) {
                    "घ" -> "ङ"
                    "झ" -> "ञ"
                    else -> ""
                }
                val onLongClick: (() -> Unit)? = when (char) {
                    "घ" -> { { onKeyPress("ङ"); activeConsonant = "ङ" } }
                    "झ" -> { { onKeyPress("ञ"); activeConsonant = "ञ" } }
                    else -> null
                }
                LetterKey(
                    char = char,
                    modifier = Modifier.weight(1f),
                    hint = hint,
                    onLongClick = onLongClick
                )
            }
        }

        // Row 3
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row3.forEach { char ->
                LetterKey(char = char, modifier = Modifier.weight(1f))
            }
        }

        // Row 4
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row4.forEach { char ->
                LetterKey(char = char, modifier = Modifier.weight(1f))
            }
        }

        // Row 5
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row5Letters.forEach { char ->
                LetterKey(char = char, modifier = Modifier.weight(1f))
            }
            GboardFuncKey(
                modifier = Modifier.weight(1f),
                onClick = {
                    onFeedback("DEL")
                    onDelete()
                    activeConsonant = null
                },
                bgColor = funcKeyColor,
                autoRepeat = true,
                showBorders = showBorders,
                onFeedback = { onFeedback("DEL") }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = null,
                    tint = funcKeyTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Row 6 (Bottom Row)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Key 1: ?123
            GboardFuncKey(
                modifier = Modifier.weight(1.2f),
                onClick = {
                    onFeedback("?123")
                    onSymbols()
                    activeConsonant = null
                },
                bgColor = funcKeyColor,
                showBorders = showBorders,
                onFeedback = { onFeedback("?123") }
            ) {
                Text(
                    text = fontViewModel.applyFont("?123"),
                    fontSize = 14.sp,
                    color = funcKeyTextColor
                )
            }

            // Key 2: Language Switch Globe
            GboardFuncKey(
                modifier = Modifier.weight(1.0f),
                onClick = {
                    onFeedback("LANG")
                    onLanguageSwitch()
                    activeConsonant = null
                },
                bgColor = funcKeyColor,
                showBorders = showBorders,
                onFeedback = { onFeedback("LANG") }
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = funcKeyTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Key 3: AB CD (switch to phonetic/english)
            GboardKey(
                text = "AB\nCD",
                hint = "",
                modifier = Modifier.weight(1.2f),
                onClick = {
                    onFeedback("LANG")
                    onLanguageSwitch()
                    activeConsonant = null
                },
                bgColor = funcKeyColor,
                textColor = funcKeyTextColor,
                onFeedback = { onFeedback("LANG") },
                showBorders = showBorders,
                isFuncKey = true
            )

            // Key 4: Spacebar
            GboardKey(
                text = "",
                hint = fontViewModel.applyFont("Desh Keyboard"),
                modifier = Modifier.weight(3.8f),
                onClick = {
                    onSpace()
                    activeConsonant = null
                },
                bgColor = keyColor,
                textColor = textColor,
                onFeedback = { onFeedback(" ") },
                showBorders = showBorders
            )

            // Key 5: .
            GboardKey(
                text = ".",
                hint = "",
                modifier = Modifier.weight(1.0f),
                onClick = {
                    onKeyPress(".")
                    activeConsonant = null
                },
                bgColor = keyColor,
                textColor = textColor,
                onFeedback = { onFeedback(".") },
                showBorders = showBorders
            )

            // Key 6: Enter
            val enterIcon  = remember(imeAction) { imeActionIcon(imeAction) }
            val enterLabel = remember(imeAction) { imeActionLabel(imeAction) }

            GboardFuncKey(
                modifier = Modifier.weight(1.8f),
                onClick = {
                    onFeedback(enterLabel)
                    onEnter()
                    activeConsonant = null
                },
                bgColor = GboardTeal,
                showBorders = showBorders,
                onFeedback = { onFeedback(enterLabel) }
            ) {
                Icon(
                    imageVector = enterIcon,
                    contentDescription = enterLabel,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
