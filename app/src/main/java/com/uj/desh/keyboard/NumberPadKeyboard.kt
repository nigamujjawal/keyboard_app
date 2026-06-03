package com.uj.desh.keyboard

import androidx.compose.runtime.remember

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NumberPadKeyboard(
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit,
    onABC: () -> Unit,
    textColor: Color,
    keyColor: Color,
    funcKeyColor: Color,
    onFeedback: () -> Unit,
    showBorders: Boolean = true,
    heightScale: Float = 1.0f
,
    imeAction: Int = android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED) {
    Column(
        modifier = Modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "_")
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { k ->
                            GboardKey(
                                text = k, 
                                hint = "", 
                                modifier = Modifier.weight(1f), 
                                onClick = { onKeyPress(k) }, 
                                bgColor = keyColor, 
                                textColor = textColor, 
                                onFeedback = { _ -> onFeedback() }, 
                                showBorders = showBorders
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GboardFuncKey(Modifier.fillMaxWidth().height((44 * heightScale).dp), onABC, funcKeyColor, showBorders = showBorders, onFeedback = onFeedback) {
                    Text("ABC", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
                }
                GboardKey(
                    text = ",", 
                    hint = "", 
                    modifier = Modifier.fillMaxWidth().height((44 * heightScale).dp), 
                    onClick = { onKeyPress(",") }, 
                    bgColor = keyColor, 
                    textColor = textColor, 
                    onFeedback = { _ -> onFeedback() }, 
                    showBorders = showBorders, 
                    isFuncKey = true
                )
                GboardFuncKey(Modifier.fillMaxWidth().height((44 * heightScale).dp), onDelete, funcKeyColor, true, showBorders = showBorders, onFeedback = onFeedback) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor)
                }
                val enterIcon  = remember(imeAction) { imeActionIcon(imeAction) }
                GboardFuncKey(Modifier.fillMaxWidth().height((44 * heightScale).dp), onEnter, GboardTeal, showBorders = showBorders, onFeedback = onFeedback) {
                    Icon(enterIcon, null, tint = Color.White)
                }
            }
        }
    }
}
