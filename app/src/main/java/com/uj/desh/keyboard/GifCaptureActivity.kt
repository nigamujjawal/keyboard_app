package com.uj.desh.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.*
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// ─────────────────────────────────────────────────────────────────────────────
// Filter Definitions
// ─────────────────────────────────────────────────────────────────────────────

enum class GifFilter(val label: String, val previewColor: Color) {
    NONE("Normal",  Color(0xFF607D8B)),
    GRAYSCALE("B&W", Color(0xFF424242)),
    SEPIA("Sepia",  Color(0xFF8D6E63)),
    WARM("Warm",    Color(0xFFEF6C00)),
    COOL("Cool",    Color(0xFF0D47A1)),
    VIGNETTE("Cinema", Color(0xFF1A1A1A)),
    NEGATIVE("Negate", Color(0xFF6A1B9A)),
    VINTAGE("Vintage", Color(0xFF8D6E63)),
    PINK("Romantic", Color(0xFFF48FB1)),
    MONO("Mono", Color(0xFF212121)),
    PIXELATE("Retro", Color(0xFF4CAF50)),
    GLITCH("Glitch", Color(0xFFE91E63)),
    SKETCH("Sketch", Color(0xFF9E9E9E))
}

// ─────────────────────────────────────────────────────────────────────────────
// Apply filter to a Bitmap (used at capture time — android.graphics APIs)
// ─────────────────────────────────────────────────────────────────────────────

