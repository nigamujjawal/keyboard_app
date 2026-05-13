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

data class StickerItem(val id: String, val url: String, val keyword: String)

/**
 * ViewModel for Sticker functionality using Stipop REST API.
 */
class StickerViewModel : ViewModel() {
    // Stipop API Key - fe2d1998ad2a3819e0b6283721112876
    private val STIPOP_API_KEY = "fe2d1998ad2a3819e0b6283721112876"
    // Giphy API Key (Optional fallback or for animated stickers)
    private val GIPHY_API_KEY = "YOUR_GIPHY_API_KEY"

    var stickerUrls = mutableStateListOf<StickerItem>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    var searchQuery by mutableStateOf("")
    private var currentPage = 1
    private var isLastPage = false

    init {
        fetchTrendingStickers()
    }

    fun searchStickers(query: String) {
        if (searchQuery == query && stickerUrls.isNotEmpty()) return
        searchQuery = query
        currentPage = 1
        isLastPage = false
        stickerUrls.clear()
        
        if (query.isEmpty()) {
            fetchTrendingStickers()
        } else {
            // Search Stickers using Stipop
            fetchStipopData("search?q=${URLEncoder.encode(query, "UTF-8")}&userId=desh_user_default&limit=50&lang=en&country=US&pageNumber=$currentPage")
        }
    }

    fun fetchTrendingStickers() {
        searchQuery = ""
        currentPage = 1
        isLastPage = false
        stickerUrls.clear()
        // Fetch Trending Sticker Packs
        fetchStipopData("package?userId=desh_user_default&limit=20&lang=en&country=US&pageNumber=$currentPage")
    }

    fun loadMore() {
        if (isLoading || isLastPage) return
        currentPage++
        val endpoint = if (searchQuery.isEmpty()) {
            "package?userId=desh_user_default&limit=20&lang=en&country=US&pageNumber=$currentPage"
        } else {
            "search?q=${URLEncoder.encode(searchQuery, "UTF-8")}&userId=desh_user_default&limit=50&lang=en&country=US&pageNumber=$currentPage"
        }
        fetchStipopData(endpoint, append = true)
    }

    /**
     * Call this when a user actually sends a sticker to track analytics.
     */
    fun registerStickerSend(stickerId: String) {
        if (stickerId.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val url = URL("https://messenger.stipop.io/v1/analytics/send/$stickerId?userId=desh_user_default")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("apikey", STIPOP_API_KEY)
                connection.responseCode
            } catch (e: Exception) {
                Log.e("StickerViewModel", "Error registering sticker send", e)
            }
        }
    }

    private fun fetchStipopData(endpoint: String, append: Boolean = false) {
        viewModelScope.launch {
            isLoading = true
            try {
                val response = withContext(Dispatchers.IO) {
                    val url = URL("https://messenger.stipop.io/v1/$endpoint")
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.setRequestProperty("apikey", STIPOP_API_KEY)
                    if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                        connection.inputStream.bufferedReader().readText()
                    } else null
                }

                if (response != null) {
                    val json = JSONObject(response)
                    val body = if (json.has("body")) json.getJSONObject("body") else json
                    val newStickers = mutableListOf<StickerItem>()
                    
                    val keys = body.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val array = body.optJSONArray(key) ?: continue
                        
                        for (i in 0 until array.length()) {
                            val item = array.optJSONObject(i) ?: continue
                            val nestedStickers = item.optJSONArray("stickers")
                            if (nestedStickers != null) {
                                for (j in 0 until nestedStickers.length()) {
                                    val s = nestedStickers.optJSONObject(j) ?: continue
                                    val id = s.optString("stickerId", "")
                                    val url = s.optString("stickerImg", "")
                                    if (url.isNotEmpty()) newStickers.add(StickerItem(id, url, s.optString("keyword", "Sticker")))
                                }
                            }
                            val id = item.optString("stickerId", item.optString("packageId", ""))
                            val url = item.optString("stickerImg", item.optString("packageImg", ""))
                            if (url.isNotEmpty()) newStickers.add(StickerItem(id, url, "Sticker"))
                        }
                    }
                    
                    if (newStickers.isNotEmpty()) {
                        if (!append) stickerUrls.clear()
                        stickerUrls.addAll(newStickers.distinctBy { it.url })
                    } else {
                        isLastPage = true
                    }
                }
            } catch (e: Exception) {
                Log.e("StickerViewModel", "Fetch error", e)
            } finally {
                isLoading = false
            }
        }
    }
}
