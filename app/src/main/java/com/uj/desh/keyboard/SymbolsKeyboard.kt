package com.uj.desh.keyboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SymbolsKeyboard(
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onBack: () -> Unit,
    keyColor: Color,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: (String) -> Unit,
    showBorders: Boolean = true,
    fontViewModel: FontViewModel = remember { FontViewModel() }
) {
    val r1 = listOf("1","2","3","4","5","6","7","8","9","0")
    val r2 = listOf("-","/",":",";","(",")","\$","&","@","\"")
    val r3 = listOf(".","?","!",",","'","*","+","=","_","%")
    
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { 
            r1.forEach { k -> 
                GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) 
            } 
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { 
            r2.forEach { k -> 
                GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) 
            } 
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { 
            r3.forEach { k -> 
                GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) 
            } 
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback("ABC"); onBack() }, funcKeyColor, showBorders = showBorders) { 
                Text(fontViewModel.applyFont("ABC"), fontSize = 14.sp, color = textColor) 
            }
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(4.2f), { onSpace() }, keyColor, textColor, { onFeedback(" ") }, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1f), { onFeedback("CLOSE"); onBack() }, funcKeyColor, showBorders = showBorders) { 
                Icon(Icons.Default.Close, null, tint = textColor, modifier = Modifier.size(18.dp)) 
            }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true, showBorders = showBorders) { 
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) 
            }
        }
    }
}
