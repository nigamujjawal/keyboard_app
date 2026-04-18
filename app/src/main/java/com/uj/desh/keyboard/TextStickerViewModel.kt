package com.uj.desh.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import java.io.File
import java.io.FileOutputStream

/**
 * ViewModel for creating transparent text stickers.
 * Creates WebP images with transparent background and styled text.
 * The text is rendered in italic/handwritten style matching the user's screenshots.
 */
class TextStickerViewModel : ViewModel() {
    var inputText by mutableStateOf("")
    var isVisible by mutableStateOf(false)

    /**
     * Creates a transparent text sticker using pure Android Canvas.
     * - Background: Fully transparent
     * - Text: Italic, dark color with slight shadow
     * - Size: Auto-scaled to fit text, max 512px
     */
    fun createTextSticker(context: Context, onComplete: (Uri) -> Unit) {
        val text = inputText.ifEmpty { "Type something" }
        val handler = Handler(Looper.getMainLooper())

        Thread {
            try {
                // Measure text first to determine sticker size
                val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 64f
                    typeface = Typeface.create("cursive", Typeface.BOLD_ITALIC)
                }

                val maxWidth = 480f
                val padding = 40f
                val lines = wrapText(text, measurePaint, maxWidth - padding * 2)

                // Auto-scale text size
                var textSize = 64f
                measurePaint.textSize = textSize
                while (lines.size == 1 && measurePaint.measureText(text) > maxWidth - padding * 2 && textSize > 24f) {
                    textSize -= 2f
                    measurePaint.textSize = textSize
                }

                val lineHeight = measurePaint.fontSpacing
                val totalTextHeight = lineHeight * lines.size

                // Calculate bitmap dimensions
                val bmpWidth = 512
                val bmpHeight = (totalTextHeight + padding * 2 + 20).toInt().coerceIn(120, 512)

                val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                // Background is transparent (default for ARGB_8888)

                // Draw text shadow
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x30000000 // very light shadow
                    this.textSize = textSize
                    typeface = Typeface.create("cursive", Typeface.BOLD_ITALIC)
                    textAlign = Paint.Align.CENTER
                }

                // Draw main text
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF2D2D2D.toInt() // dark charcoal
                    this.textSize = textSize
                    typeface = Typeface.create("cursive", Typeface.BOLD_ITALIC)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(3f, 1f, 1f, 0x20000000)
                }

                val startY = padding + textPaint.textSize * 0.8f
                val centerX = bmpWidth / 2f

                for ((i, line) in lines.withIndex()) {
                    val y = startY + i * lineHeight
                    canvas.drawText(line, centerX + 2f, y + 2f, shadowPaint)
                    canvas.drawText(line, centerX, y, textPaint)
                }

                // Save as PNG with transparency — PNG is universally accepted by messaging apps
                val stickersDir = File(
                    context.externalCacheDir ?: context.cacheDir,
                    "shared_media"
                ).apply { mkdirs() }
                val file = File(stickersDir, "text_sticker_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bitmap.recycle()

                val uri = FileProvider.getUriForFile(context, "com.uj.desh.fileprovider", file)
                Log.d("TextStickerVM", "✅ Transparent PNG sticker created: $uri (${file.length()} bytes)")

                handler.post {
                    inputText = "" // Reset for next sticker
                    onComplete(uri)
                }

            } catch (e: Exception) {
                Log.e("TextStickerVM", "❌ Sticker creation failed: ${e.message}", e)
            }
        }.start()
    }

    /** Wrap text into multiple lines that fit within maxWidth */
    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""
        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(testLine) <= maxWidth) {
                currentLine = testLine
            } else {
                if (currentLine.isNotEmpty()) lines.add(currentLine)
                currentLine = word
            }
        }
        if (currentLine.isNotEmpty()) lines.add(currentLine)
        return if (lines.isEmpty()) listOf(text) else lines
    }
}
