package com.uj.desh.keyboard

import android.util.Log
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * ViewModel for fetching Jokes from a free API.
 */
class JokesViewModel : ViewModel() {
    var apiJokes = mutableStateMapOf<String, List<String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    // We use a general jokes API and categorize them if possible, 
    // but most free APIs return random ones.
    private val categoryMapping = mapOf(
        "Teacher-Student" to "jokes",
        "Pappu" to "jokes",
        "Doctor" to "jokes",
        "Husband-Wife" to "jokes",
        "General" to "jokes"
    )

    fun fetchMore(category: String) {
        viewModelScope.launch {
            isLoading = true
            try {
                val newItems = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    repeat(3) {
                        val joke = fetchFromApi()
                        if (joke != null && !newItems.contains(joke)) {
                            newItems.add(joke)
                        }
                    }
                }
                
                if (newItems.isNotEmpty()) {
                    val currentList = apiJokes[category] ?: emptyList()
                    apiJokes[category] = (currentList + newItems).distinct()
                    Log.d("JokesViewModel", "Fetched ${newItems.size} new jokes for $category")
                }
            } catch (e: Exception) {
                Log.e("JokesViewModel", "Error fetching jokes: ${e.message}")
            } finally {
                isLoading = false
            }
        }
    }

    private fun fetchFromApi(): String? {
        return try {
            // Using 'attitude' as a fallback because 'jokes' endpoint is not active
            val url = URL("https://hindi-quotes.vercel.app/random/attitude")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                json.optString("quote")
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