fun applyFilterToBitmap(src: Bitmap, filter: GifFilter): Bitmap {
    if (filter == GifFilter.NONE) return src

    val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(result)

    when (filter) {
        GifFilter.GRAYSCALE -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix()
            cm.setSaturation(0f)
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.SEPIA -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix(floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f,     0f,     0f,     1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.WARM -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix(floatArrayOf(
                1.25f, 0f,   0f,   0f, 20f,
                0f,    1.0f, 0f,   0f, 8f,
                0f,    0f,   0.75f,0f, -20f,
                0f,    0f,   0f,   1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.COOL -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix(floatArrayOf(
                0.75f, 0f,   0f,    0f, -20f,
                0f,    1.0f, 0f,    0f, 5f,
                0f,    0f,   1.25f, 0f, 20f,
                0f,    0f,   0f,    1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.VIGNETTE -> {
            canvas.drawBitmap(src, 0f, 0f, null)
            val paint = AndroidPaint()
            val cx = src.width / 2f
            val cy = src.height / 2f
            val radius = maxOf(src.width, src.height) * 0.9f
            val gradient = RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.argb(210, 0, 0, 0)
                ),
                floatArrayOf(0.40f, 1.0f),
                Shader.TileMode.CLAMP
            )
            paint.shader = gradient
            canvas.drawRect(0f, 0f, src.width.toFloat(), src.height.toFloat(), paint)
        }

        GifFilter.NEGATIVE -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix(floatArrayOf(
                -1f, 0f,  0f,  0f, 255f,
                0f,  -1f, 0f,  0f, 255f,
                0f,  0f,  -1f, 0f, 255f,
                0f,  0f,  0f,  1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.VINTAGE -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix(floatArrayOf(
                0.9f, 0.1f, 0.1f, 0f, 0f,
                0.1f, 0.8f, 0.1f, 0f, 0f,
                0.1f, 0.1f, 0.7f, 0f, 0f,
                0f,   0f,   0f,   1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.PINK -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix(floatArrayOf(
                1.2f, 0f,   0f,   0f, 30f,
                0f,   0.8f, 0f,   0f, -10f,
                0f,   0f,   1.1f, 0f, 20f,
                0f,   0f,   0f,   1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.MONO -> {
            val paint = AndroidPaint()
            val cm = AndroidColorMatrix()
            cm.setSaturation(0f)
            val contrast = 3.5f
            val translate = -128f * (contrast - 1f)
            val contrastMatrix = AndroidColorMatrix(floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            ))
            cm.postConcat(contrastMatrix)
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(src, 0f, 0f, paint)
        }

        GifFilter.PIXELATE -> {
            val pixelSize = 8
            val width = src.width
            val height = src.height
            val scaledDown = Bitmap.createScaledBitmap(src, maxOf(1, width / pixelSize), maxOf(1, height / pixelSize), false)
            val scaledUp = Bitmap.createScaledBitmap(scaledDown, width, height, false)
            scaledDown.recycle()
            
            canvas.drawBitmap(scaledUp, 0f, 0f, null)
            scaledUp.recycle()

            val gridPaint = AndroidPaint().apply {
                color = android.graphics.Color.argb(35, 0, 0, 0)
                strokeWidth = 1f
            }
            var x = 0f
            while (x < width) {
                canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
                x += pixelSize
            }
            var y = 0f
            while (y < height) {
                canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
                y += pixelSize
            }
        }

        GifFilter.GLITCH -> {
            val redPaint = AndroidPaint().apply {
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            val greenPaint = AndroidPaint().apply {
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    0f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                ))
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
            }
            val bluePaint = AndroidPaint().apply {
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                ))
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
            }
            canvas.drawBitmap(src, -3f, 0f, redPaint)
            canvas.drawBitmap(src, 1f, 1f, greenPaint)
            canvas.drawBitmap(src, 2f, -1f, bluePaint)

            val linePaint = AndroidPaint().apply {
                color = android.graphics.Color.argb(35, 0, 0, 0)
                strokeWidth = 1f
            }
            var y = 0f
            while (y < src.height) {
                canvas.drawLine(0f, y, src.width.toFloat(), y, linePaint)
                y += 6f
            }

            val glitchPaint = AndroidPaint().apply {
                color = android.graphics.Color.argb(60, 255, 255, 255)
            }
            canvas.drawRect(0f, src.height * 0.25f, src.width.toFloat(), src.height * 0.28f, glitchPaint)
            canvas.drawRect(0f, src.height * 0.70f, src.width.toFloat(), src.height * 0.74f, glitchPaint)
        }

        GifFilter.SKETCH -> {
            val grayPaint = AndroidPaint()
            val grayCm = AndroidColorMatrix()
            grayCm.setSaturation(0f)
            grayPaint.colorFilter = ColorMatrixColorFilter(grayCm)
            canvas.drawBitmap(src, 0f, 0f, grayPaint)

            val temp = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val tempCanvas = AndroidCanvas(temp)
            tempCanvas.drawBitmap(src, 0f, 0f, grayPaint)

            val diffPaint = AndroidPaint()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                diffPaint.blendMode = android.graphics.BlendMode.DIFFERENCE
            } else {
                diffPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.XOR)
            }
            canvas.drawBitmap(temp, 1.5f, 1.5f, diffPaint)
            temp.recycle()

            val finalTemp = Bitmap.createBitmap(result)
            val finalPaint = AndroidPaint().apply {
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    -6f, 0f, 0f, 0f, 255f,
                    0f, -6f, 0f, 0f, 255f,
                    0f, 0f, -6f, 0f, 255f,
                    0f,  0f,  0f,  1f, 0f
                ))
            }
            canvas.drawBitmap(finalTemp, 0f, 0f, finalPaint)
            finalTemp.recycle()
        }

        GifFilter.NONE -> canvas.drawBitmap(src, 0f, 0f, null)
    }

    return result
}

// Helper to copy captured GIF to persistent custom GIFs directory
fun saveGifToPersistentStorage(context: Context, gifFile: File): File? {
    return try {
        val targetDir = File(context.filesDir, "custom_gifs").apply { if (!exists()) mkdirs() }
        val targetFile = File(targetDir, "custom_${System.currentTimeMillis()}.gif")
        gifFile.inputStream().use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        Log.d("GifCapture", "Persistent GIF saved: ${targetFile.absolutePath}")
        targetFile
    } catch (e: Exception) {
        Log.e("GifCapture", "Failed to save persistent GIF", e)
        null
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Activity
// ─────────────────────────────────────────────────────────────────────────────

class GifCaptureActivity : ComponentActivity() {

    private lateinit var cameraExecutor: ExecutorService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()

        setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                GifCaptureScreen(
                    onGifCaptured = { uri ->
                        Toast.makeText(this, "GIF Saved!", Toast.LENGTH_SHORT).show()

                        SharedState.pendingGifUri = uri
                        SharedState.isNewGifAvailable = true

                        // Also persist for recovery
                        val prefs = getSharedPreferences("media_prefs", Context.MODE_PRIVATE)
                        prefs.edit().apply {
                            putBoolean("has_new_media", true)
                            putString("latest_media_uri", uri.toString())
                            putString("latest_media_mime", "image/gif")
                            apply()
                        }

                        // Notify the keyboard service
                        val broadcastIntent = Intent("com.uj.desh.GIF_READY").apply {
                            setPackage(packageName)
                            data = uri
                            putExtra("uri", uri.toString())
                        }
                        sendBroadcast(broadcastIntent)

                        // Re-trigger keyboard
                        DeshKeyboardService.instance?.requestShowSelf(0)

                        finish()
                    },
                    onCancel = { finish() }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Permission Guard Screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GifCaptureScreen(
    onGifCaptured: (Uri) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted -> hasCameraPermission = isGranted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    if (hasCameraPermission) {
        CameraContent(onGifCaptured, onCancel)
    } else {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Camera UI
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CameraContent(
    onGifCaptured: (Uri) -> Unit,
    onCancel: () -> Unit
) {
    val context       = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView   = remember { 
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        } 
    }
    val scope         = rememberCoroutineScope()

    var lensFacing     by remember { mutableStateOf(CameraSelector.LENS_FACING_FRONT) }
    var isCapturing    by remember { mutableStateOf(false) }
    var isProcessing   by remember { mutableStateOf(false) }
    var capturedGifUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFilter by remember { mutableStateOf(GifFilter.NONE) }
    
    // Flash / Torch state
    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var isFlashOn      by remember { mutableStateOf(false) }

    // Camera flip animation
    var flipRotation by remember { mutableStateOf(0f) }
    val animatedFlipRotation by animateFloatAsState(
        targetValue = flipRotation,
        animationSpec = tween(durationMillis = 100),
        label = "flipRotation"
    )

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    // Re-bind camera whenever lens changes
    LaunchedEffect(lensFacing) {
        val cameraProvider = cameraProviderFuture.get()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()
        try {
            cameraProvider.unbindAll()
            cameraInstance = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)
            // Re-apply torch if toggled
            cameraInstance?.cameraControl?.enableTorch(isFlashOn)
        } catch (e: Exception) {
            Log.e("GifCapture", "Camera binding failed", e)
        }
    }

    // ── Compose-side color filter for LIVE preview ─────────────────────────
    val liveColorFilter: ColorFilter? = when (selectedFilter) {
        GifFilter.GRAYSCALE -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0f) }
        )
        GifFilter.SEPIA -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f,     0f,     0f,     1f, 0f
            ))
        )
        GifFilter.WARM -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                1.25f, 0f,    0f,    0f, 0.08f,
                0f,    1.0f,  0f,    0f, 0.03f,
                0f,    0f,    0.75f, 0f, -0.08f,
                0f,    0f,    0f,    1f, 0f
            ))
        )
        GifFilter.COOL -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                0.75f, 0f,    0f,    0f, -0.08f,
                0f,    1.0f,  0f,    0f, 0.02f,
                0f,    0f,    1.25f, 0f, 0.08f,
                0f,    0f,    0f,    1f, 0f
            ))
        )
        GifFilter.NEGATIVE -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                -1f, 0f,  0f,  0f, 1f,
                0f,  -1f, 0f,  0f, 1f,
                0f,  0f,  -1f, 0f, 1f,
                0f,  0f,  0f,  1f, 0f
            ))
        )
        GifFilter.VINTAGE -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                0.9f, 0.1f, 0.1f, 0f, 0f,
                0.1f, 0.8f, 0.1f, 0f, 0f,
                0.1f, 0.1f, 0.7f, 0f, 0f,
                0f,   0f,   0f,   1f, 0f
            ))
        )
        GifFilter.PINK -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                1.2f, 0f,    0f,    0f, 0.12f,
                0f,    0.8f,  0f,    0f, -0.04f,
                0f,    0f,    1.1f,  0f, 0.08f,
                0f,    0f,    0f,    1f, 0f
            ))
        )
        GifFilter.MONO -> ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
                val contrast = 3.5f
                val translate = -0.5f * (contrast - 1f)
                val contrastMatrix = ColorMatrix(floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                timesAssign(contrastMatrix)
            }
        )
        GifFilter.PIXELATE -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                1.0f, 0f,   0f,   0f, 0f,
                0f,   1.0f, 0f,   0f, 0f,
                0f,   0f,   1.0f, 0f, 0f,
                0f,   0f,   0f,   1f, 0f
            ))
        )
        GifFilter.GLITCH -> ColorFilter.colorMatrix(
            ColorMatrix(floatArrayOf(
                1.1f, 0f,   0f,   0f, 0.05f,
                0f,   0.9f, 0f,   0f, -0.05f,
                0f,   0f,   1.2f, 0f, 0.05f,
                0f,   0f,   0f,   1f, 0f
            ))
        )
        GifFilter.SKETCH -> ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
                val contrast = 4f
                val translate = -0.5f * (contrast - 1f)
                val sketchMatrix = ColorMatrix(floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                timesAssign(sketchMatrix)
            }
        )
        else -> null
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // ── Camera / Preview View branch ──────────────────────────────────
        if (capturedGifUri == null) {
            
            // Full Screen Live View
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { colorFilter = liveColorFilter }
            )

            // Vignette live overlay
            if (selectedFilter == GifFilter.VIGNETTE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.82f)
                                ),
                                radius = 600f
                            )
                        )
                )
            }

            // Glitch live overlay
            if (selectedFilter == GifFilter.GLITCH) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            val lineSpacing = 6.dp.toPx()
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.15f),
                                    start = androidx.compose.ui.geometry.Offset(0f, y),
                                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                                y += lineSpacing
                            }
                            drawRect(
                                color = Color.White.copy(alpha = 0.12f),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.25f),
                                size = androidx.compose.ui.geometry.Size(size.width, 15.dp.toPx())
                            )
                            drawRect(
                                color = Color.White.copy(alpha = 0.12f),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.7f),
                                size = androidx.compose.ui.geometry.Size(size.width, 25.dp.toPx())
                            )
                        }
                )
            }

            // Pixelate live overlay
            if (selectedFilter == GifFilter.PIXELATE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            val pixelSize = 6.dp.toPx()
                            var x = 0f
                            while (x < size.width) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.2f),
                                    start = androidx.compose.ui.geometry.Offset(x, 0f),
                                    end = androidx.compose.ui.geometry.Offset(x, size.height),
                                    strokeWidth = 1.dp.toPx()
                                )
                                x += pixelSize
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.2f),
                                    start = androidx.compose.ui.geometry.Offset(0f, y),
                                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                                y += pixelSize
                            }
                        }
                )
            }

            // Top overlay bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cancel 'X' Button with Dotted Border
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onCancel() }
                        .drawWithContent {
                            drawContent()
                            val strokeWidth = 1.5.dp.toPx()
                            val dashedEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                floatArrayOf(6f, 6f),
                                0f
                            )
                            drawRoundRect(
                                color = Color.White,
                                cornerRadius = CornerRadius(4.dp.toPx()),
                                style = Stroke(
                                    width = strokeWidth,
                                    pathEffect = dashedEffect
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Title or label indicator
                Text(
                    text = "CUSTOM GIF",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 1.5.sp
                )

                // Flash Button '⚡' inside solid circular background
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isFlashOn) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.8f))
                        .clickable {
                            val hasFlash = cameraInstance?.cameraInfo?.hasFlashUnit() ?: false
                            if (hasFlash) {
                                isFlashOn = !isFlashOn
                                cameraInstance?.cameraControl?.enableTorch(isFlashOn)
                            } else {
                                Toast.makeText(context, "Flash not supported", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flash",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom controls with dark gradient overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(top = 24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ── Filter Selection Carousel ──────────────────────────────
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        items(GifFilter.values()) { filter ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { selectedFilter = filter }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(filter.previewColor)
                                        .then(
                                            if (selectedFilter == filter)
                                                Modifier.border(3.dp, Color(0xFFE91E63), CircleShape) // Beautiful fuchsia border!
                                            else
                                                Modifier.border(1.dp, Color.White.copy(0.4f), CircleShape)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (filter) {
                                        GifFilter.NONE      -> Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.GRAYSCALE -> Text("B&W", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        GifFilter.SEPIA     -> Text("SEP", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        GifFilter.WARM      -> Icon(Icons.Default.WbSunny, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.COOL      -> Icon(Icons.Default.AcUnit, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.VIGNETTE  -> Icon(Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.NEGATIVE  -> Text("NEG", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        GifFilter.VINTAGE   -> Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.PINK      -> Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.MONO      -> Text("MONO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        GifFilter.PIXELATE  -> Icon(Icons.Default.GridOn, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.GLITCH    -> Icon(Icons.Default.Tv, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        GifFilter.SKETCH    -> Icon(Icons.Default.Brush, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = filter.label,
                                    fontSize = 10.sp,
                                    color = if (selectedFilter == filter) Color(0xFFE91E63) else Color.White.copy(0.7f),
                                    fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // ── Bottom Capture Row ────────────────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp, start = 32.dp, end = 32.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Flip Camera
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                .clickable(enabled = !isCapturing && !isProcessing) {
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT)
                                        CameraSelector.LENS_FACING_BACK
                                    else
                                        CameraSelector.LENS_FACING_FRONT
                                    flipRotation += 180f
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlipCameraAndroid,
                                contentDescription = "Flip Camera",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp).rotate(animatedFlipRotation)
                            )
                        }

                        // Center: Capture Button (White Outer Ring + White Inner solid circle)
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color.Transparent)
                                .clickable(enabled = !isCapturing && !isProcessing) {
                                    isCapturing = true
                                    scope.launch {
                                        captureFramesAndCreateGif(
                                            context, previewView, lensFacing, selectedFilter
                                        ) { uri ->
                                            capturedGifUri = uri
                                            isCapturing = false
                                            isProcessing = false
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(4.dp, Color.White, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }

                        // Right: Keyboard / Back icon
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                .clickable { onCancel() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = "Back to Keyboard",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

        } else {
            // ── GIF Preview Screen after capture ───────────────────────────
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Vertical preview window with rounded corners
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black)
                        .border(1.dp, Color.White.copy(0.2f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(capturedGifUri)
                            .decoderFactory(GifDecoder.Factory())
                            .build(),
                        contentDescription = "Captured GIF",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Row of Retake and Send Buttons at the Bottom
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 40.dp, start = 24.dp, end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = { capturedGifUri = null },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF424242))
                    ) {
                        Text("Retake", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Button(
                        onClick = { capturedGifUri?.let { onGifCaptured(it) } },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
                    ) {
                        Icon(Icons.Default.Done, contentDescription = "Send", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }

        // ── Loading overlay ────────────────────────────────────────────
        if (isProcessing || isCapturing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFF00C853))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isCapturing) "Capturing Frames…" else "Encoding GIF…",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Frame Capture + GIF Creation (with filter applied per-frame)
// ─────────────────────────────────────────────────────────────────────────────

suspend fun captureFramesAndCreateGif(
    context: Context,
    previewView: PreviewView,
    lensFacing: Int,
    filter: GifFilter = GifFilter.NONE,
    onComplete: (Uri?) -> Unit
) = withContext(Dispatchers.IO) {
    val bitmaps = mutableListOf<Bitmap>()
    val frameCount = 12
    val delayBetweenFrames = 100L

    for (i in 0 until frameCount) {
        val rawBitmap = withContext(Dispatchers.Main) { previewView.bitmap }
        if (rawBitmap != null) {
            val maxWidth = 240
            val scale = maxWidth.toFloat() / rawBitmap.width
            val matrix = Matrix().apply {
                postScale(scale, scale)
                if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                    postScale(-1f, 1f, maxWidth / 2f, (rawBitmap.height * scale) / 2f)
                }
            }

            // Create scaled frame
            val resized = Bitmap.createBitmap(
                rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
            )

            // Recycle the massive full-size raw frame immediately
            rawBitmap.recycle()

            // Apply selected filter
            val filtered = applyFilterToBitmap(resized, filter)

            // If the filter created a new bitmap, recycle the intermediate resized bitmap
            if (resized != filtered) {
                resized.recycle()
            }

            bitmaps.add(filtered)
        }
        delay(delayBetweenFrames)
    }

    val gifEncoderHelper = GifEncoderHelper(context)
    val gifFile = gifEncoderHelper.createGif(bitmaps)

    // Free memory of final filtered frames
    bitmaps.forEach { it.recycle() }

    withContext(Dispatchers.Main) {
        if (gifFile != null) {
            val persistentFile = saveGifToPersistentStorage(context, gifFile)
            if (persistentFile != null) {
                onComplete(Uri.fromFile(persistentFile))
            } else {
                onComplete(Uri.fromFile(gifFile))
            }
        } else {
            Toast.makeText(context, "Failed to create GIF", Toast.LENGTH_SHORT).show()
            onComplete(null)
        }
    }
}



