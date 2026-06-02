package com.uj.desh.keyboard

import android.content.Context
import android.util.Log
import com.uj.desh.keyboard.db.BigramEntity
import com.uj.desh.keyboard.db.KeyboardDatabase
import com.uj.desh.keyboard.db.TrigramEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class NgramPredictor(context: Context) {

    private val bigramDao = KeyboardDatabase.getInstance(context).bigramDao()
    private val trigramDao = KeyboardDatabase.getInstance(context).trigramDao()

    private val bigrams = mutableMapOf<String, MutableMap<String, Int>>()
    // trigrams: "word1|word2" → (nextWord → frequency)
    private val trigrams = mutableMapOf<String, MutableMap<String, Int>>()

    private val ioScope = CoroutineScope(Dispatchers.IO)

    init {
        runBlocking(Dispatchers.IO) {
            // load bigrams
            bigramDao.getAll().forEach { entity ->
                bigrams.getOrPut(entity.prevWord) { mutableMapOf() }[entity.nextWord] = entity.frequency
            }
            // load trigrams
            trigramDao.getAll().forEach { entity ->
                val key = "${entity.word1}|${entity.word2}"
                trigrams.getOrPut(key) { mutableMapOf() }[entity.nextWord] = entity.frequency
            }
        }
    }

    // Call this with TWO previous words now
    fun learnBigram(prev: String, current: String) {
        if (prev.isEmpty() || current.isEmpty()) return
        val p = prev.lowercase()
        val c = current.lowercase()
        val nextMap = bigrams.getOrPut(p) { mutableMapOf() }
        val freq = (nextMap[c] ?: 0) + 1
        nextMap[c] = freq
        ioScope.launch {
            bigramDao.upsert(BigramEntity(prevWord = p, nextWord = c, frequency = freq))
        }
    }

    // NEW: learn trigram from 3 consecutive words
    fun learnTrigram(word1: String, word2: String, next: String) {
        if (word1.isEmpty() || word2.isEmpty() || next.isEmpty()) return
        val w1 = word1.lowercase()
        val w2 = word2.lowercase()
        val n = next.lowercase()
        val key = "$w1|$w2"
        val nextMap = trigrams.getOrPut(key) { mutableMapOf() }
        val freq = (nextMap[n] ?: 0) + 1
        nextMap[n] = freq
        ioScope.launch {
            trigramDao.upsert(TrigramEntity(word1 = w1, word2 = w2, nextWord = n, frequency = freq))
        }
    }

    // NEW: predict using last 2 words (more accurate)
    fun getTrigramPredictions(word1: String, word2: String, limit: Int = 5): List<String> {
        val key = "${word1.lowercase()}|${word2.lowercase()}"
        val nextMap = trigrams[key] ?: return emptyList()
        return nextMap.toList()
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun getNextWordPredictions(prev: String, limit: Int = 5): List<String> {
        val p = prev.lowercase()
        val nextMap = bigrams[p] ?: return emptyList()
        return nextMap.toList()
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}