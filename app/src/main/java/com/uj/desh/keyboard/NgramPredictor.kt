package com.uj.desh.keyboard

import android.content.Context
import android.util.Log
import com.uj.desh.keyboard.db.BigramEntity
import com.uj.desh.keyboard.db.KeyboardDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Predicts the next word based on the previous word (Bigrams).
 *
 * Storage: Jetpack Room SQLite (replaced SharedPreferences).
 * Bigrams are cached in memory for instant lookups; DB writes are async
 * so typing latency is unaffected even for power users with large bigram tables.
 */
class NgramPredictor(context: Context) {
    private val TAG = "NgramPredictor"

    private val dao = KeyboardDatabase.getInstance(context).bigramDao()

    // In-memory bigram map: PrevWord -> (NextWord -> Frequency)
    private val bigrams = mutableMapOf<String, MutableMap<String, Int>>()

    private val ioScope = CoroutineScope(Dispatchers.IO)

    init {
        // Pre-warm cache from DB once on a background-safe thread.
        runBlocking(Dispatchers.IO) {
            try {
                dao.getAll().forEach { entity ->
                    bigrams.getOrPut(entity.prevWord) { mutableMapOf() }[entity.nextWord] = entity.frequency
                }
                Log.d(TAG, "Loaded ${bigrams.size} bigram groups from Room")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to pre-warm bigram cache", e)
            }
        }
    }

    /**
     * Learns a sequence of two words.
     * In-memory map updated immediately; DB write is fire-and-forget.
     */
    fun learnBigram(prev: String, current: String) {
        if (prev.isEmpty() || current.isEmpty()) return
        val p = prev.lowercase()
        val c = current.lowercase()

        val nextMap = bigrams.getOrPut(p) { mutableMapOf() }
        val freq = (nextMap[c] ?: 0) + 1
        nextMap[c] = freq

        ioScope.launch {
            try {
                dao.upsert(BigramEntity(prevWord = p, nextWord = c, frequency = freq))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist bigram: $p|$c", e)
            }
        }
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
