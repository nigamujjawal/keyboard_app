package com.uj.desh.keyboard

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * A Trie-based dictionary for fast prefix lookups and frequency-based ranking.
 * Inspired by LatinIME's binary dictionary structure but implemented in pure Kotlin.
 *
 * OPTIMISATION: Dictionary loading is now done asynchronously on Dispatchers.Default
 * so the main (UI) thread is never blocked during keyboard service startup.
 * Callers should wait for [isReady] before querying, or queries will simply
 * return empty lists until loading completes.
 */
class HeliDictionary(context: Context) {
    private val TAG = "HeliDictionary"

    private class TrieNode {
        val children = mutableMapOf<Char, TrieNode>()
        var frequency: Int = 0
        var isWord: Boolean = false
    }

    private val root = TrieNode()

    // True once the background load completes
    @Volatile
    var isReady: Boolean = false
        private set

    init {
        // Load on a background thread — never block the IME main thread
        CoroutineScope(Dispatchers.Default).launch {
            loadDefaultDictionary()
            isReady = true
            Log.d(TAG, "HeliDictionary fully loaded and ready.")
        }
    }

    private fun loadDefaultDictionary() {
        val words = DictionaryData.frequencyList
        val maxWords = words.size
        words.forEachIndexed { index, word ->
            val freq = (maxWords - index).coerceAtLeast(1)
            insert(word, freq)
        }
        Log.d(TAG, "Loaded ${words.size} words into Trie. Max freq: $maxWords")
    }

    fun insert(word: String, frequency: Int) {
        if (word.isEmpty()) return
        var current = root
        for (char in word.lowercase()) {
            current = current.children.getOrPut(char) { TrieNode() }
        }
        current.isWord = true
        current.frequency = maxOf(current.frequency, frequency)
    }

    /**
     * Finds words starting with the given prefix.
     * Returns empty list if the dictionary is still loading.
     * Returns a list of Pair(Word, Frequency).
     */
    fun findByPrefix(prefix: String, limit: Int = 10): List<Pair<String, Int>> {
        if (!isReady) return emptyList()

        val lowerPrefix = prefix.lowercase()
        var current = root
        for (char in lowerPrefix) {
            current = current.children[char] ?: run {
                Log.d(TAG, "No prefix match in Trie for: $lowerPrefix")
                return emptyList()
            }
        }

        val results = mutableListOf<Pair<String, Int>>()
        findWordsRecursive(current, StringBuilder(lowerPrefix), results, limit)
        return results.sortedByDescending { it.second }.take(limit)
    }

    private fun findWordsRecursive(
        node: TrieNode,
        currentPath: StringBuilder,
        results: MutableList<Pair<String, Int>>,
        limit: Int
    ) {
        if (results.size >= limit * 3) return // Early exit to cap traversal cost

        if (node.isWord) {
            results.add(currentPath.toString() to node.frequency)
        }

        for ((char, child) in node.children) {
            currentPath.append(char)
            findWordsRecursive(child, currentPath, results, limit)
            currentPath.deleteCharAt(currentPath.length - 1)
        }
    }

    fun getFrequency(word: String): Int {
        if (!isReady) return 0
        var current = root
        for (char in word.lowercase()) {
            current = current.children[char] ?: return 0
        }
        return if (current.isWord) current.frequency else 0
    }
}
