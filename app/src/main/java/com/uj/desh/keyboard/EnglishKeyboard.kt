package com.uj.desh.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── IME Action helpers ────────────────────────────────────────────────────────

/**
 * Returns the icon that matches the current field's IME action.
 * Called once per recomposition, result is stable.
 */
fun imeActionIcon(imeAction: Int): ImageVector = when (imeAction) {
    EditorInfo.IME_ACTION_SEARCH -> Icons.Default.Search
    EditorInfo.IME_ACTION_SEND   -> Icons.AutoMirrored.Filled.Send
    EditorInfo.IME_ACTION_GO     -> Icons.Default.ArrowForward
    EditorInfo.IME_ACTION_DONE   -> Icons.AutoMirrored.Filled.KeyboardReturn
    EditorInfo.IME_ACTION_NEXT   -> Icons.Default.ArrowForward
    else                         -> Icons.AutoMirrored.Filled.KeyboardReturn
}

/**
 * Returns a label string for accessibility / feedback.
 */
fun imeActionLabel(imeAction: Int): String = when (imeAction) {
    EditorInfo.IME_ACTION_SEARCH -> "SEARCH"
    EditorInfo.IME_ACTION_SEND   -> "SEND"
    EditorInfo.IME_ACTION_GO     -> "GO"
    EditorInfo.IME_ACTION_DONE   -> "DONE"
    EditorInfo.IME_ACTION_NEXT   -> "NEXT"
    else                         -> "ENTER"
}

// ── EnglishKeyboard ───────────────────────────────────────────────────────────

