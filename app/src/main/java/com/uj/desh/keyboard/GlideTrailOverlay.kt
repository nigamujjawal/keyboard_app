package com.uj.desh.keyboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * GlideTrailOverlay — draws the glowing swipe trail over the keyboard.
 *
 * PERF FIX #9 — Incremental path building.
 *
 * Previously the entire Catmull-Rom path was rebuilt from scratch on every
 * single drag event (every ~16 ms at 60 fps). For a 500 ms swipe that means
 * ~30 full path recalculations, each touching every point collected so far.
 *
 * Now:
 *  • A persistent [trailPath] Path object is kept in remember {}.
 *  • On each new point we only append the ONE new cubic segment.
 *  • The Canvas lambda just draws the already-built path — O(1) per frame
 *    instead of O(n) where n = number of drag samples.
 *  • The path is reset (via [pathVersion] key) when a new swipe starts
 *    (points list goes from >1 back to 0/1).
 *
 * Other improvements retained from original:
 *  • Smooth bezier trail (Catmull-Rom → cubic bezier).
 *  • Animated fade-out when the finger lifts (~380 ms).
 *  • Dot at current finger position for tactile feel.
 *  • Early return when alpha is effectively 0.
 */
@Composable
fun GlideTrailOverlay(
    points: List<Offset>,
    isActive: Boolean,
    trailColor: Color = Color(0xFF4DB6AC),
    modifier: Modifier = Modifier
) {
    // ── Fade animation ────────────────────────────────────────────────────────
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            alpha.snapTo(1f)
        } else {
            alpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
            )
        }
    }

    // Also snap to visible as soon as we get the first 2 points
    LaunchedEffect(points.size) {
        if (points.size == 2) alpha.snapTo(1f)
    }

    if (alpha.value <= 0.01f) return  // Nothing to draw — skip Canvas entirely

    // ── PERF FIX #9: Persistent path object, rebuilt only when swipe resets ──
    // pathVersion increments each time points drops back to 0 or 1, signalling
    // a new swipe. We re-key the path remember on it so it gets a fresh Path().
    val pathVersion = remember { mutableIntStateOf(0) }
    val prevSize    = remember { mutableIntStateOf(0) }

    // Detect swipe reset: points count going from ≥2 down to 0 or 1
    if (prevSize.intValue >= 2 && points.size <= 1) {
        pathVersion.intValue++
    }
    prevSize.intValue = points.size

    // The persistent path — replaced only on new swipe
    val trailPath = remember(pathVersion.intValue) { Path() }

    // Incrementally append only the newest segment
    if (points.size == 2) {
        // First two points: start the path
        trailPath.reset()
        trailPath.moveTo(points[0].x, points[0].y)
        trailPath.lineTo(points[1].x, points[1].y)
    } else if (points.size > 2) {
        // Each new point: append one cubic Catmull-Rom segment using the last 3 points
        val n  = points.size
        val p0 = points[n - 3]
        val p1 = points[n - 2]
        val p2 = points[n - 1]

        val cp1x = p1.x + (p2.x - p0.x) / 6f
        val cp1y = p1.y + (p2.y - p0.y) / 6f
        val cp2x = p2.x - (p2.x - p0.x) / 6f
        val cp2y = p2.y - (p2.y - p0.y) / 6f

        trailPath.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
    }

    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas

        val a = alpha.value

        // ── Outer glow (wide, low alpha) ──────────────────────────────────────
        drawPath(
            path = trailPath,
            color = trailColor.copy(alpha = a * 0.20f),
            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // ── Mid glow ──────────────────────────────────────────────────────────
        drawPath(
            path = trailPath,
            color = trailColor.copy(alpha = a * 0.40f),
            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // ── Core trail ────────────────────────────────────────────────────────
        drawPath(
            path = trailPath,
            color = trailColor.copy(alpha = a * 0.90f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // ── Dot at current finger position ────────────────────────────────────
        val tip = points.last()
        drawCircle(
            color = Color.White.copy(alpha = a * 0.95f),
            radius = 5.dp.toPx(),
            center = tip
        )
        drawCircle(
            color = trailColor.copy(alpha = a * 0.70f),
            radius = 8.dp.toPx(),
            center = tip,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}