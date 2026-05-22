package com.uj.desh.keyboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
) {
    val rows = listOf(
        listOf("\u0905","\u0906","\u0907","\u0908","\u0909","\u090A","\u090F","\u0910","\u0913","\u0914"),
        listOf("\u0915","\u0916","\u0917","\u0918","\u091A","\u091B","\u091C","\u091D","\u091F","\u0920"),
        listOf("\u0921","\u0922","\u0924","\u0925","\u0926","\u0927","\u0928","\u092A","\u092B","\u092C"),
        listOf("\u092D","\u092E","\u092F","\u0930","\u0932","\u0935","\u0936","\u0937","\u0938","\u0939")
    )
    
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row -> 
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { 
                row.forEach { k -> 
                    GboardKey(
                        text = fontViewModel.applyFont(k), 
                        hint = "", 
                        modifier = Modifier.weight(1f), 
                        onClick = { onKeyPress(k) }, 
                        bgColor = keyColor, 
                        textColor = textColor, 
                        onFeedback = { onFeedback(k) }, 
                        showBorders = showBorders
                    ) 
                } 
            } 
        }
        
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.1f), onSymbols, funcKeyColor, showBorders = showBorders) { 
                Text(fontViewModel.applyFont("?123"), fontSize = 14.sp, color = funcKeyTextColor) 
            }
            GboardFuncKey(Modifier.weight(0.9f), onEmoji, funcKeyColor, showBorders = showBorders) { 
                Icon(Icons.Default.EmojiEmotions, null, tint = funcKeyTextColor.copy(0.7f), modifier = Modifier.size(18.dp)) 
            }
            GboardKey(
                text = "\u0905", 
                hint = "", 
                modifier = Modifier.weight(1.1f), 
                onClick = { onFeedback("LANG"); onLanguageSwitch() }, 
                bgColor = funcKeyColor, 
                textColor = funcKeyTextColor, 
                onFeedback = { onFeedback("LANG") }, 
                onPos = null, 
                isGlideActive = false, 
                showBorders = showBorders, 
                isFuncKey = true
            )
            GboardKey(
                text = "", 
                hint = fontViewModel.applyFont("space"), 
                modifier = Modifier.weight(3.5f), 
                onClick = { onSpace() }, 
                bgColor = keyColor, 
                textColor = textColor, 
                onFeedback = { onFeedback(" ") }, 
                showBorders = showBorders
            )
            GboardFuncKey(Modifier.weight(1.2f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true, showBorders = showBorders) { 
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = funcKeyTextColor, modifier = Modifier.size(18.dp)) 
            }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback("ENTER"); onEnter() }, GboardTeal, showBorders = showBorders) { 
                Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White, modifier = Modifier.size(20.dp)) 
            }
        }
    }
}
