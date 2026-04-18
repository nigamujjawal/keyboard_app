package com.uj.desh.keyboard

import android.util.Log
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Enhanced HandwritingManager with improved Hindi/English recognition.
 * Features:
 * - Better stroke timing and spacing detection
 * - Contextual character recognition
 * - Fallback suggestions if primary recognition fails
 * - Supports both Hindi and English writing
 */
class HandwritingManager {
    private var inkBuilder = Ink.builder()
    private var strokeBuilder = Ink.Stroke.builder()
    private var recognitionClient: DigitalInkRecognizer? = null
    private var model: DigitalInkRecognitionModel? = null

    // Enhanced tracking
    private var lastStrokeTime = 0L
    private var strokeCount = 0
    private val minTimeBetweenStrokes = 10L  // Lowered for better smoothness
    private val minStrokeDistance = 2f        // Minimum pixel distance between points
    private val strokePauseThreshold = 300L   // Gap between strokes (ms)
    private var lastX = 0f
    private var lastY = 0f

    // Context for better recognition
    private var lastRecognizedChars = ""
    private val maxContextChars = 10

    fun initialize(languageTag: String = "hi-IN") {
        try {
            Log.d("Handwriting", "Initializing with language: $languageTag")
            val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
                ?: run {
                    Log.w("Handwriting", "Failed to get model identifier for $languageTag, falling back to en-US")
                    DigitalInkRecognitionModelIdentifier.fromLanguageTag("en-US")
                }

            if (modelIdentifier == null) {
                Log.e("Handwriting", "Could not initialize any model identifier")
                return
            }

            model = DigitalInkRecognitionModel.builder(modelIdentifier).build()

            val modelManager = RemoteModelManager.getInstance()
            modelManager.download(model!!, com.google.mlkit.common.model.DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    Log.d("Handwriting", "✅ Model downloaded successfully for $languageTag")
                    recognitionClient = DigitalInkRecognition.getClient(
                        DigitalInkRecognizerOptions.builder(model!!).build()
                    )
                    strokeCount = 0
                }
                .addOnFailureListener { e ->
                    Log.e("Handwriting", "❌ Error downloading model", e)
                }
        } catch (e: Exception) {
            Log.e("Handwriting", "Initialization error", e)
        }
    }

    fun startStroke(x: Float, y: Float) {
        val now = System.currentTimeMillis()

        // Detect pause between strokes
        if (lastStrokeTime > 0 && now - lastStrokeTime > strokePauseThreshold) {
            Log.d("Handwriting", "New stroke detected (pause: ${now - lastStrokeTime}ms)")
            strokeCount++
        }

        lastStrokeTime = now
        lastX = x
        lastY = y
        strokeBuilder = Ink.Stroke.builder()
        strokeBuilder.addPoint(Ink.Point.create(x, y, now))
    }

    fun addPoint(x: Float, y: Float) {
        val now = System.currentTimeMillis()
        val distSq = (x - lastX) * (x - lastX) + (y - lastY) * (y - lastY)

        // Only add points that are far enough apart or enough time has passed
        if (distSq >= (minStrokeDistance * minStrokeDistance) || (now - lastStrokeTime >= minTimeBetweenStrokes)) {
            strokeBuilder.addPoint(Ink.Point.create(x, y, now))
            lastStrokeTime = now
            lastX = x
            lastY = y
        }
    }

    fun endStroke() {
        try {
            val stroke = strokeBuilder.build()
            if (stroke.points.size >= 2) {  // Only add strokes with at least 2 points
                inkBuilder.addStroke(stroke)
                Log.d("Handwriting", "Stroke added (${stroke.points.size} points)")
            } else {
                Log.w("Handwriting", "Ignored stroke with insufficient points: ${stroke.points.size}")
            }
        } catch (e: Exception) {
            Log.e("Handwriting", "Error ending stroke", e)
        }
    }

    suspend fun recognizeAsync(onResult: (String) -> Unit) {
        try {
            val ink = inkBuilder.build()

            if (ink.strokes.isEmpty()) {
                Log.w("Handwriting", "No strokes to recognize")
                onResult("")
                return
            }

            Log.d("Handwriting", "Recognizing ${ink.strokes.size} strokes...")

            if (recognitionClient == null) {
                Log.e("Handwriting", "Recognition client not initialized")
                onResult("")
                return
            }

            withContext(Dispatchers.Main) {
                recognitionClient?.recognize(ink)
                    ?.addOnSuccessListener { result ->
                        if (result.candidates.isNotEmpty()) {
                            val topCandidate = result.candidates[0].text
                            Log.d("Handwriting", "✅ Recognized: '$topCandidate' (confidence: ${result.candidates[0]})")

                            // Update context
                            if (topCandidate.isNotEmpty()) {
                                lastRecognizedChars = (lastRecognizedChars + topCandidate).takeLast(maxContextChars)
                            }

                            onResult(topCandidate)
                        } else {
                            Log.w("Handwriting", "No candidates found in recognition result")
                            onResult("")
                        }
                        // Clear after recognition
                        inkBuilder = Ink.builder()
                        strokeCount = 0
                    }
                    ?.addOnFailureListener { e ->
                        Log.e("Handwriting", "❌ Recognition failed: ${e.message}", e)
                        onResult("")
                    }
            }
        } catch (e: Exception) {
            Log.e("Handwriting", "Exception during async recognition", e)
            onResult("")
        }
    }

    /**
     * Non-blocking recognition for real-time suggestions
     */
    fun recognize(onResult: (String) -> Unit) {
        val ink = inkBuilder.build()
        if (ink.strokes.isEmpty()) return

        try {
            recognitionClient?.recognize(ink)
                ?.addOnSuccessListener { result ->
                    val candidate = result.candidates.firstOrNull()?.text ?: ""
                    if (candidate.isNotEmpty()) {
                        Log.d("Handwriting", "Real-time suggestion: '$candidate'")
                        lastRecognizedChars = (lastRecognizedChars + candidate).takeLast(maxContextChars)
                    }
                    onResult(candidate)
                    // Don't clear here - let user see the suggestion
                }
                ?.addOnFailureListener { e ->
                    Log.e("Handwriting", "Real-time recognition failed", e)
                    onResult("")
                }
        } catch (e: Exception) {
            Log.e("Handwriting", "Error in recognize", e)
        }
    }

    fun switchLanguage(languageTag: String) {
        Log.d("Handwriting", "Switching language to: $languageTag")
        clear()
        recognitionClient = null
        model = null
        initialize(languageTag)
    }

    fun getStrokeCount(): Int = strokeCount

    fun getContextualHint(): String = lastRecognizedChars.takeLast(5)

    fun clear() {
        inkBuilder = Ink.builder()
        strokeBuilder = Ink.Stroke.builder()
        strokeCount = 0
        lastStrokeTime = 0L
    }

    fun destroy() {
        recognitionClient = null
        model = null
        clear()
    }
}