package com.uj.desh.keyboard

import android.util.Log
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink

/**
 * Manages handwriting recognition using Google ML Kit Digital Ink.
 */
class HandwritingManager {
    private var inkBuilder = Ink.builder()
    private var strokeBuilder = Ink.Stroke.builder()
    private var recognitionClient: DigitalInkRecognizer? = null
    private var model: DigitalInkRecognitionModel? = null

    fun initialize(languageTag: String = "hi-IN") {
        try {
            val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
                ?: return
            model = DigitalInkRecognitionModel.builder(modelIdentifier).build()
            
            val modelManager = RemoteModelManager.getInstance()
            modelManager.download(model!!, com.google.mlkit.common.model.DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    Log.d("Handwriting", "Model downloaded successfully")
                    recognitionClient = DigitalInkRecognition.getClient(
                        DigitalInkRecognizerOptions.builder(model!!).build()
                    )
                }
                .addOnFailureListener { e ->
                    Log.e("Handwriting", "Error downloading model", e)
                }
        } catch (e: Exception) {
            Log.e("Handwriting", "Initialization error", e)
        }
    }

    fun startStroke(x: Float, y: Float) {
        strokeBuilder = Ink.Stroke.builder()
        strokeBuilder.addPoint(Ink.Point.create(x, y, System.currentTimeMillis()))
    }

    fun addPoint(x: Float, y: Float) {
        strokeBuilder.addPoint(Ink.Point.create(x, y, System.currentTimeMillis()))
    }

    fun endStroke() {
        inkBuilder.addStroke(strokeBuilder.build())
    }

    fun recognize(onResult: (String) -> Unit) {
        val ink = inkBuilder.build()
        if (ink.strokes.isEmpty()) return

        recognitionClient?.recognize(ink)
            ?.addOnSuccessListener { result ->
                val candidate = result.candidates.firstOrNull()?.text ?: ""
                onResult(candidate)
                // Clear after recognition
                inkBuilder = Ink.builder()
            }
            ?.addOnFailureListener { e ->
                Log.e("Handwriting", "Recognition failed", e)
            }
    }

    fun clear() {
        inkBuilder = Ink.builder()
        strokeBuilder = Ink.Stroke.builder()
    }
}
