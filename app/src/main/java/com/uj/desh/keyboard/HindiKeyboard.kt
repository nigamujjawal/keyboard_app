package com.uj.desh.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates

@Composable
fun HindiKeyboard(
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
    currentLayout: String = "abc \u2192 \u0939\u093F\u0902\u0926\u0940",
    imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED   // ← NEW: thread through to EnglishKeyboard
) {
    EnglishKeyboard(
        onKeyPress = onKeyPress,
        isShiftActive = isShiftActive,
        onShiftChange = onShiftChange,
        onDelete = onDelete,
        onSpace = onSpace,
        onEnter = onEnter,
        onSymbols = onSymbols,
        onLanguageSwitch = onLanguageSwitch,
        keyColor = keyColor,
        textColor = textColor,
        funcKeyColor = funcKeyColor,
        onFeedback = onFeedback,
        onPos = onPos,
        isGlideActive = isGlideActive,
        onEmoji = onEmoji,
        isCapsLock = isCapsLock,
        showBorders = showBorders,
        fontViewModel = fontViewModel,
        glowColor = glowColor,
        lottieAsset = lottieAsset,
        funcKeyTextColor = funcKeyTextColor,
        currentLayout = currentLayout,
        imeAction = imeAction   // ← NEW
    )
}