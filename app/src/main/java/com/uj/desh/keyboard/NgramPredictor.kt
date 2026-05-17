package com.uj.desh.keyboard

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * Predicts the next word based on the previous word (Bigrams).
 * Inspired by LatinIME's N-gram context.
 */
class NgramPredictor(context: Context) {
    private val TAG = "NgramPredictor"
    private val prefs: SharedPreferences = context.getSharedPreferences("ngram_prefs", Context.MODE_PRIVATE)
    
    // Map: PrevWord -> (NextWord -> Frequency)
    private val bigrams = mutableMapOf<String, MutableMap<String, Int>>()

    init {
        loadFromPrefs()
    }

    private fun loadFromPrefs() {
        prefs.all.forEach { (key, value) ->
            // Format: "prev_word|next_word" -> frequency
            val parts = key.split("|")
            if (parts.size == 2 && value is Int) {
                val prev = parts[0]
                val next = parts[1]
                bigrams.getOrPut(prev) { mutableMapOf() }[next] = value
            }
        }
    }

    /**
     * Learns a sequence of two words.
     */
    fun learnBigram(prev: String, current: String) {
        if (prev.isEmpty() || current.isEmpty()) return
        val p = prev.lowercase()
        val c = current.lowercase()
        
        val nextMap = bigrams.getOrPut(p) { mutableMapOf() }
        val freq = (nextMap[c] ?: 0) + 1
        nextMap[c] = freq
        
        prefs.edit().putInt("$p|$c", freq).apply()
    }

    /**
     * Gets predictions for the next word given the previous word.
     */
    fun getNextWordPredictions(prev: String, limit: Int = 3): List<String> {
        val p = prev.lowercase()
        val nextMap = bigrams[p] ?: return emptyList()
        
        return nextMap.toList()
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}
