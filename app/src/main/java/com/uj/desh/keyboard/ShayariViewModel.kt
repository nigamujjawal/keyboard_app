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
 * ViewModel for fetching Shayaris from a free API.
 */
class ShayariViewModel : ViewModel() {
    // Current fetched shayaris categorized by category name
    // Using a map to store dynamic lists for each category
    var apiShayaris = mutableStateMapOf<String, List<String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    // Map of app categories to API categories
    private val categoryMapping = mapOf(
        "Love" to "love",
        "Sad" to "sad",
        "Attitude" to "attitude",
        "Dosti" to "success" // 'friendship' is not valid, using 'success' for now
    )

    fun fetchMore(category: String) {
        val apiCategory = categoryMapping[category] ?: return
        
        viewModelScope.launch {
            isLoading = true
            try {
                // Fetch a few random ones (since the API usually returns one)
                val newItems = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    repeat(3) { // Try to get 3 new ones
                        val quote = fetchFromApi(apiCategory)
                        if (quote != null && !newItems.contains(quote)) {
                            newItems.add(quote)
                        }
                    }
                }
                
                if (newItems.isNotEmpty()) {
                    val currentList = apiShayaris[category] ?: emptyList()
                    apiShayaris[category] = (currentList + newItems).distinct()
                    Log.d("ShayariViewModel", "Fetched ${newItems.size} new shayaris for $category")
                }
            } catch (e: Exception) {
                Log.e("ShayariViewModel", "Error fetching shayaris: ${e.message}")
            } finally {
                isLoading = false
            }
        }
    }

    private fun fetchFromApi(category: String): String? {
        return try {
            val url = URL("https://hindi-quotes.vercel.app/random/$category")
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