@Composable
fun EnglishKeyboard(
    onKeyPress: (String) -> Unit,
    isShiftActive: Boolean,
    onShiftChange: (Boolean, Boolean) -> Unit,
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onSymbols: () -> Unit,
    onLanguageSwitch: () -> Unit,
    keyColor: Color,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: (String) -> Unit,
    onPos: ((String, LayoutCoordinates) -> Unit)? = null,
    isGlideActive: Boolean = false,
    onEmoji: () -> Unit = {},
    isCapsLock: Boolean = false,
    showBorders: Boolean = true,
    fontViewModel: FontViewModel = remember { FontViewModel() },
    glowColor: Color? = null,
    lottieAsset: String? = null,
    funcKeyTextColor: Color = textColor,
    currentLayout: String = "English",
    // NEW: pass the current IME action from DeshKeyboardService.
    // Defaults to IME_ACTION_UNSPECIFIED so existing call-sites compile unchanged.
    imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED
) {
    val r1 = listOf("q","w","e","r","t","y","u","i","o","p")
    val h1 = listOf("1","2","3","4","5","6","7","8","9","0")
    val r2 = listOf("a","s","d","f","g","h","j","k","l")
    val r3 = listOf("z","x","c","v","b","n","m")

    // Resolve enter key appearance from imeAction
    val enterIcon  = remember(imeAction) { imeActionIcon(imeAction) }
    val enterLabel = remember(imeAction) { imeActionLabel(imeAction) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // ── Row 1 ─────────────────────────────────────────────────────────────
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            r1.forEachIndexed { i, k ->
                val label = if (isShiftActive) k.uppercase() else k
                GboardKey(
                    text = fontViewModel.applyFont(label),
                    hint = h1[i],
                    modifier = Modifier.weight(1f),
                    onClick = { onKeyPress(label); if (isShiftActive && !isCapsLock) onShiftChange(false, false) },
                    bgColor = keyColor,
                    textColor = textColor,
                    onFeedback = { onFeedback(label) },
                    onPos = onPos,
                    isGlideActive = isGlideActive,
                    showBorders = showBorders,
                    glowColor = glowColor,
                    onLongClick = { onKeyPress(h1[i]); onFeedback(h1[i]) },
                    rawText = label
                )
            }
        }

        // ── Row 2 ─────────────────────────────────────────────────────────────
        Row(modifier = Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            r2.forEach { k ->
                val label = if (isShiftActive) k.uppercase() else k
                GboardKey(
                    text = fontViewModel.applyFont(label),
                    hint = "",
                    modifier = Modifier.weight(1f),
                    onClick = { onKeyPress(label); if (isShiftActive && !isCapsLock) onShiftChange(false, false) },
                    bgColor = keyColor,
                    textColor = textColor,
                    onFeedback = onFeedback,
                    onPos = onPos,
                    isGlideActive = isGlideActive,
                    showBorders = showBorders,
                    glowColor = glowColor,
                    rawText = label
                )
            }
        }

        // ── Row 3 ─────────────────────────────────────────────────────────────
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val shiftColor = if (isShiftActive || isCapsLock) GboardTeal else funcKeyColor
            GboardFuncKey(
                modifier = Modifier.weight(1.3f),
                onClick = { onFeedback("SHIFT"); onShiftChange(!isShiftActive, true) },
                bgColor = shiftColor,
                showBorders = showBorders
            ) {
                Icon(
                    imageVector = when {
                        isCapsLock   -> Icons.Default.KeyboardCapslock
                        isShiftActive -> Icons.Default.ArrowUpward
                        else          -> Icons.Default.ArrowUpward
                    },
                    contentDescription = "Shift",
                    tint = if (isShiftActive || isCapsLock) Color.White else funcKeyTextColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
            }
            r3.forEach { k ->
                val label = if (isShiftActive) k.uppercase() else k
                GboardKey(
                    text = fontViewModel.applyFont(label),
                    hint = "",
                    modifier = Modifier.weight(1f),
                    onClick = { onKeyPress(label); if (isShiftActive && !isCapsLock) onShiftChange(false, false) },
                    bgColor = keyColor,
                    textColor = textColor,
                    onFeedback = { onFeedback(label) },
                    onPos = onPos,
                    isGlideActive = isGlideActive,
                    showBorders = showBorders,
                    glowColor = glowColor,
                    rawText = label
                )
            }
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true, showBorders = showBorders) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = funcKeyTextColor, modifier = Modifier.size(20.dp))
            }
        }

        // ── Row 4 (bottom) ────────────────────────────────────────────────────
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor, showBorders = showBorders) {
                Text(fontViewModel.applyFont("?123"), fontSize = 14.sp, color = funcKeyTextColor)
            }
            GboardFuncKey(Modifier.weight(1f), onEmoji, funcKeyColor, showBorders = showBorders) {
                Icon(Icons.Default.EmojiEmotions, null, tint = funcKeyTextColor.copy(0.7f), modifier = Modifier.size(20.dp))
            }
            GboardKey(
                text = "\u0905",
                hint = "",
                modifier = Modifier.weight(1.2f),
                onClick = { onFeedback("LANG"); onLanguageSwitch() },
                bgColor = funcKeyColor,
                textColor = funcKeyTextColor,
                onFeedback = { onFeedback("LANG") },
                onPos = null,
                isGlideActive = isGlideActive,
                showBorders = showBorders,
                glowColor = glowColor,
                isFuncKey = true
            )
            GboardKey(
                text = "",
                hint = fontViewModel.applyFont(
                    if (currentLayout.contains("abc", true)) "abc → हिंदी"
                    else if (currentLayout.contains("English", true)) "English"
                    else "space"
                ),
                modifier = Modifier.weight(4f),
                onClick = { onSpace() },
                bgColor = keyColor,
                textColor = textColor,
                onFeedback = { onFeedback(" ") },
                onPos = null,
                isGlideActive = isGlideActive,
                showBorders = showBorders,
                glowColor = glowColor
            )
            GboardKey(
                text = fontViewModel.applyFont("."),
                hint = "",
                modifier = Modifier.weight(1f),
                onClick = { onKeyPress(".") },
                bgColor = funcKeyColor,
                textColor = funcKeyTextColor,
                onFeedback = { onFeedback(".") },
                onPos = null,
                isGlideActive = isGlideActive,
                showBorders = showBorders,
                glowColor = glowColor,
                isFuncKey = true
            )

            // ── ENTER KEY: icon + color driven by imeAction ───────────────────
            GboardFuncKey(
                modifier = Modifier.weight(1.6f),
                onClick = { onFeedback(enterLabel); onEnter() },
                bgColor = GboardTeal,
                showBorders = showBorders
            ) {
                Icon(enterIcon, contentDescription = enterLabel, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}