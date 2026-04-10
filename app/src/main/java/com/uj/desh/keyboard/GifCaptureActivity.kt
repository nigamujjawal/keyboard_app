package com.uj.desh.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.*
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class GifCaptureActivity : ComponentActivity() {

    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null
    private val gifEncoderHelper by lazy { GifEncoderHelper(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()

        setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                GifCaptureScreen(
        onGifCaptured = { uri ->
            Toast.makeText(this, "GIF Ready!", Toast.LENGTH_SHORT).show()
            
            // Persist the GIF URI so keyboard can pick it up even if process restarted
            val prefs = getSharedPreferences("gif_prefs", Context.MODE_PRIVATE)
            prefs.edit().apply {
                putBoolean("has_new_gif", true)
                putString("latest_gif_uri", uri.toString())
                apply()
            }
            
            SharedState.pendingGifUri = uri
            SharedState.isNewGifAvailable = true
            
            val broadcastIntent = Intent("com.uj.desh.GIF_READY").apply {
                setPackage(packageName)
                data = uri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra("uri", uri.toString())
            }
            sendBroadcast(broadcastIntent)
            
            // Tell the keyboard service to show itself immediately
            // This brings the keyboard back without user needing to tap the input field
            DeshKeyboardService.instance?.requestShowSelf(0)
            
            finish()
        },
                    onCancel = {
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}

@Composable
fun GifCaptureScreen(
    onGifCaptured: (Uri) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasCameraPermission) {
        CameraContent(onGifCaptured, onCancel)
    } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Camera permission is required")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraContent(
    onGifCaptured: (Uri) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_FRONT) }
    var isCapturing by remember { mutableStateOf(false) }
    var capturedGifUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Camera flip animation
    var flipRotation by remember { mutableStateOf(0f) }
    val animatedFlipRotation by animateFloatAsState(
        targetValue = flipRotation,
        animationSpec = tween(durationMillis = 300),
        label = "flipRotation"
    )

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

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
            Log.e("GifCapture", "Binding failed", e)
        }
    }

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
            if (capturedGifUri == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(30.dp))

                    // Circular Camera Preview
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .clip(CircleShape)
                            .background(Color.LightGray),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    // Filter/Avatar List (Placeholders for now)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterIcon(Icons.Default.Person, Color(0xFFB0BEC5), isSelected = true)
                        FilterIcon(Icons.Default.AcUnit, Color.Black)
                        FilterIcon(Icons.Default.Cloud, Color.White)
                        FilterIcon(Icons.Default.WbSunny, Color(0xFFFFF176))
                        FilterIcon(Icons.Default.Park, Color(0xFF81C784))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Bottom Controls
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 40.dp, start = 24.dp, end = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Camera Flip Button
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (lensFacing == CameraSelector.LENS_FACING_FRONT)
                                        Color(0xFF1E1E1E)
                                    else
                                        Color(0xFF00C853)
                                )
                                .clickable(
                                    enabled = !isCapturing && !isProcessing
                                ) {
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
                                modifier = Modifier
                                    .size(26.dp)
                                    .rotate(animatedFlipRotation)
                            )
                        }

                        // Send Button (Action Button)
                        Button(
                            onClick = {
                                if (!isCapturing && !isProcessing) {
                                    isCapturing = true
                                    scope.launch {
                                        captureFramesAndCreateGif(context, previewView, lensFacing) { uri ->
                                            capturedGifUri = uri
                                            isCapturing = false
                                            isProcessing = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.height(55.dp).width(160.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Send", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        // Image/Gallery Icon
                        Box(
                            modifier = Modifier.size(50.dp).background(Color(0xFFE0E0E0), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Image, contentDescription = "Gallery", tint = Color.Gray)
                        }
                    }
                }
            } else {
                // Preview Section (when GIF is ready)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(30.dp))
                    Box(
                        modifier = Modifier.size(280.dp).clip(CircleShape).background(Color.Black),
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

                    Spacer(modifier = Modifier.height(40.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { capturedGifUri = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                        ) {
                            Text("Retake")
                        }

                        Button(
                            onClick = { capturedGifUri?.let { onGifCaptured(it) } },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
                        ) {
                            Icon(Icons.Default.Done, contentDescription = "Send")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send")
                        }
                    }
                }
            }

            if (isProcessing || isCapturing) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(if (isCapturing) "Capturing..." else "Creating GIF...", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun FilterIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, bgColor: Color, isSelected: Boolean = false) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .then(if (isSelected) Modifier.background(Color(0xFFE0F7FA)) else Modifier)
            .padding(4.dp)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (bgColor == Color.White) Color.Blue else Color.White)
    }
}

suspend fun captureFramesAndCreateGif(
    context: Context,
    previewView: PreviewView,
    lensFacing: Int,
    onComplete: (Uri?) -> Unit
) = withContext(Dispatchers.IO) {
    val bitmaps = mutableListOf<Bitmap>()
    val frameCount = 12
    val delayBetweenFrames = 100L // ms

    // Capture frames from PreviewView
    for (i in 0 until frameCount) {
        val bitmap = withContext(Dispatchers.Main) {
            previewView.bitmap
        }
        if (bitmap != null) {
            // Resize bitmap to max width 240 (Standard Tiny GIF size for better compatibility)
            val maxWidth = 240
            val scale = maxWidth.toFloat() / bitmap.width
            val matrix = Matrix()
            matrix.postScale(scale, scale)
            
            // Handle front camera mirroring
            if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                matrix.postScale(-1f, 1f, maxWidth / 2f, bitmap.height * scale / 2f)
            }

            val resizedBitmap = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )
            bitmaps.add(resizedBitmap)
        }
        delay(delayBetweenFrames)
    }

    val gifEncoderHelper = GifEncoderHelper(context)
    val gifFile = gifEncoderHelper.createGif(bitmaps)
    
    // Recyle bitmaps to free memory
    bitmaps.forEach { it.recycle() }

    withContext(Dispatchers.Main) {
        if (gifFile != null) {
            // No need for FileProvider yet, pass the file URI for internal app sharing
            onComplete(Uri.fromFile(gifFile))
        } else {
            Toast.makeText(context, "Failed to create GIF", Toast.LENGTH_SHORT).show()
            onComplete(null)
        }
    }
}
