package com.uj.desh.keyboard

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

/**
 * Publicly Available TranslationManager (No external libraries needed)
 * Uses MyMemory API for translation (More reliable than undocumented Google GTranslate web API)
 */
object TranslateLanguage {
    const val ENGLISH = "en"
    const val HINDI = "hi"
} 

class TranslationManager {
    private var currentSource = TranslateLanguage.ENGLISH
    private var currentTarget = TranslateLanguage.HINDI

    fun setLanguages(source: String, target: String, onComplete: (Boolean) -> Unit) {
        currentSource = source
        currentTarget = target
        onComplete(true)
    }

    suspend fun translateSync(text: String): String = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext ""
        try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            // MyMemory API: Free, public, no keys required for simple usage
            val url = "https://api.mymemory.translated.net/get?q=$encodedText&langpair=$currentSource|$currentTarget"
            
            val response = URL(url).openStream().bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            val responseData = json.getJSONObject("responseData")
            responseData.getString("translatedText")
        } catch (e: Exception) {
            Log.e("TranslationManager", "Error: ${e.message}")
            // Fallback: If network fails, or we are blocked, return a marker
            "Error: ${e.localizedMessage}"
        }
    }
    fun close() {}
}
