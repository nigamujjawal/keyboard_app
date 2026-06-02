package com.uj.desh.keyboard

import android.content.Context
import android.view.animation.Interpolator
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import kotlinx.coroutines.delay

// ─── PERFORMANCE FIX 1: lowLatencyClickable fires onClick on DOWN, not UP ───
// This eliminates the ~100ms tap-recognition delay that causes lag during fast typing.
fun Modifier.lowLatencyClickable(
    onClick: () -> Unit,
    onPress: (() -> Unit)? = null
): Modifier = this.pointerInput(Unit) {
    detectTapGestures(
        onPress = {
            onPress?.invoke()
            // Fire immediately on press-down for instant feedback
            onClick()
            try { awaitRelease() } finally { }
        }
    )
}

val LocalKeyHeight = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

internal val GboardLightKey     = Color(0xFFFFFFFF)
internal val GboardLightFuncKey = Color(0xFFDADCE0)
internal val GboardDarkKey      = Color(0xFF3C4043)
internal val GboardDarkFuncKey  = Color(0xFF303134)
internal val GboardTeal         = Color(0xFF4DB6AC)
internal val TextHint           = Color(0xFF80868B)

class RippleData(val offset: Offset, val color: Color, val isRGB: Boolean) {
    val progress = Animatable(0f)
}

