package com.uj.desh.keyboard

import android.content.Context
import android.view.animation.Interpolator
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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

fun Modifier.lowLatencyClickable(
    onClick: () -> Unit,
    onPress: (() -> Unit)? = null
): Modifier = this.pointerInput(Unit) {
    detectTapGestures(
        onPress = {
            onPress?.invoke()
            try {
                awaitRelease()
            } finally {
            }
        },
        onTap = { onClick() }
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
 
            // Start at top left corner (inner side of corner)
            moveTo(xPopLeft + cornerRadius, yPopTop)
            
            // Top border to top right
            lineTo(xPopRight - cornerRadius, yPopTop)
            // Top right corner
            quadraticTo(xPopRight, yPopTop, xPopRight, yPopTop + cornerRadius)
            
            // Right border of popup
            lineTo(xPopRight, yPopBottom - cornerRadius)
            
            // Curve into the key neck (S-curve)
            cubicTo(
                xPopRight, yPopBottom,
                xKeyRight, yPopBottom,
                xKeyRight, yPopBottom + keyCornerRadius
            )
            
            // Right border of key
            lineTo(xKeyRight, yKeyBottom - keyCornerRadius)
            // Bottom right corner of key
            quadraticTo(xKeyRight, yKeyBottom, xKeyRight - keyCornerRadius, yKeyBottom)
            
            // Bottom border of key
            lineTo(xKeyLeft + keyCornerRadius, yKeyBottom)
            // Bottom left corner of key
            quadraticTo(xKeyLeft, yKeyBottom, xKeyLeft, yKeyBottom - keyCornerRadius)
            
            // Left border of key
            lineTo(xKeyLeft, yKeyTop + keyCornerRadius)
            
            // Curve out to the popup neck (S-curve)
            cubicTo(
                xKeyLeft, yPopBottom,
                xPopLeft, yPopBottom,
                xPopLeft, yPopBottom - cornerRadius
            )
            
            // Left border of popup
            lineTo(xPopLeft, yPopTop + cornerRadius)
            // Top left corner of popup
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

    // ⚡ FIX: Use rememberUpdatedState so that pointerInput always calls the LATEST
    // onClick/onFeedback lambdas.
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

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
                    // Background color with Pressed Highlight
                    val finalBgColor = if (isPressed) {
                        // Make it slightly darker/lighter based on theme
                        if (textColor == Color.White) bgColor.copy(alpha = 0.8f) 
                        else bgColor.copy(alpha = 0.9f)
                    } else {
                        if (!showBorders && text.isNotEmpty() && !isFuncKey) {
                            Color.Transparent
                        } else {
                            bgColor
                        }
                    }
                    
                    drawRect(finalBgColor)
                    
                    // Premium Glow Effect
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
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            val pressStartTime = System.currentTimeMillis()
                            isPressed = true
                            isLongPressed = false
                            currentOnFeedback(labelForFeedback)
                            
                            try {
                                awaitRelease()
                            } finally {
                                // Guarantee a minimum display duration of 150ms for the key preview pop-up,
                                // exactly mimicking Gboard's fluid, high-speed visual persistence.
                                val pressDuration = System.currentTimeMillis() - pressStartTime
                                if (pressDuration < 150) {
                                    delay(150 - pressDuration)
                                }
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
            // Hint text (like numbers on top row)
            if (hint.isNotEmpty()) {
                val hColor = if(text.isEmpty()) textColor.copy(alpha = 0.4f) else TextHint
                val hSize = if(text.isEmpty()) 12.sp else 9.sp
                val hAlign = if(text.isEmpty()) Alignment.Center else Alignment.TopEnd
                Text(hint, fontSize = hSize, color = hColor, modifier = Modifier.align(hAlign).padding(if(text.isEmpty()) 0.dp else 2.dp))
            }

            // Main key text
            if (text.isNotEmpty()) {
                Text(text, fontSize = 20.sp, color = textColor)
            }

            // Premium Lottie Animation Effect
            if (lottieAsset != null) {
                val composition by rememberLottieComposition(LottieCompositionSpec.Asset(lottieAsset))
                val lottieAnimatable = rememberLottieAnimatable()
                
                // Trigger animation on press
                LaunchedEffect(isPressed) {
                    if (isPressed) {
                        lottieAnimatable.animate(
                            composition = composition,
                            iterations = 1,
                            initialProgress = 0f
                        )
                    }
                }
                
                // Only show while animating
                if (lottieAnimatable.progress > 0f && lottieAnimatable.progress < 1f) {
                    LottieAnimation(
                        composition = composition,
                        progress = { lottieAnimatable.progress },
                        modifier = Modifier.fillMaxSize().scale(2f) // Large enough to see clearly
                    )
                }
            }
        }

        // Pop-up Preview (Visual "Pop") — Optimized for zero layout impact & smooth Gboard aesthetics
        val showPopup = isPressed && (if (isLongPressed && hint.isNotEmpty()) hint else text).isNotEmpty()
        
        // Scale the popup size and offset proportionally to the keyboard height scale for perfect aesthetics
        val popupWidth = remember(heightScale) { (48 * heightScale).dp }
        val popupHeight = remember(heightScale) { (58 * heightScale).dp }
        val popupFontSize = remember(heightScale) { (28 * heightScale).sp }

        AnimatedVisibility(
            visible = showPopup,
            enter = fadeIn(animationSpec = tween(durationMillis = 60)) + 
                    scaleIn(initialScale = 0.85f, animationSpec = tween(durationMillis = 60)),
            exit = fadeOut(animationSpec = tween(durationMillis = 85)) + 
                   scaleOut(targetScale = 0.85f, animationSpec = tween(durationMillis = 85))
        ) {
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
                    .offset(y = -popupHeight) // Shift upward by popup height so the top of the box is at -popupHeight
                    .fillMaxWidth() // Match parent (key) width
                    .height(finalKeyHeight + popupHeight) // Spans from top of popup down to bottom of key
                    .shadow(6.dp, balloonShape)
                    .background(bgColor, balloonShape)
                    .border(0.5.dp, textColor.copy(alpha = 0.12f), balloonShape),
                contentAlignment = Alignment.TopCenter
            ) {
                // Position the preview text in the upper balloon area
                Box(
                    modifier = Modifier
                        .width(popupWidth)
                        .height(popupHeight),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = previewText,
                        transitionSpec = {
                            (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessHigh)) + 
                             scaleIn(initialScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessHigh)))
                                .togetherWith(
                                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessHigh)) + 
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

// Extension to use Interpolator as Easing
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
 
    // Fix stale closure: ensure pointerInput always calls the latest onClick/onFeedback
    val currentOnClick by rememberUpdatedState(onClick)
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
                    drawRect(
                        color = borderColor,
                        style = Stroke(width = 0.5.dp.toPx())
                    )
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        currentOnFeedback?.invoke()
                        try {
                            awaitRelease()
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { currentOnClick() }
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}
