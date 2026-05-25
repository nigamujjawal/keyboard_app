package com.uj.desh.keyboard

import android.util.Log
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * ViewModel for fetching Shayaris.
 *
 * OPTIMISATIONS vs original:
 *  1. Local offline fallback — users on slow/no network see content immediately.
 *  2. Per-category Job tracking — cancels stale requests before firing a new one
 *     so rapid tab-switching never stacks duplicate API calls.
 *  3. Error-resilient — on network failure the offline list stays visible.
 */
class ShayariViewModel : ViewModel() {

    var apiShayaris = mutableStateMapOf<String, List<String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    private val activeJobs = mutableMapOf<String, Job>()

    private val categoryMapping = mapOf(
        "Love"     to "love",
        "Sad"      to "sad",
        "Attitude" to "attitude",
        "Dosti"    to "success"
    )

    // Offline fallback shayaris — shown instantly with zero network
    private val offlineFallback = mapOf(
        "Love" to listOf(
            "Mohabbat mein kho jaana hi mohabbat hai,\nJo khud ko bhool jaye woh sacchi chahat hai.",
            "Teri aankhon mein jo sapne hain,\nWoh sapne mere dil ki jaan hain.",
            "Pyaar ek ehsaas hai jo alfaazon mein nahi,\nMagr dil ki zubaan pe hamesha rehta hai."
        ),
        "Sad" to listOf(
            "Dard bhi ajeeb hota hai,\nJab apna hi begana hota hai.",
            "Aankhein nami hain meri, dil bhi udaas hai,\nZindagi ek bojhal safar ban gayi aaj.",
            "Woh jo chale gaye, yaadein chhod gaye,\nHar saans mein unki khushbu chhod gaye."
        ),
        "Attitude" to listOf(
            "Jhukta woh hai jiske iraade kamzor hain,\nMain woh hoon jiske sapne aasman se bhi upar hain.",
            "Meri chaal dekh, meri misaal dekh,\nZindagi ne mujhe tod ke phir sambhal diya.",
            "Log bade hain, hum bhi kisi se kam nahi,\nBas andaaz alag hai, manzil wahi hai."
        ),
        "Dosti" to listOf(
            "Dost woh nahi jo har waqt saath ho,\nDost woh hai jo zaroorat par yaad aaye.",
            "Teri dosti meri zindagi ki roshan raah hai,\nTu hai toh har mushkil ek aadat lagti hai.",
            "Yaarana woh nahi jo sirf khushiyon mein rahe,\nYaarana woh hai jo toote dil ko sambhale."
        )
    )

    fun fetchMore(category: String) {
        val apiCategory = categoryMapping[category] ?: return

        // Cancel stale in-flight request for this category
        activeJobs[category]?.cancel()

        // Seed offline content immediately if list is empty
        if (apiShayaris[category].isNullOrEmpty()) {
            apiShayaris[category] = offlineFallback[category] ?: emptyList()
        }

        activeJobs[category] = viewModelScope.launch {
            isLoading = true
            try {
                val newItems = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    repeat(3) {
                        if (!isActive) return@repeat
                        val quote = fetchFromApi(apiCategory)
                        if (quote != null && quote.isNotBlank() && !newItems.contains(quote)) {
                            newItems.add(quote)
                        }
                    }
                }
                if (newItems.isNotEmpty()) {
                    val current = apiShayaris[category] ?: emptyList()
                    apiShayaris[category] = (current + newItems).distinct()
                    Log.d("ShayariViewModel", "Fetched ${newItems.size} new shayaris for $category")
                }
            } catch (e: Exception) {
                Log.e("ShayariViewModel", "Error fetching shayaris: ${e.message}")
                // Offline list stays visible — no blank screen on error
            } finally {
                isLoading = false
                activeJobs.remove(category)
            }
        }
    }

    private fun fetchFromApi(category: String): String? {
        return try {
            val url = URL("https://hindi-quotes.vercel.app/random/$category")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                JSONObject(response).optString("quote").takeIf { it.isNotBlank() }
            } else null
        } catch (e: Exception) {
            null
        }
    }

    override fun onCleared() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        super.onCleared()
    }
}
