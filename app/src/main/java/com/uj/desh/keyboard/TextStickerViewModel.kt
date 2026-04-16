package com.uj.desh.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import java.io.File
import java.io.FileOutputStream

class TextStickerViewModel : ViewModel() {
    var inputText by mutableStateOf("")
    var isVisible by mutableStateOf(false)
    
    // Style properties using Compose Color
    var textColor by mutableStateOf(Color.White)
    var outlineColor by mutableStateOf(Color.Black)
    
    enum class StickerStyle(val label: String, val primaryColor: Long, val secondaryColor: Long) {
        CLASSIC("Classic", 0xFFFFFFFF, 0xFF000000),
        NEON("Neon", 0xFF00FFFF, 0xFF0000FF),
        COMIC("Comic", 0xFFFFFF00, 0xFFFF0000),
        PINK("Pink", 0xFFFFC0CB, 0xFFFF1493)
    }

    /**
     * Creates a text sticker using pure Android Canvas drawing.
     * This approach is 100% reliable in keyboard services (no window attachment needed).
     */
    fun createTextSticker(context: Context, style: StickerStyle = StickerStyle.CLASSIC, onComplete: (Uri) -> Unit) {
        val text = inputText.ifEmpty { "Sticker" }
        val handler = Handler(Looper.getMainLooper())

        Thread {
            try {
                val size = 512
                val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)

                val primaryInt = style.primaryColor.toInt()
                val secondaryInt = style.secondaryColor.toInt()

                // 1. Draw rounded rectangle background with gradient
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, size.toFloat(),
                        primaryInt, secondaryInt,
                        Shader.TileMode.CLAMP
                    )
                }
                val margin = 20f
                val cornerRadius = 48f
                val bgRect = RectF(margin, margin, size - margin, size - margin)
                canvas.drawRoundRect(bgRect, cornerRadius, cornerRadius, bgPaint)

                // 2. Draw border
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x66FFFFFF // semi-transparent white
                    strokeWidth = 6f
                    this.style = Paint.Style.STROKE
                }
                canvas.drawRoundRect(bgRect, cornerRadius, cornerRadius, borderPaint)

                // 3. Draw shadow behind text
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x80000000.toInt() // semi-transparent black
                    textSize = calculateTextSize(text, size - 120f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(8f, 4f, 4f, 0x80000000.toInt())
                }

                // 4. Draw main text (white, centered)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    textSize = calculateTextSize(text, size - 120f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(4f, 2f, 2f, 0x40000000)
                }

                // Calculate text position (centered vertically)
                val textBounds = android.graphics.Rect()
                textPaint.getTextBounds(text, 0, text.length, textBounds)
                
                // Handle multi-line text
                val maxWidth = size - 100f
                val lines = wrapText(text, textPaint, maxWidth)
                val lineHeight = textPaint.fontSpacing
                val totalTextHeight = lineHeight * lines.size
                val startY = (size - totalTextHeight) / 2f + textPaint.textSize * 0.35f

                for ((i, line) in lines.withIndex()) {
                    val y = startY + i * lineHeight
                    canvas.drawText(line, size / 2f, y, shadowPaint)
                    canvas.drawText(line, size / 2f, y, textPaint)
                }

                // 5. Save as WebP
                val stickersDir = File(context.filesDir, "stickers").apply { mkdirs() }
                val file = File(stickersDir, "text_sticker_${System.currentTimeMillis()}.webp")
                FileOutputStream(file).use { out ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 95, out)
                    } else {
                        @Suppress("DEPRECATION")
                        bitmap.compress(Bitmap.CompressFormat.WEBP, 95, out)
                    }
                }
                bitmap.recycle()

                val uri = FileProvider.getUriForFile(context, "com.uj.desh.fileprovider", file)
                Log.d("TextStickerVM", "✅ Sticker created: $uri (${file.length()} bytes)")

                handler.post { onComplete(uri) }

            } catch (e: Exception) {
                Log.e("TextStickerVM", "❌ Sticker creation failed: ${e.message}", e)
            }
        }.start()
    }

    /** Auto-scale text size to fit within maxWidth */
    private fun calculateTextSize(text: String, maxWidth: Float): Float {
        val paint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        var textSize = 72f
        paint.textSize = textSize
        while (paint.measureText(text) > maxWidth && textSize > 20f) {
            textSize -= 2f
            paint.textSize = textSize
        }
        return textSize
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
