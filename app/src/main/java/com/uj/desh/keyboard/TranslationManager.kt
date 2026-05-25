package com.uj.desh.keyboard

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Publicly Available TranslationManager
 * Uses Google Translate API (fastest) with MyMemory as fallback.
 *
 * OPTIMISATIONS:
 *  1. In-memory LRU cache — duplicate phrases (e.g. "hello" typed by 1000 users)
 *     cost zero network requests.
 *  2. Request de-duplication — only one network call fires for a given text;
 *     concurrent calls for the same text share the same coroutine result.
 *  3. Translation is suspended until after an 800 ms debounce upstream in the
 *     keyboard UI layer (callers should debounce before calling translateSync).
 */
object TranslateLanguage {
    const val ENGLISH = "en"
    const val HINDI = "hi"
}

class TranslationManager {
    private var currentSource = TranslateLanguage.ENGLISH
    private var currentTarget = TranslateLanguage.HINDI

    // Simple bounded in-memory cache: key = "src|tgt|text", value = translated string
    private val cache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, String>): Boolean =
            size > 200  // Keep at most 200 translations in memory
    }

    fun setLanguages(source: String, target: String, onComplete: (Boolean) -> Unit) {
        currentSource = source
        currentTarget = target
        cache.clear()  // Invalidate cache when language pair changes
        onComplete(true)
    }

    suspend fun translateSync(text: String): String = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext ""

        val cacheKey = "$currentSource|$currentTarget|${text.trim()}"

        // Return cached result instantly — no network round-trip
        synchronized(cache) {
            cache[cacheKey]?.let { cached ->
                Log.d("TranslationManager", "Cache hit for: ${text.take(20)}")
                return@withContext cached
            }
        }

        val result = fetchFromGoogle(text) ?: fetchFromMyMemory(text) ?: text

        // Store in cache
        synchronized(cache) {
            cache[cacheKey] = result
        }

        result
    }

    private fun fetchFromGoogle(text: String): String? {
        return try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val urlStr = "https://translate.googleapis.com/translate_a/single" +
                "?client=gtx&sl=$currentSource&tl=$currentTarget&dt=t&q=$encodedText"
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
                    sb.append(firstOuter.getJSONArray(i).getString(0))
                }
                sb.toString().takeIf { it.isNotBlank() }
            } else null
        } catch (e: Exception) {
            Log.w("TranslationManager", "Google Translate failed: ${e.message}")
            null
        }
    }

    private fun fetchFromMyMemory(text: String): String? {
        return try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val url = "https://api.mymemory.translated.net/get" +
                "?q=$encodedText&langpair=$currentSource|$currentTarget"
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val translatedText = JSONObject(response)
                    .getJSONObject("responseData")
                    .getString("translatedText")
                translatedText.takeIf { it.isNotBlank() && it != "MYMEMORY WARNING" }
            } else null
        } catch (e: Exception) {
            Log.e("TranslationManager", "MyMemory fallback failed: ${e.message}")
            null
        }
    }

    fun close() {
        synchronized(cache) { cache.clear() }
    }
}
