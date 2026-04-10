package com.uj.desh.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.uj.desh.keyboard.gifencoder.AnimatedGifEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class GifEncoderHelper(private val context: Context) {

    suspend fun createGif(bitmaps: List<Bitmap>, delayMs: Int = 100): File? = withContext(Dispatchers.IO) {
        if (bitmaps.isEmpty()) return@withContext null

        val outputDir = File(context.cacheDir, "gifs").apply { if (!exists()) mkdirs() }
        val outputFile = File(outputDir, "capture_${System.currentTimeMillis()}.gif")

        try {
            val fos = FileOutputStream(outputFile)
            val encoder = AnimatedGifEncoder()
            encoder.start(fos)
            encoder.setDelay(delayMs)
            encoder.setRepeat(0) // 0 for infinite loop
            encoder.setQuality(10) // Better quality

            bitmaps.forEach { bitmap ->
                encoder.addFrame(bitmap)
            }

            encoder.finish()
            fos.close()

            if (outputFile.exists() && outputFile.length() > 0) {
                Log.d("GifEncoder", "GIF created successfully: ${outputFile.length()} bytes")
                outputFile
            } else {
                Log.e("GifEncoder", "GIF creation failed or file is empty")
                null
            }
        } catch (e: Exception) {
            Log.e("GifEncoder", "Error creating GIF: ${e.message}", e)
            null
        }
    }

    fun cleanupOldGifs() {
        val outputDir = File(context.cacheDir, "gifs")
        if (outputDir.exists()) {
            outputDir.listFiles()?.forEach { it.delete() }
        }
    }
}
