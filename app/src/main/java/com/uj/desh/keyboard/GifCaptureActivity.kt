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
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.inputmethod.InputMethodManager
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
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
    NEGATIVE("Negate", Color(0xFF6A1B9A))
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
            // Classic sepia matrix (values in 0–255 range)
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
            // Boost red, slightly boost green, reduce blue (0–255 offsets)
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
            // Reduce red, slightly boost green, boost blue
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
            // Draw original frame first
            canvas.drawBitmap(src, 0f, 0f, null)
            // Then draw a dark radial gradient overlay on top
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

        GifFilter.NONE -> canvas.drawBitmap(src, 0f, 0f, null)
    }

    return result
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
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                GifCaptureScreen(
                    onGifCaptured = { uri ->
                        Toast.makeText(this, "GIF Ready!", Toast.LENGTH_SHORT).show()

                        // Store the raw file URI - the service will copy to external cache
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

                        // Notify the keyboard service via broadcast
                        val broadcastIntent = Intent("com.uj.desh.GIF_READY").apply {
                            setPackage(packageName)
                            data = uri
                            putExtra("uri", uri.toString())
                        }
                        sendBroadcast(broadcastIntent)

                        // Trigger keyboard to reappear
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Camera permission is required")
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Camera UI
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraContent(
    onGifCaptured: (Uri) -> Unit,
    onCancel: () -> Unit
) {
    val context       = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView   = remember { 
        PreviewView(context).apply {
            // COMPATIBLE mode uses TextureView, which allows Compose modifiers like graphicsLayer(colorFilter) to work
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        } 
    }
    val scope         = rememberCoroutineScope()

    var lensFacing     by remember { mutableStateOf(CameraSelector.LENS_FACING_FRONT) }
    var isCapturing    by remember { mutableStateOf(false) }
    var isProcessing   by remember { mutableStateOf(false) }
    var capturedGifUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFilter by remember { mutableStateOf(GifFilter.NONE) }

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
            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)
        } catch (e: Exception) {
            Log.e("GifCapture", "Camera binding failed", e)
        }
    }

    // ── Compose-side color filter for LIVE preview ─────────────────────────
    // Note: Compose ColorMatrix offsets are in 0–1 range (not 0–255)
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
        else -> null  // NONE and VIGNETTE handled separately
    }

    // ── Scaffold ────────────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("GIF Creator", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Keyboard, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFFF5F5F5)
                )
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {

            // ── Camera / Preview branch ──────────────────────────────────────
            if (capturedGifUri == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(20.dp))

                    // ── Circular Camera Preview ──────────────────────────────
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .clip(CircleShape)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        // Live camera feed with filter applied via graphicsLayer
                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { colorFilter = liveColorFilter }
                        )

                        // Vignette overlay drawn as a Compose radial gradient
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
                                            radius = 370f
                                        )
                                    )
                            )
                        }

                        // Filter label badge inside circle (bottom-right)
                        if (selectedFilter != GifFilter.NONE) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = selectedFilter.label,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // ── Filter Chip Row ──────────────────────────────────────
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(GifFilter.values()) { filter ->
                            GifFilterChip(
                                filter = filter,
                                isSelected = selectedFilter == filter,
                                onSelect = { selectedFilter = filter }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // ── Bottom Controls ─────────────────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 40.dp, start = 24.dp, end = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // Camera Flip Button
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    if (lensFacing == CameraSelector.LENS_FACING_FRONT)
                                        Color(0xFF1E1E1E)
                                    else
                                        Color(0xFF00C853)
                                )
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
                                modifier = Modifier.size(26.dp).rotate(animatedFlipRotation)
                            )
                        }

                        // Capture & Send Button
                        Button(
                            onClick = {
                                if (!isCapturing && !isProcessing) {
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
                                }
                            },
                            modifier = Modifier.height(56.dp).width(160.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Send", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        // Gallery placeholder button
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E1E1E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = "Gallery",
                                tint = Color.White
                            )
                        }
                    }
                }

            } else {
                // ── GIF Preview after capture ─────────────────────────────
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(30.dp))

                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .clip(CircleShape)
                            .background(Color.Black),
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

                    Spacer(modifier = Modifier.height(10.dp))

                    // Show applied filter name
                    if (selectedFilter != GifFilter.NONE) {
                        Text(
                            text = "✨ ${selectedFilter.label} filter applied",
                            fontSize = 13.sp,
                            color = Color(0xFF757575),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { capturedGifUri = null },
                            modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF424242))
                        ) {
                            Text("Retake")
                        }

                        Button(
                            onClick = { capturedGifUri?.let { onGifCaptured(it) } },
                            modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
                        ) {
                            Icon(Icons.Default.Done, contentDescription = "Send")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send")
                        }
                    }
                }
            }

            // ── Loading overlay ────────────────────────────────────────────
            if (isProcessing || isCapturing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color(0xFF00C853))
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isCapturing) "Capturing…" else "Creating GIF…",
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Filter Chip Composable
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GifFilterChip(
    filter: GifFilter,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onSelect() }
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(filter.previewColor)
                .then(
                    if (isSelected)
                        Modifier.border(3.dp, Color(0xFF00C853), CircleShape)
                    else
                        Modifier.border(2.dp, Color.Transparent, CircleShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            when (filter) {
                GifFilter.NONE      -> Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(22.dp))
                GifFilter.GRAYSCALE -> Text("B&W", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                GifFilter.SEPIA     -> Text("SEP", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                GifFilter.WARM      -> Icon(Icons.Default.WbSunny, null, tint = Color.White, modifier = Modifier.size(22.dp))
                GifFilter.COOL      -> Icon(Icons.Default.AcUnit, null, tint = Color.White, modifier = Modifier.size(22.dp))
                GifFilter.VIGNETTE  -> Icon(Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.size(22.dp))
                GifFilter.NEGATIVE  -> Text("NEG", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = filter.label,
            fontSize = 10.sp,
            color = if (isSelected) Color(0xFF00C853) else Color(0xFF9E9E9E),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center
        )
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
        val bitmap = withContext(Dispatchers.Main) { previewView.bitmap }
        if (bitmap != null) {
            val maxWidth = 240
            val scale = maxWidth.toFloat() / bitmap.width
            val matrix = Matrix()
            matrix.postScale(scale, scale)

            // Mirror front camera frames so selfie looks natural
            if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                matrix.postScale(-1f, 1f, maxWidth / 2f, bitmap.height * scale / 2f)
            }

            var frame = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )

            // Apply selected filter to this frame
            frame = applyFilterToBitmap(frame, filter)

            bitmaps.add(frame)
        }
        delay(delayBetweenFrames)
    }

    val gifEncoderHelper = GifEncoderHelper(context)
    val gifFile = gifEncoderHelper.createGif(bitmaps)

    // Free memory
    bitmaps.forEach { it.recycle() }

    withContext(Dispatchers.Main) {
        if (gifFile != null) {
            onComplete(Uri.fromFile(gifFile))
        } else {
            Toast.makeText(context, "Failed to create GIF", Toast.LENGTH_SHORT).show()
            onComplete(null)
        }
    }
}
