package com.uj.desh.keyboard

import android.content.Context
import android.util.Log

/**
 * Enhanced suggestion engine combining HeliDictionary, UserDictionary, and NgramPredictor.
 * Implements HeliBoard/LatinIME-like ranking logic.
 */
class HeliSuggest(private val context: Context) {
    private val TAG = "HeliSuggest"
    
    private val mainDict = HeliDictionary(context)
    private val userDict = UserDictionary(context)
    private val ngramPredictor = NgramPredictor(context)

    // QWERTY neighbors for spatial model
    private val neighbors = mapOf(
        'q' to "wa", 'w' to "qeas", 'e' to "wrds", 'r' to "etdf",
        't' to "ryfg", 'y' to "tugh", 'u' to "yijh", 'i' to "uokj",
        'o' to "iplk", 'p' to "ol",
        'a' to "qwsz", 's' to "awedxz", 'd' to "serfcx", 'f' to "drtgvc",
        'g' to "ftyhbv", 'h' to "gyujnb", 'j' to "huikmn", 'k' to "jiolm",
        'l' to "kop",
        'z' to "asx", 'x' to "zsdc", 'c' to "xdfv", 'v' to "cfgb",
        'b' to "vghn", 'n' to "bhjm", 'm' to "njk"
    )

    /**
     * Main entry point for suggestions while typing a word.
     */
    fun getSuggestions(currentWord: String, prevWord: String? = null, isPhoneticMode: Boolean = false): List<String> {
        if (currentWord.isEmpty()) {
            // If typing is empty, provide next-word predictions
            return if (prevWord != null) {
                ngramPredictor.getNextWordPredictions(prevWord)
            } else {
                emptyList()
            }
        }

        val normalized = currentWord.lowercase()
        val results = mutableSetOf<String>()

        // 1. Phonetic Transliteration (High priority if in phonetic mode)
        if (isPhoneticMode && PhoneticTransliterator.hasMapping(normalized)) {
            val transliterated = PhoneticTransliterator.transliterate(normalized)
            results.add(transliterated)
        }

        // 2. User Dictionary Matches (Learned words)
        val userMatches = userDict.getSuggestions(normalized, 3)
        userMatches.forEach { results.add(it.first) }

        // 3. Main Dictionary Matches (Prefix search)
        val mainMatches = mainDict.findByPrefix(normalized, 15)
        mainMatches.forEach { results.add(it.first) }

        // 4. Next-Word Prediction (Proactive: if the word is already complete, suggest what follows)
        if (prevWord != null && (DictionaryData.wordSet.contains(normalized) || userDict.getSuggestions(normalized, 1).isNotEmpty())) {
             val predictions = ngramPredictor.getNextWordPredictions(normalized)
             results.addAll(predictions)
        }

        // 5. Fuzzy Matching / Autocorrect (If current results are low)
        if (results.size < 3 && normalized.length > 2) {
            val fuzzy = getFuzzySuggestions(normalized)
            results.addAll(fuzzy)
        }

        // 6. Case handling: If input is capitalized, capitalize suggestions
        val isCapitalized = currentWord.isNotEmpty() && currentWord[0].isUpperCase()
        val finalSuggestions = if (isCapitalized) {
            results.map { it.capitalizeFirst() }
        } else {
            results.toList()
        }

        val output = finalSuggestions.distinct().take(5)
        Log.d(TAG, "getSuggestions for '$currentWord' (Phonetic: $isPhoneticMode) -> $output")
        return output
    }


    /**
     * Learns when a word is committed.
     */
    fun onWordCommitted(word: String, prevWord: String?) {
        if (word.length > 1) {
            userDict.learnWord(word)
            if (prevWord != null) {
                ngramPredictor.learnBigram(prevWord, word)
            }
        }
    }

    /**
     * Advanced Glide Typing matcher.
     */
    fun getGlideSuggestions(swipedChars: String): List<String> {
        if (swipedChars.length < 2) return emptyList()
        val input = swipedChars.lowercase()
        val first = input.first()
        val last = input.last()
        
        // Get neighbor sets for fuzzy first/last matching
        val firstNeighbors = (neighbors[first] ?: "") + first
        val lastNeighbors = (neighbors[last] ?: "") + last

        // Estimate expected word length from swipe (swipe typically has 2-4x more chars)
        val expectedLen = (input.length / 2.5).toInt().coerceIn(2, 15)
        
        val scored = mutableListOf<Pair<String, Float>>()
        
        // We use DictionaryData.frequencyList for candidates
        val words = DictionaryData.frequencyList
        for ((freqIdx, word) in words.withIndex()) {
            if (word.length < 2) continue
            if (word.length > input.length) continue
            
            val wFirst = word.first()
            val wLast = word.last()
            
            if (wFirst != first && !firstNeighbors.contains(wFirst)) continue
            if (wLast != last && !lastNeighbors.contains(wLast)) continue
            
            if (!isFlexibleSubsequence(word, input)) continue
            
            var score = 0f
            
            // Frequency bonus
            score += (1000f - freqIdx.coerceAtMost(999)) / 1000f * 40f
            
            // Exact first/last char bonus
            if (wFirst == first) score += 10f
            if (wLast == last) score += 10f
            
            // Length match bonus
            val lenDiff = Math.abs(word.length - expectedLen)
            score += (10f - lenDiff * 2f).coerceAtLeast(0f)
            
            // User dictionary bonus
            val userFreq = userDict.getWordFrequency(word)
            if (userFreq > 0) score += 15f + (userFreq * 2f)
            
            scored.add(word to score)
        }
        
        return scored
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }

    private fun getFuzzySuggestions(word: String): List<String> {
        val results = mutableListOf<Pair<String, Float>>()
        val input = word.lowercase()
        
        // 1. Swap characters (transposition)
        if (input.length >= 2) {
            for (i in 0 until input.length - 1) {
                val chars = input.toCharArray()
                val temp = chars[i]
                chars[i] = chars[i + 1]
                chars[i + 1] = temp
                val swapped = String(chars)
                val freq = mainDict.getFrequency(swapped)
                if (freq > 0) results.add(swapped to freq.toFloat() * 0.8f)
            }
        }

        // 2. Neighboring key replacement (Spatial model)
        for (i in input.indices) {
            val originalChar = input[i]
            val neighborStr = neighbors[originalChar] ?: ""
            for (neighbor in neighborStr) {
                val chars = input.toCharArray()
                chars[i] = neighbor
                val replaced = String(chars)
                val freq = mainDict.getFrequency(replaced)
                if (freq > 0) results.add(replaced to freq.toFloat() * 0.7f)
            }
        }

        // 3. Extra character removal
        if (input.length > 2) {
            for (i in input.indices) {
                val removed = input.removeRange(i, i + 1)
                val freq = mainDict.getFrequency(removed)
                if (freq > 0) results.add(removed to freq.toFloat() * 0.6f)
            }
        }

        return results.sortedByDescending { it.second }.map { it.first }.distinct().take(3)
    }

    private fun isFlexibleSubsequence(word: String, fullPath: String): Boolean {

        var wordIdx = 0
        var pathIdx = 0
        while (wordIdx < word.length && pathIdx < fullPath.length) {
            val wChar = word[wordIdx]
            val pChar = fullPath[pathIdx]
            if (wChar == pChar) {
                wordIdx++
            } else if (neighbors[wChar]?.contains(pChar) == true) {
                wordIdx++
            }
            pathIdx++
        }
        return wordIdx == word.length
    }

    private fun String.capitalizeFirst(): String {

        if (isEmpty()) return this
        return this[0].uppercaseChar() + substring(1)
    }
}
