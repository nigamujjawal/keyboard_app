package com.uj.desh.keyboard

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import org.json.JSONArray

/**
 * ViewModel to manage and persist clipboard history.
 */
class ClipboardHistoryViewModel(context: Context) : ViewModel() {
    private val prefs: SharedPreferences = context.getSharedPreferences("clipboard_history", Context.MODE_PRIVATE)
    val history = mutableStateListOf<String>()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        val saved = prefs.getString("history", "[]") ?: "[]"
        try {
            val jsonArray = JSONArray(saved)
            history.clear()
            val list = mutableListOf<String>()
            for (i in 0 until jsonArray.length()) {
                list.add(jsonArray.getString(i))
            }
            history.addAll(list)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addClip(text: String) {
        if (text.isBlank()) return
        
        // Remove if exists to move to top
        history.remove(text)
        history.add(0, text)
        
        // Limit to 20 items for a "premium" feel
        if (history.size > 20) {
            val toRemove = history.size - 20
            repeat(toRemove) {
                history.removeAt(history.size - 1)
            }
        }
        saveHistory()
    }

    fun deleteItem(text: String) {
        if (history.remove(text)) {
            saveHistory()
        }
    }

    private fun saveHistory() {
        val jsonArray = JSONArray()
        history.forEach { jsonArray.put(it) }
        prefs.edit().putString("history", jsonArray.toString()).apply()
    }

    fun clearHistory() {
        history.clear()
        saveHistory()
    }
}
