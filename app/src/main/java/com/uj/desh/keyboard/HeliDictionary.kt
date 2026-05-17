package com.uj.desh.keyboard

import android.content.Context
import android.util.Log

/**
 * A Trie-based dictionary for fast prefix lookups and frequency-based ranking.
 * Inspired by LatinIME's binary dictionary structure but implemented in pure Kotlin.
 */
class HeliDictionary(context: Context) {
    private val TAG = "HeliDictionary"
    
    private class TrieNode {
        val children = mutableMapOf<Char, TrieNode>()
        var frequency: Int = 0
        var isWord: Boolean = false
    }

    private val root = TrieNode()

    init {
        loadDefaultDictionary()
    }

    private fun loadDefaultDictionary() {
        // Use DictionaryData as the source
        val words = DictionaryData.frequencyList
        // In the frequency list, the index represents commonality.
        // We invert it so smaller index = higher frequency.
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
        // Keep the highest frequency if word already exists
        current.frequency = maxOf(current.frequency, frequency)
    }

    /**
     * Finds words starting with the given prefix.
     * Returns a list of Pair(Word, Frequency)
     */
    fun findByPrefix(prefix: String, limit: Int = 10): List<Pair<String, Int>> {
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
        val sorted = results.sortedByDescending { it.second }.take(limit)
        Log.d(TAG, "Prefix search for '$lowerPrefix' found ${results.size} matches, returning ${sorted.size}")
        return sorted
    }


    private fun findWordsRecursive(node: TrieNode, currentPath: StringBuilder, results: MutableList<Pair<String, Int>>, limit: Int) {
        if (node.isWord) {
            results.add(currentPath.toString() to node.frequency)
        }

        // Optimization: Sort children by frequency might be hard without pre-calculating max frequency in subtrees.
        // For now, we traverse all and then sort.
        for ((char, child) in node.children) {
            currentPath.append(char)
            findWordsRecursive(child, currentPath, results, limit)
            currentPath.deleteCharAt(currentPath.length - 1)
        }
    }

    fun getFrequency(word: String): Int {
        var current = root
        for (char in word.lowercase()) {
            current = current.children[char] ?: return 0
        }
        return if (current.isWord) current.frequency else 0
    }
}
