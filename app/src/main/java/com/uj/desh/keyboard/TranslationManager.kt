package com.uj.desh.keyboard

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Publicly Available TranslationManager
 * Uses Google Translate API (fastest, most reliable) with MyMemory as fallback.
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
            val urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$currentSource&tl=$currentTarget&dt=t&q=$encodedText"
            val connection = URL(urlStr).openConnection() as HttpURLConnection
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(response)
                val firstOuter = jsonArray.getJSONArray(0)
                val sb = StringBuilder()
                for (i in 0 until firstOuter.length()) {
                    val inner = firstOuter.getJSONArray(i)
                    sb.append(inner.getString(0))
                }
                return@withContext sb.toString()
            }
        } catch (e: Exception) {
            Log.w("TranslationManager", "Google Translate API failed, trying MyMemory fallback: ${e.message}")
        }
        
        // Fallback to MyMemory API
        try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val url = "https://api.mymemory.translated.net/get?q=$encodedText&langpair=$currentSource|$currentTarget"
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                val responseData = json.getJSONObject("responseData")
                return@withContext responseData.getString("translatedText")
            }
        } catch (e: Exception) {
            Log.e("TranslationManager", "All translation options failed: ${e.message}")
        }
        return@withContext text // Return original text on complete failure
    }
    
    fun close() {}
}
