package com.uj.desh.keyboard

import android.content.Context
import android.util.Log
import com.uj.desh.keyboard.db.KeyboardDatabase
import com.uj.desh.keyboard.db.UserWordEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Manages user-learned words and their frequencies.
 *
 * Storage: Jetpack Room SQLite (replaced SharedPreferences).
 * Reads are non-blocking (in-memory cache) and writes are fire-and-forget
 * on Dispatchers.IO — no more whole-XML rewrites on every keypress.
 */
class UserDictionary(context: Context) {
    private val TAG = "UserDictionary"

    private val dao = KeyboardDatabase.getInstance(context).userWordDao()

    // In-memory cache populated once at init; keeps lookups O(n-prefix) with no DB round-trips.
    private val learnedWords = mutableMapOf<String, Int>()

    // Background scope tied to this object's lifetime (cancelled by HeliSuggest owner)
    private val ioScope = CoroutineScope(Dispatchers.IO)

    init {
        // Pre-warm cache from DB once, blocking briefly on the calling thread.
        // HeliSuggest is already initialised on a background thread, so this is safe.
        runBlocking(Dispatchers.IO) {
            try {
                dao.findByPrefix("", limit = 20000).forEach {
                    learnedWords[it.word] = it.frequency
                }
                Log.d(TAG, "Loaded ${learnedWords.size} user words from Room")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to pre-warm user dictionary cache", e)
            }
        }
    }

    /**
     * Learns a word or increments its frequency.
     * The in-memory map is updated synchronously; the DB write is fire-and-forget.
     */
    fun learnWord(word: String) {
        if (word.length < 2 || word.length > 20) return
        val normalized = word.lowercase()

        val newFreq = (learnedWords[normalized] ?: 0) + 1
        learnedWords[normalized] = newFreq

        ioScope.launch {
            try {
                dao.upsert(UserWordEntity(word = normalized, frequency = newFreq))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist learned word: $normalized", e)
            }
        }
    }

    /**
     * Returns words starting with [prefix], sorted by frequency descending.
     */
    fun getSuggestions(prefix: String, limit: Int = 3): List<Pair<String, Int>> {
        val lowerPrefix = prefix.lowercase()
        return learnedWords
            .filter { it.key.startsWith(lowerPrefix) }
            .toList()
            .sortedByDescending { it.second }
            .take(limit)
    }

    fun getWordFrequency(word: String): Int = learnedWords[word.lowercase()] ?: 0
}
