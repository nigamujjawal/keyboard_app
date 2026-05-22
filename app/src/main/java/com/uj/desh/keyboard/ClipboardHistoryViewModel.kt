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
    val pinned = mutableStateListOf<String>()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "history" || key == "pinned") {
            loadHistory()
        }
    }

    init {
        loadHistory()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun loadHistory() {
        val savedHistory = prefs.getString("history", "[]") ?: "[]"
        val savedPinned = prefs.getString("pinned", "[]") ?: "[]"
        try {
            // Load History
            val jsonArrayHistory = JSONArray(savedHistory)
            history.clear()
            val listHistory = mutableListOf<String>()
            for (i in 0 until jsonArrayHistory.length()) {
                listHistory.add(jsonArrayHistory.getString(i))
            }
            history.addAll(listHistory)

            // Load Pinned
            val jsonArrayPinned = JSONArray(savedPinned)
            pinned.clear()
            val listPinned = mutableListOf<String>()
            for (i in 0 until jsonArrayPinned.length()) {
                listPinned.add(jsonArrayPinned.getString(i))
            }
            pinned.addAll(listPinned)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addClip(text: String) {
        if (text.isBlank()) return
        
        // If it's already pinned, we don't need to add it to history
        if (pinned.contains(text)) return
        
        // Remove if exists in history to move to top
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

    fun pinItem(text: String) {
        if (text.isBlank()) return
        if (pinned.contains(text)) return
        history.remove(text)
        pinned.add(0, text)
        saveHistory()
    }

    fun unpinItem(text: String) {
        if (text.isBlank()) return
        if (!pinned.contains(text)) return
        pinned.remove(text)
        if (!history.contains(text)) {
            history.add(0, text)
        }
        saveHistory()
    }

    fun deleteItem(text: String) {
        val removedFromHistory = history.remove(text)
        val removedFromPinned = pinned.remove(text)
        if (removedFromHistory || removedFromPinned) {
            saveHistory()
        }
    }

    private fun saveHistory() {
        val jsonArrayHistory = JSONArray()
        history.forEach { jsonArrayHistory.put(it) }

        val jsonArrayPinned = JSONArray()
        pinned.forEach { jsonArrayPinned.put(it) }

        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        prefs.edit()
            .putString("history", jsonArrayHistory.toString())
            .putString("pinned", jsonArrayPinned.toString())
            .apply()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun clearHistory() {
        history.clear()
        saveHistory()
    }

    override fun onCleared() {
        super.onCleared()
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}
