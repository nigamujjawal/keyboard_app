package com.uj.desh.keyboard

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import kotlinx.coroutines.delay

// ── Performance: lowLatencyClickable ──────────────────────────────────────────
fun Modifier.lowLatencyClickable(
    onClick: () -> Unit,
    onPress: (() -> Unit)? = null
): Modifier = this.pointerInput(Unit) {
    detectTapGestures(
        onPress = {
            onPress?.invoke()
            try { awaitRelease() } finally { }
        },
        onTap = { onClick() }
    )
}

// ── CompositionLocals ─────────────────────────────────────────────────────────
val LocalKeyHeight = staticCompositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

/**
 * PERF FIX #1 & #2: heightScale is now provided via CompositionLocal instead of
 * each GboardKey registering its own SharedPreferences listener and creating its
 * own KeyboardSettings instance. This eliminates 30-40 listener registrations and
 * SharedPreferences reads per keyboard inflate.
 *
 * Set this in DeshKeyboardUIScreen's CompositionLocalProvider block alongside LocalKeyHeight.
 */
val LocalKeyHeightScale = staticCompositionLocalOf { 1.0f }

// ── Colours ───────────────────────────────────────────────────────────────────
internal val GboardLightKey     = Color(0xFFFFFFFF)
internal val GboardLightFuncKey = Color(0xFFDADCE0)
internal val GboardDarkKey      = Color(0xFF3C4043)
internal val GboardDarkFuncKey  = Color(0xFF303134)
internal val GboardTeal         = Color(0xFF4DB6AC)
internal val TextHint           = Color(0xFF80868B)

// ── PERF FIX #11: Singleton key shape — never re-allocated per recomposition ──
private val KeyShape = RoundedCornerShape(4.dp)

// ── Ripple ────────────────────────────────────────────────────────────────────
class RippleData(val offset: Offset, val color: Color, val isRGB: Boolean) {
    val progress = Animatable(0f)
}

