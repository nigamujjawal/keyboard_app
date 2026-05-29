package com.uj.desh.keyboard

import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun HandwritingKeyboard(
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onABC: () -> Unit,
    manager: HandwritingManager,
    onResult: (String) -> Unit,
    themeKeyColor: Color,
    textColor: Color,
    themeFuncKeyColor: Color,
    onFeedback: () -> Unit,
    fontViewModel: FontViewModel = remember { FontViewModel() },
    heightScale: Float = 1.0f
) {
    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    val lastInputTime = remember { mutableLongStateOf(0L) }
    var lastPoint by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var drawTrigger by remember { mutableLongStateOf(0L) } // Forces recomposition for smoothness
    val suggestionText = remember { mutableStateOf("") }
    var strokeCount by remember { mutableIntStateOf(0) }
    var isRecognizing by remember { mutableStateOf(false) }
    var currentLanguage by remember { mutableStateOf("hi-IN") }

    // Animation states
    val strokeOpacity by animateFloatAsState(if (paths.isNotEmpty()) 0.95f else 0.7f)
    val suggestPulse by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "suggest_pulse"
    )

    // Recognition timer - optimized for speed and delivery
    LaunchedEffect(paths.size) {
        if (paths.isNotEmpty()) {
            while (true) {
                delay(500) // Lower delay for faster response
                val timeSinceLastInput = System.currentTimeMillis() - lastInputTime.longValue
                if (timeSinceLastInput >= 500 && !isRecognizing) {
                    isRecognizing = true
                    strokeCount = manager.getStrokeCount()

                    manager.recognize { result ->
                        if (result.isNotEmpty()) {
                            onResult(result) // Actually send to input field
                            suggestionText.value = result
                            Log.d("Handwriting UI", "Sent to input: $result")
                            
                            // Auto-clear for next word
                            paths.clear()
                            manager.clear()
                        }
                        isRecognizing = false
                    }
                    break
                }
            }
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember(context) { KeyboardSettings(context) }
    var activeHeightScale by remember(heightScale) { mutableStateOf(heightScale) }
    
    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "keyboard_height_scale") {
                activeHeightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            }
        }
        val prefs = context.getSharedPreferences("keyboard_settings", android.content.Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val finalHeight = remember(activeHeightScale) { (280 * activeHeightScale).dp }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(finalHeight),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // ═══════════════════════════════════════════════════════════════
        // TOP HEADER: Status + Language Switch + Clear
        // ═══════════════════════════════════════════════════════════════
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(Color.White.copy(0.08f))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Status message (Click to insert immediately)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        enabled = suggestionText.value.isNotEmpty(),
                        onClick = {
                            onResult(suggestionText.value)
                            suggestionText.value = ""
                            paths.clear()
                            manager.clear()
                            onFeedback()
                        }
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = when {
                        isRecognizing -> "🔍 Recognizing..."
                        suggestionText.value.isNotEmpty() -> "✅ ${suggestionText.value} (Tap to insert)"
                        paths.isNotEmpty() -> "✏️ Keep writing... (${strokeCount} strokes)"
                        else -> "✍️ Draw Hindi or English"
                    },
                    color = if (suggestionText.value.isNotEmpty()) Color(0xFF4DB6AC) else textColor.copy(if (isRecognizing) 0.8f else 0.6f),
                    fontSize = 12.sp,
                    fontWeight = if (isRecognizing || suggestionText.value.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                    modifier = if (isRecognizing) Modifier.scale(suggestPulse) else Modifier
                )
            }

            // Right: Language toggle
            IconButton(
                onClick = {
                    currentLanguage = if (currentLanguage == "hi-IN") "en-US" else "hi-IN"
                    manager.switchLanguage(currentLanguage)
                    suggestionText.value = ""
                    paths.clear()
                    onFeedback()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Text(
                    text = if (currentLanguage == "hi-IN") "हि" else "EN",
                    color = Color(0xFF4DB6AC),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Clear button
            IconButton(
                onClick = {
                    paths.clear()
                    manager.clear()
                    suggestionText.value = ""
                    onFeedback()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    null,
                    tint = textColor.copy(0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // ═══════════════════════════════════════════════════════════════
        // MAIN DRAWING CANVAS
        // ═══════════════════════════════════════════════════════════════
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isRecognizing) Color(0xFF1D1D1D).copy(0.9f)
                    else Color.White.copy(0.04f)
                )
                .border(
                    1.5.dp,
                    if (paths.isNotEmpty()) Color(0xFF4DB6AC).copy(0.4f)
                    else textColor.copy(0.08f),
                    RoundedCornerShape(12.dp)
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            lastInputTime.longValue = System.currentTimeMillis()
                            manager.startStroke(offset.x, offset.y)
                            currentPath = Path().apply { moveTo(offset.x, offset.y) }
                            lastPoint = offset
                            paths.add(currentPath!!)
                            strokeCount = manager.getStrokeCount()
                            drawTrigger++
                        },
                        onDrag = { change, _ ->
                            lastInputTime.longValue = System.currentTimeMillis()
                            change.consume()

                            val newPoint = change.position
                            manager.addPoint(newPoint.x, newPoint.y)
                            
                            val midX = (lastPoint.x + newPoint.x) / 2
                            val midY = (lastPoint.y + newPoint.y) / 2
                            currentPath?.quadraticTo(lastPoint.x, lastPoint.y, midX, midY)
                            lastPoint = newPoint
                            drawTrigger++ // Force real-time refresh
                        },
                        onDragEnd = {
                            currentPath?.lineTo(lastPoint.x, lastPoint.y)
                            manager.endStroke()
                            currentPath = null
                        }
                    )
                }
        ) {
            // Stroke rendering with gradient effect
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Ensure recomposition by observing drawTrigger
                val _trigger = drawTrigger 
                
                paths.forEachIndexed { index, path ->
                    val isLatest = index == paths.size - 1
                    val alpha = (1f - (index.toFloat() / paths.size * 0.3f)) * strokeOpacity
                    
                    // 1. Subtle Outer Glow
                    drawPath(
                        path = path,
                        color = (if (isLatest) Color(0xFF4DB6AC) else textColor).copy(alpha * 0.15f),
                        style = Stroke(
                            width = 12.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // 2. Main Stroke
                    drawPath(
                        path = path,
                        color = textColor.copy(alpha),
                        style = Stroke(
                            width = 5.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // 3. Inner Detail (Shimmer) for latest stroke
                    if (isLatest) {
                        drawPath(
                            path = path,
                            color = Color(0xFF4DB6AC).copy(0.4f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            // Empty state with hint
            if (paths.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Gesture,
                        null,
                        tint = textColor.copy(0.15f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Draw ${if (currentLanguage == "hi-IN") "Hindi" else "English"} here",
                        color = textColor.copy(0.4f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Will recognize after you pause",
                        color = textColor.copy(0.25f),
                        fontSize = 11.sp
                    )
                }
            }

            // Loading indicator during recognition
            if (isRecognizing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF4DB6AC).copy(0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF4DB6AC),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // ═══════════════════════════════════════════════════════════════
        // BOTTOM CONTROLS
        // ═══════════════════════════════════════════════════════════════
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ABC button
            GboardFuncKey(Modifier.weight(1.4f), onABC, themeFuncKeyColor) {
                Text(
                    fontViewModel.applyFont("ABC"),
                    fontSize = 14.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold
                )
            }

            // Language hint icon
            GboardFuncKey(Modifier.weight(0.95f), { onFeedback() }, themeFuncKeyColor) {
                Icon(
                    Icons.Default.Language,
                    null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Space
            GboardKey(
                "",
                fontViewModel.applyFont("Space"),
                Modifier.weight(3.8f),
                { onSpace() },
                themeKeyColor,
                textColor,
                { _ -> onFeedback() }
            )

            // Backspace
            GboardFuncKey(Modifier.weight(1.2f), { onFeedback(); onDelete() }, themeFuncKeyColor, true) {
                Icon(
                    Icons.AutoMirrored.Filled.Backspace,
                    null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Send / Enter
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onEnter() }, Color(0xFF4DB6AC)) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}