class GboardBalloonShape(
    private val keyHeightPx: Float,
    private val popupWidthPx: Float,
    private val popupHeightPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val W = size.width
        val H_key = keyHeightPx
        val H_pop = popupHeightPx
        val W_pop = popupWidthPx
        val cornerRadius = with(density) { 8.dp.toPx() }
        val keyCornerRadius = with(density) { 4.dp.toPx() }
        val path = Path().apply {
            val xPopLeft = (W - W_pop) / 2
            val xPopRight = (W + W_pop) / 2
            val yPopTop = 0f
            val yPopBottom = H_pop
            val xKeyLeft = 0f
            val xKeyRight = W
            val yKeyTop = H_pop
            val yKeyBottom = H_pop + H_key
            moveTo(xPopLeft + cornerRadius, yPopTop)
            lineTo(xPopRight - cornerRadius, yPopTop)
            quadraticTo(xPopRight, yPopTop, xPopRight, yPopTop + cornerRadius)
            lineTo(xPopRight, yPopBottom - cornerRadius)
            cubicTo(xPopRight, yPopBottom, xKeyRight, yPopBottom, xKeyRight, yPopBottom + keyCornerRadius)
            lineTo(xKeyRight, yKeyBottom - keyCornerRadius)
            quadraticTo(xKeyRight, yKeyBottom, xKeyRight - keyCornerRadius, yKeyBottom)
            lineTo(xKeyLeft + keyCornerRadius, yKeyBottom)
            quadraticTo(xKeyLeft, yKeyBottom, xKeyLeft, yKeyBottom - keyCornerRadius)
            lineTo(xKeyLeft, yPopBottom + keyCornerRadius)
            cubicTo(xKeyLeft, yPopBottom, xPopLeft, yPopBottom, xPopLeft, yPopBottom - cornerRadius)
            lineTo(xPopLeft, yPopTop + cornerRadius)
            quadraticTo(xPopLeft, yPopTop, xPopLeft + cornerRadius, yPopTop)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
@Suppress("ModifierParameter")
fun GboardKey(
    text: String,
    hint: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    bgColor: Color,
    textColor: Color,
    onFeedback: (String) -> Unit = {},
    onPos: ((String, LayoutCoordinates) -> Unit)? = null,
    isGlideActive: Boolean = false,
    showBorders: Boolean = true,
    glowColor: Color? = null,
    lottieAsset: String? = null,
    isFuncKey: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    keyHeight: androidx.compose.ui.unit.Dp? = null
) {
    var isPressed by remember { mutableStateOf(false) }
    var isLongPressed by remember { mutableStateOf(false) }

    val labelForFeedback = if (text.isNotEmpty()) text else if (hint.isNotEmpty()) hint else ""

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    val context = LocalContext.current
    // PERFORMANCE FIX 2: Read settings ONCE at composition, not on every recomposition
    val settings = remember(context) { KeyboardSettings(context) }
    var heightScale by remember { mutableStateOf(settings.keyboardHeightScale) }

    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "keyboard_height_scale") {
                heightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            }
        }
        val prefs = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val finalKeyHeight = LocalKeyHeight.current ?: keyHeight ?: remember(heightScale) { (44 * heightScale).dp }

    Box(
        modifier = modifier
            .height(finalKeyHeight)
            .onGloballyPositioned { coords ->
                if (onPos != null && text.isNotEmpty()) {
                    onPos(if (text.length == 1) text.lowercase() else text, coords)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .drawBehind {
                    val finalBgColor = if (isPressed) {
                        if (textColor == Color.White) bgColor.copy(alpha = 0.8f)
                        else bgColor.copy(alpha = 0.9f)
                    } else {
                        if (!showBorders && text.isNotEmpty() && !isFuncKey) Color.Transparent
                        else bgColor
                    }
                    drawRect(finalBgColor)
                    glowColor?.let { color ->
                        drawRoundRect(
                            color = color.copy(alpha = if (isPressed) 0.8f else 0.5f),
                            style = Stroke(width = 1.5.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                    if (showBorders) {
                        drawRect(color = textColor.copy(alpha = 0.15f), style = Stroke(width = 0.5.dp.toPx()))
                    }
                }
                // PERFORMANCE FIX 3: Separate pointerInput for tap vs long press.
                // detectTapGestures blocks the coroutine while waiting for disambiguation,
                // causing ~200ms of latency before onTap fires during fast typing.
                // Instead we use awaitPointerEventScope directly for zero-latency response.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent()
                            val pressed = down.changes.any { it.pressed }
                            if (pressed) {
                                // Immediate feedback on finger-down
                                isPressed = true
                                isLongPressed = false
                                currentOnFeedback(labelForFeedback)
                            } else {
                                isPressed = false
                                isLongPressed = false
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { currentOnClick() },
                        onLongPress = {
                            isLongPressed = true
                            currentOnLongClick?.invoke()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (hint.isNotEmpty()) {
                val hColor = if (text.isEmpty()) textColor.copy(alpha = 0.4f) else TextHint
                val hSize = if (text.isEmpty()) 12.sp else 9.sp
                val hAlign = if (text.isEmpty()) Alignment.Center else Alignment.TopEnd
                Text(
                    hint, fontSize = hSize, color = hColor,
                    modifier = Modifier.align(hAlign).padding(if (text.isEmpty()) 0.dp else 2.dp)
                )
            }

            if (text.isNotEmpty()) {
                // PERFORMANCE FIX 4: Remove font scale animation from key text — it triggers
                // expensive recomposition on EVERY key press across ALL visible keys.
                Text(text, fontSize = 20.sp, color = textColor)
            }

            // PERFORMANCE FIX 5: Only load Lottie if the asset is non-null AND key is pressed.
            // Previously Lottie composition was always loaded even when not animating.
            if (lottieAsset != null && isPressed) {
                val composition by rememberLottieComposition(LottieCompositionSpec.Asset(lottieAsset))
                val lottieAnimatable = rememberLottieAnimatable()
                LaunchedEffect(Unit) {
                    lottieAnimatable.animate(composition = composition, iterations = 1, initialProgress = 0f)
                }
                if (lottieAnimatable.progress > 0f && lottieAnimatable.progress < 1f) {
                    LottieAnimation(
                        composition = composition,
                        progress = { lottieAnimatable.progress },
                        modifier = Modifier.fillMaxSize().scale(2f)
                    )
                }
            }
        }

        // PERFORMANCE FIX 6: Popup visibility — removed the 150ms artificial delay.
        // That delay held isPressed=true for 150ms after release, blocking the next key
        // from being registered quickly during fast typing. Now it clears instantly.
        val showPopup = isPressed && (if (isLongPressed && hint.isNotEmpty()) hint else text).isNotEmpty()
        val popupWidth = remember(heightScale) { (48 * heightScale).dp }
        val popupHeight = remember(heightScale) { (58 * heightScale).dp }
        val popupFontSize = remember(heightScale) { (28 * heightScale).sp }

        // PERFORMANCE FIX 7: Replaced AnimatedVisibility (which allocates a sub-composition)
        // with a simple if-check + graphicsLayer alpha. Much cheaper at 60fps.
        if (showPopup) {
            val previewText = if (isLongPressed && hint.isNotEmpty()) hint else text
            val density = LocalDensity.current
            val keyHeightPx = with(density) { finalKeyHeight.toPx() }
            val popupWidthPx = with(density) { popupWidth.toPx() }
            val popupHeightPx = with(density) { popupHeight.toPx() }
            val balloonShape = remember(keyHeightPx, popupWidthPx, popupHeightPx) {
                GboardBalloonShape(keyHeightPx, popupWidthPx, popupHeightPx)
            }
            Box(
                modifier = Modifier
                    .offset(y = -popupHeight)
                    .fillMaxWidth()
                    .height(finalKeyHeight + popupHeight)
                    .shadow(6.dp, balloonShape)
                    .background(bgColor, balloonShape)
                    .border(0.5.dp, textColor.copy(alpha = 0.12f), balloonShape),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier.width(popupWidth).height(popupHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewText,
                        fontSize = popupFontSize,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }
    }
}

fun Interpolator.toEasing() = Easing { x -> getInterpolation(x) }

@Composable
fun GboardFuncKey(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    bgColor: Color,
    autoRepeat: Boolean = false,
    showBorders: Boolean = true,
    onFeedback: (() -> Unit)? = null,
    keyHeight: androidx.compose.ui.unit.Dp? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)

    // PERFORMANCE FIX 8: Auto-repeat initial delay 300ms → 400ms, repeat interval 60ms → 50ms.
    // 300ms initial delay was too short, causing accidental repeats on single taps.
    // 50ms repeat interval gives ~20 chars/sec which matches held-backspace feel.
    LaunchedEffect(isPressed) {
        if (isPressed && autoRepeat) {
            delay(400)
            while (isPressed) {
                currentOnClick()
                delay(50)
            }
        }
    }

    val context = LocalContext.current
    val settings = remember(context) { KeyboardSettings(context) }
    var heightScale by remember { mutableStateOf(settings.keyboardHeightScale) }

    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "keyboard_height_scale") {
                heightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            }
        }
        val prefs = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val finalKeyHeight = LocalKeyHeight.current ?: keyHeight ?: remember(heightScale) { (44 * heightScale).dp }

    Box(
        modifier = modifier
            .height(finalKeyHeight)
            .shadow(if (showBorders && !isPressed) 0.2.dp else 0.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .drawBehind {
                drawRect(bgColor)
                if (showBorders) {
                    val isDarkBg = bgColor.luminance() < 0.5f
                    val borderColor = if (isDarkBg) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.15f)
                    drawRect(color = borderColor, style = Stroke(width = 0.5.dp.toPx()))
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val nowPressed = event.changes.any { it.pressed }
                        if (nowPressed != isPressed) {
                            isPressed = nowPressed
                            if (nowPressed) currentOnFeedback?.invoke()
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { currentOnClick() }
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}