// ── Balloon popup shape ───────────────────────────────────────────────────────
class GboardBalloonShape(
    private val keyHeightPx: Float,
    private val popupWidthPx: Float,
    private val popupHeightPx: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val W = size.width
        val H_pop = popupHeightPx
        val W_pop = popupWidthPx
        val H_key = keyHeightPx
        val cornerRadius = with(density) { 8.dp.toPx() }
        val keyCornerRadius = with(density) { 4.dp.toPx() }
        val path = Path().apply {
            val xPopLeft   = (W - W_pop) / 2
            val xPopRight  = (W + W_pop) / 2
            val yPopTop    = 0f
            val yPopBottom = H_pop
            val xKeyLeft   = 0f
            val xKeyRight  = W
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

// ─────────────────────────────────────────────────────────────────────────────
// GboardKey
// ─────────────────────────────────────────────────────────────────────────────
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
    keyHeight: androidx.compose.ui.unit.Dp? = null,
    rawText: String = text
) {
    var isPressed by remember { mutableStateOf(false) }
    var isLongPressed by remember { mutableStateOf(false) }

    val labelForFeedback = if (text.isNotEmpty()) text else if (hint.isNotEmpty()) hint else ""

    val currentOnClick     by rememberUpdatedState(onClick)
    val currentOnFeedback  by rememberUpdatedState(onFeedback)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    // PERF FIX #1 & #2: Read from CompositionLocal — no per-key SharedPrefs listener,
    // no per-key KeyboardSettings instantiation.
    val heightScale    = LocalKeyHeightScale.current
    val finalKeyHeight = LocalKeyHeight.current ?: keyHeight ?: remember(heightScale) { (44 * heightScale).dp }

    // PERF FIX #12: Cache TextStyle objects so they aren't re-created every recompose.
    val labelStyle = remember(textColor) { TextStyle(fontSize = 20.sp, color = textColor) }
    val hintStyleCentre = remember(textColor) { TextStyle(fontSize = 12.sp, color = textColor.copy(alpha = 0.4f)) }
    val hintStyleCorner = remember { TextStyle(fontSize = 9.sp, color = TextHint) }

    Box(
        modifier = modifier
            .height(finalKeyHeight)
            .onGloballyPositioned { coords ->
                if (onPos != null && rawText.isNotEmpty()) {
                    onPos(if (rawText.length == 1) rawText.lowercase() else rawText, coords)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // PERF FIX #11: reuse singleton shape — no allocation per recompose
                .clip(KeyShape)
                // PERF FIX #3: press-state alpha is now a draw-phase graphicsLayer operation.
                // This means toggling isPressed only triggers a re-draw (render thread),
                // NOT a recompose + re-layout of the key's children.
                .graphicsLayer {
                    alpha = if (isPressed) 0.82f else 1f
                }
                .drawBehind {
                    val finalBgColor = when {
                        !showBorders && text.isNotEmpty() && !isFuncKey -> Color.Transparent
                        else -> bgColor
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
                        drawRect(
                            color = textColor.copy(alpha = 0.15f),
                            style = Stroke(width = 0.5.dp.toPx())
                        )
                    }
                }
                // ── POINTER INPUT ──────────────────────────────────────────────
                // When glide is enabled, the parent Box uses detectDragGestures which
                // wins the touch-slop race. GboardKey only needs to handle taps;
                // the Compose gesture system routes drags to the parent automatically.
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            isLongPressed = false
                            currentOnFeedback(labelForFeedback)
                            try {
                                awaitRelease()
                            } finally {
                                // PERF FIX #4: Removed the 150 ms artificial minimum hold.
                                // The key was kept visually "pressed" for up to 150 ms even
                                // after the user tapped the next key, causing visible lag for
                                // fast typists. The popup AnimatedVisibility exit (85 ms) is
                                // sufficient visual feedback on its own.
                                isPressed = false
                                isLongPressed = false
                            }
                        },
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
                val hAlign = if (text.isEmpty()) Alignment.Center else Alignment.TopEnd
                Text(
                    text = hint,
                    style = if (text.isEmpty()) hintStyleCentre else hintStyleCorner,
                    modifier = Modifier
                        .align(hAlign)
                        .padding(if (text.isEmpty()) 0.dp else 2.dp)
                )
            }

            if (text.isNotEmpty()) {
                // PERF FIX #12: use cached TextStyle
                Text(text = text, style = labelStyle)
            }

            if (lottieAsset != null) {
                val composition by rememberLottieComposition(LottieCompositionSpec.Asset(lottieAsset))
                val lottieAnimatable = rememberLottieAnimatable()
                LaunchedEffect(isPressed) {
                    if (isPressed) {
                        lottieAnimatable.animate(
                            composition = composition,
                            iterations = 1,
                            initialProgress = 0f
                        )
                    }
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

        // ── Key popup preview ──────────────────────────────────────────────
        val showPopup = isPressed && (if (isLongPressed && hint.isNotEmpty()) hint else text).isNotEmpty()
        val popupWidth    = remember(heightScale) { (48 * heightScale).dp }
        val popupHeight   = remember(heightScale) { (58 * heightScale).dp }
        val popupFontSize = remember(heightScale) { (28 * heightScale).sp }

        AnimatedVisibility(
            visible = showPopup,
            enter = fadeIn(animationSpec = tween(60)) + scaleIn(initialScale = 0.85f, animationSpec = tween(60)),
            exit  = fadeOut(animationSpec = tween(85)) + scaleOut(targetScale = 0.85f, animationSpec = tween(85))
        ) {
            val previewText = if (isLongPressed && hint.isNotEmpty()) hint else text
            val density = LocalDensity.current
            val keyHeightPx   = with(density) { finalKeyHeight.toPx() }
            val popupWidthPx  = with(density) { popupWidth.toPx() }
            val popupHeightPx = with(density) { popupHeight.toPx() }
            // balloonShape is stable as long as dimensions don't change — already remembered
            val balloonShape = remember(keyHeightPx, popupWidthPx, popupHeightPx) {
                GboardBalloonShape(keyHeightPx, popupWidthPx, popupHeightPx)
            }
            Box(
                modifier = Modifier
                    .offset(y = -popupHeight)
                    .fillMaxWidth()
                    .height(finalKeyHeight + popupHeight)
                    // PERF FIX #10: graphicsLayer elevation instead of .shadow() so the
                    // shadow is composited on the render thread without a separate layer pass.
                    .graphicsLayer {
                        shadowElevation = 6.dp.toPx()
                        shape = balloonShape
                        clip = true
                    }
                    .background(bgColor, balloonShape)
                    .border(0.5.dp, textColor.copy(alpha = 0.12f), balloonShape),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier.width(popupWidth).height(popupHeight),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = previewText,
                        transitionSpec = {
                            (fadeIn(spring(stiffness = Spring.StiffnessHigh)) +
                                    scaleIn(initialScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessHigh)))
                                .togetherWith(
                                    fadeOut(spring(stiffness = Spring.StiffnessHigh)) +
                                            scaleOut(targetScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessHigh))
                                )
                        },
                        label = "popup_text"
                    ) { targetText ->
                        Text(
                            text = targetText,
                            fontSize = popupFontSize,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

fun Interpolator.toEasing() = Easing { x -> getInterpolation(x) }

// ─────────────────────────────────────────────────────────────────────────────
// GboardFuncKey
// ─────────────────────────────────────────────────────────────────────────────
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

    val currentOnClick    by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)

    LaunchedEffect(isPressed) {
        if (isPressed && autoRepeat) {
            delay(300)
            while (isPressed) {
                currentOnClick()
                delay(60)
            }
        }
    }

    // PERF FIX #1 & #2: Read heightScale from CompositionLocal — no per-key SharedPrefs.
    val heightScale    = LocalKeyHeightScale.current
    val finalKeyHeight = LocalKeyHeight.current ?: keyHeight ?: remember(heightScale) { (44 * heightScale).dp }

    Box(
        modifier = modifier
            .height(finalKeyHeight)
            // PERF FIX #3: graphicsLayer for press alpha — draw-phase only, no recompose.
            .graphicsLayer { alpha = if (isPressed) 0.82f else 1f }
            // PERF FIX #11: singleton KeyShape
            .clip(KeyShape)
            .drawBehind {
                drawRect(bgColor)
                if (showBorders) {
                    val isDarkBg = bgColor.luminance() < 0.5f
                    val borderColor = if (isDarkBg) Color.White.copy(alpha = 0.15f)
                    else Color.Black.copy(alpha = 0.15f)
                    drawRect(color = borderColor, style = Stroke(width = 0.5.dp.toPx()))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        currentOnFeedback?.invoke()
                        try { awaitRelease() } finally { isPressed = false }
                    },
                    onTap = { currentOnClick() }
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}