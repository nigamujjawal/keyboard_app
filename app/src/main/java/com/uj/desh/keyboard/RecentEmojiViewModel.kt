package com.uj.desh.keyboard

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import org.json.JSONArray

/**
 * ViewModel to persist and manage recently used emojis.
 */
class RecentEmojiViewModel(context: Context) : ViewModel() {
    private val prefs: SharedPreferences = context.getSharedPreferences("recent_emojis", Context.MODE_PRIVATE)
    val recentEmojis = mutableStateListOf<String>()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        val saved = prefs.getString("history", "[]") ?: "[]"
        try {
            val jsonArray = JSONArray(saved)
            recentEmojis.clear()
            val list = mutableListOf<String>()
            for (i in 0 until jsonArray.length()) {
                list.add(jsonArray.getString(i))
            }
            recentEmojis.addAll(list)
            
            // Default emojis for first-time users
            if (recentEmojis.isEmpty()) {
                recentEmojis.addAll(listOf("😂", "❤️", "🤣", "👍", "🙏", "😘", "🥰", "😍", "😊", "🔥"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addEmoji(emoji: String) {
        if (emoji.isBlank()) return
        
        // Move to top if exists, otherwise just add to top
        recentEmojis.remove(emoji)
        recentEmojis.add(0, emoji)
        
        // Limit to 32 items
        if (recentEmojis.size > 32) {
            recentEmojis.removeAt(recentEmojis.size - 1)
        }
        saveHistory()
    }

    private fun saveHistory() {
        val jsonArray = JSONArray()
        recentEmojis.forEach { jsonArray.put(it) }
        prefs.edit().putString("history", jsonArray.toString()).apply()
    }
}
