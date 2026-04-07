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
import java.net.URLEncoder

/**
 * ViewModel for Sticker functionality using Stipop REST API.
 */
class StickerViewModel : ViewModel() {
    // Tenor API Key - Using a demo key
    private val API_KEY = "LIVDSRZULELA"

    var stickerUrls = mutableStateListOf<Pair<String, String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    var searchQuery by mutableStateOf("")

    init {
        fetchTrendingStickers()
    }

    fun searchStickers(query: String) {
        searchQuery = query
        if (query.isEmpty()) {
            fetchTrendingStickers()
        } else {
            val endpoint = "search?q=${URLEncoder.encode(query, "UTF-8")}&key=$API_KEY&limit=30&search_filter=sticker&media_filter=minimal"
            fetchTenorData(endpoint)
        }
    }

    fun fetchTrendingStickers() {
        searchQuery = ""
        // Use an empty search with search_filter as a more reliable "trending" for stickers
        val endpoint = "search?q=&key=$API_KEY&limit=30&search_filter=sticker&media_filter=minimal"
        fetchTenorData(endpoint)
    }

    private fun fetchTenorData(endpoint: String) {
        viewModelScope.launch {
            isLoading = true
            try {
                val response = withContext(Dispatchers.IO) {
                    val url = URL("https://api.tenor.com/v1/$endpoint")
                    Log.d("StickerViewModel", "Fetching from Tenor: $url")
                    
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    
                    val responseCode = connection.responseCode
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        connection.inputStream.bufferedReader().readText()
                    } else {
                        val errorText = try { connection.errorStream?.bufferedReader()?.readText() } catch(e:Exception){ null }
                        Log.e("StickerViewModel", "Tenor API Error: $responseCode. Error body: $errorText")
                        null
                    }
                }

                if (response != null) {
                    val json = JSONObject(response)
                    val results = json.optJSONArray("results")
                    if (results != null && results.length() > 0) {
                        val newStickers = mutableListOf<Pair<String, String>>()
                        for (i in 0 until results.length()) {
                            val obj = results.getJSONObject(i)
                            val media = obj.optJSONArray("media")
                            if (media != null && media.length() > 0) {
                                val formatObj = media.getJSONObject(0)
                                // For stickers, 'tinygif' or 'tinymedium' usually has the transparent version
                                val url = if (formatObj.has("tinygif")) {
                                    formatObj.getJSONObject("tinygif").getString("url")
                                } else if (formatObj.has("gif")) {
                                    formatObj.getJSONObject("gif").getString("url")
                                } else ""
                                
                                val desc = obj.optString("content_description", "Sticker")
                                if (url.isNotEmpty()) {
                                    newStickers.add(url to desc)
                                }
                            }
                        }
                        stickerUrls.clear()
                        stickerUrls.addAll(newStickers)
                        Log.d("StickerViewModel", "Successfully loaded ${newStickers.size} Tenor stickers")
                    } else {
                        Log.w("StickerViewModel", "No results in Tenor response")
                    }
                }
            } catch (e: Exception) {
                Log.e("StickerViewModel", "Exception fetching stickers from Tenor: ${e.message}", e)
            } finally {
                isLoading = false
            }
        }
    }
}

