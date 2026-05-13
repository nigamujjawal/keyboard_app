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
    
    // Available designs for the user to choose from
    val designs = listOf(
        StickerDesign("Classic", 0xFF2D2D2D.toInt(), 0x30000000, Typeface.create("cursive", Typeface.BOLD_ITALIC), "Cursive"),
        StickerDesign("Neon Blue", 0xFF00E5FF.toInt(), 0xFF00B8D4.toInt().withAlpha(0.5f), Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD), "Neon"),
        StickerDesign("Pink Glow", 0xFFFF4081.toInt(), 0xFFF50057.toInt().withAlpha(0.5f), Typeface.create("serif", Typeface.BOLD_ITALIC), "Elegant"),
        StickerDesign("Gold", 0xFFFFD700.toInt(), 0xFFDAA520.toInt().withAlpha(0.5f), Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD), "Premium"),
        StickerDesign("Vibrant Green", 0xFF00C853.toInt(), 0xFF1B5E20.toInt().withAlpha(0.5f), Typeface.create("monospace", Typeface.BOLD), "Modern"),
        StickerDesign("Sunset", 0xFFFF6E40.toInt(), 0xFFDD2C00.toInt().withAlpha(0.5f), Typeface.create("cursive", Typeface.BOLD), "Sunset")
    )
    
    var selectedDesign by mutableStateOf(designs[0])

    data class StickerDesign(
        val id: String,
        val textColor: Int,
        val shadowColor: Int,
        val typeface: Typeface,
        val label: String,
        val shadowRadius: Float = 4f
    )

    /**
     * Creates a transparent text sticker using pure Android Canvas.
     */
    fun createTextSticker(context: Context, onComplete: (Uri) -> Unit) {
        val text = inputText.ifEmpty { "Type something" }
        val handler = Handler(Looper.getMainLooper())
        val design = selectedDesign

        Thread {
            try {
                // Measure text first to determine sticker size
                val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 64f
                    typeface = design.typeface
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

                // Draw text shadow layer
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.shadowColor
                    this.textSize = textSize
                    typeface = design.typeface
                    textAlign = Paint.Align.CENTER
                }

                // Draw main text layer
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = design.textColor
                    this.textSize = textSize
                    typeface = design.typeface
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(design.shadowRadius, 1f, 1f, design.shadowColor)
                }

                val startY = padding + textPaint.textSize * 0.8f
                val centerX = bmpWidth / 2f

                for ((i, line) in lines.withIndex()) {
                    val y = startY + i * lineHeight
                    canvas.drawText(line, centerX + 1f, y + 1f, shadowPaint)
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
    
    private fun Int.withAlpha(alpha: Float): Int {
        val a = (alpha * 255).toInt().coerceIn(0, 255)
        return (this and 0x00FFFFFF) or (a shl 24)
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
