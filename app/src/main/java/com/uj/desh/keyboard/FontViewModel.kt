package com.uj.desh.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

enum class FontStyle(val label: String, val example: String) {
    NORMAL("Normal", "Abc"),
    BOLD("Bold", "𝐀𝐛𝐜"),
    ITALIC("Italic", "𝐴𝑏𝑐"),
    BOLD_ITALIC("B-Italic", "𝑨𝒃𝒄"),
    SCRIPT("Script", "𝒜𝒷𝒸"),
    DOUBLE_STRUCK("DS", "𝔸𝕓𝕔"),
    FRAKTUR("Fraktur", "𝔄𝔟𝔠"),
    MONOSPACE("Mono", "𝙰𝚋𝚌")
}

class FontViewModel : ViewModel() {
    var selectedFont by mutableStateOf(FontStyle.NORMAL)
    var isFontStripVisible by mutableStateOf(false)
    private val fontCache = mutableMapOf<Pair<String, FontStyle>, String>()

    fun toggleFontStrip() {
        isFontStripVisible = !isFontStripVisible
    }

    fun applyFont(text: String): String {
        if (selectedFont == FontStyle.NORMAL) return text
        val cacheKey = text to selectedFont
        return fontCache.getOrPut(cacheKey) {
            val sb = StringBuilder()
            var i = 0
            while (i < text.length) {
                val codePoint = text.codePointAt(i)
                val charCount = Character.charCount(codePoint)
                
                if (charCount == 1) {
                    sb.append(transformChar(text[i], selectedFont))
                } else {
                    sb.append(text.substring(i, i + charCount))
                }
                i += charCount
            }
            sb.toString()
        }
    }


    private fun transformChar(char: Char, style: FontStyle): String {
        val code = char.toInt()
        
        // Basic mapping logic for Mathematical Alphanumeric Symbols (U+1D400...)
        // This is a simplified version. For a production app, we'd use a more comprehensive map.
        
        return when (style) {
            FontStyle.BOLD -> mapBold(char)
            FontStyle.ITALIC -> mapItalic(char)
            FontStyle.BOLD_ITALIC -> mapBoldItalic(char)
            FontStyle.SCRIPT -> mapScript(char)
            FontStyle.DOUBLE_STRUCK -> mapDoubleStruck(char)
            FontStyle.FRAKTUR -> mapFraktur(char)
            FontStyle.MONOSPACE -> mapMonospace(char)
            else -> char.toString()
        }
    }

    private fun mapBold(c: Char): String {
        return when {
            c in 'A'..'Z' -> String(Character.toChars(0x1D400 + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D41A + (c - 'a')))
            c in '0'..'9' -> String(Character.toChars(0x1D7CE + (c - '0')))
            else -> c.toString()
        }
    }

    private fun mapItalic(c: Char): String {
        return when {
            c == 'h' -> "ℎ" // Special case in Unicode
            c in 'A'..'Z' -> String(Character.toChars(0x1D434 + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D44E + (c - 'a')))
            else -> c.toString()
        }
    }

    private fun mapBoldItalic(c: Char): String {
        return when {
            c in 'A'..'Z' -> String(Character.toChars(0x1D468 + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D482 + (c - 'a')))
            else -> c.toString()
        }
    }

    private fun mapScript(c: Char): String {
        // Many script letters are in BMP instead of Plane 1
        val scriptGaps = mapOf(
            'B' to 0x212C, 'E' to 0x2130, 'F' to 0x2131, 'H' to 0x210B, 'I' to 0x2110,
            'L' to 0x2112, 'M' to 0x2133, 'R' to 0x211B, 'e' to 0x212F, 'g' to 0x210A, 'o' to 0x2134
        )
        if (scriptGaps.containsKey(c)) return scriptGaps[c]!!.toChar().toString()
        
        return when {
            c in 'A'..'Z' -> String(Character.toChars(0x1D49C + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D4B6 + (c - 'a')))
            else -> c.toString()
        }
    }

    private fun mapDoubleStruck(c: Char): String {
        val gaps = mapOf(
            'C' to 0x2102, 'H' to 0x210D, 'N' to 0x2115, 'P' to 0x2119, 'Q' to 0x211A,
            'R' to 0x211D, 'Z' to 0x2124
        )
        if (gaps.containsKey(c)) return gaps[c]!!.toChar().toString()
        
        return when {
            c in 'A'..'Z' -> String(Character.toChars(0x1D538 + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D552 + (c - 'a')))
            c in '0'..'9' -> String(Character.toChars(0x1D7D8 + (c - '0')))
            else -> c.toString()
        }
    }

    private fun mapFraktur(c: Char): String {
        val gaps = mapOf('C' to 0x212D, 'H' to 0x210C, 'I' to 0x2111, 'R' to 0x211C, 'Z' to 0x2128)
        if (gaps.containsKey(c)) return gaps[c]!!.toChar().toString()
        
        return when {
            c in 'A'..'Z' -> String(Character.toChars(0x1D504 + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D51E + (c - 'a')))
            else -> c.toString()
        }
    }

    private fun mapMonospace(c: Char): String {
        return when {
            c in 'A'..'Z' -> String(Character.toChars(0x1D670 + (c - 'A')))
            c in 'a'..'z' -> String(Character.toChars(0x1D68A + (c - 'a')))
            c in '0'..'9' -> String(Character.toChars(0x1D7F6 + (c - '0')))
            else -> c.toString()
        }
    }
}
