
package com.uj.desh.keyboard

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * Manages user-learned words and their frequencies.
 * Saves to SharedPreferences for persistence.
 */
class UserDictionary(context: Context) {
    private val TAG = "UserDictionary"
    private val prefs: SharedPreferences = context.getSharedPreferences("user_dict_prefs", Context.MODE_PRIVATE)
    
    // Memory cache of learned words: Word -> Frequency
    private val learnedWords = mutableMapOf<String, Int>()

    init {
        loadFromPrefs()
    }

    private fun loadFromPrefs() {
        prefs.all.forEach { (key, value) ->
            if (value is Int) {
                learnedWords[key] = value
            }
        }
    }

    /**
     * Learns a word or increments its frequency.
     */
    fun learnWord(word: String) {
        if (word.length < 2 || word.length > 20) return
        val normalized = word.lowercase()
        
        // Don't learn if it's already a very common word? 
        // Actually, LatinIME learns frequencies for everything.
        val newFreq = (learnedWords[normalized] ?: 0) + 1
        learnedWords[normalized] = newFreq
        
        prefs.edit().putInt(normalized, newFreq).apply()
        Log.d(TAG, "Learned/Updated word: $normalized (Freq: $newFreq)")
    }

    fun getSuggestions(prefix: String, limit: Int = 3): List<Pair<String, Int>> {
        val lowerPrefix = prefix.lowercase()
        return learnedWords.filter { it.key.startsWith(lowerPrefix) }
            .toList()
            .sortedByDescending { it.second }
            .take(limit)
    }

    fun getWordFrequency(word: String): Int {
        return learnedWords[word.lowercase()] ?: 0
    }
}
