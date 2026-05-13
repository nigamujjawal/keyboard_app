package com.uj.desh.keyboard

import android.content.Context
import android.util.Log

/**
 * Enhanced SuggestionManager with improved glide typing.
 * Uses frequency-based ranking, neighbor key tolerance, and weighted scoring
 * for Gboard-quality glide results.
 */
class SuggestionManager(private val context: Context) {
    
    private val TAG = "SuggestionManager"
    private val dictionary = DictionaryData.wordList
    private val wordSet = DictionaryData.wordSet
    private val frequencyList = DictionaryData.frequencyList

    // QWERTY neighbor map for fuzzy matching — keys that are physically adjacent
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

    fun getSuggestions(currentWord: String): List<String> {
        if (currentWord.isEmpty()) return emptyList()
        
        val normalized = currentWord.lowercase()
        val suggestions = mutableListOf<String>()
        
        // 1. Phonetic Transliteration (Hindi script)
        if (PhoneticTransliterator.hasMapping(normalized)) {
            suggestions.add(PhoneticTransliterator.transliterate(normalized))
        }

        // 2. Literal Word (Always keep the English input too)
        suggestions.add(currentWord)
        
        // 3. Best Match for Auto-correct
        val bestMatch = getAutoCorrectSuggestion(currentWord)
        if (bestMatch != null && bestMatch != normalized) {
            suggestions.add(bestMatch)
        }

        // 4. Prefix matching from dictionary
        val prefixMatches = dictionary.filter { it.startsWith(normalized) && it != normalized && it != bestMatch }
            .sortedBy { it.length }
            .take(5)
        suggestions.addAll(prefixMatches)
        
        // 5. Fuzzy matching for Auto-correct (backup)
        if (suggestions.size < 4 && normalized.length > 2) {
            val fuzzyMatches = dictionary.filter { !suggestions.contains(it) && editDistance(it, normalized) <= 1 }
                .take(3)
            suggestions.addAll(fuzzyMatches)
        }
        
        // 6. Case matching
        val isCapitalized = currentWord.isNotEmpty() && currentWord[0].isUpperCase()
        val finalSuggestions = if (isCapitalized) {
            suggestions.map { it.capitalizeFirst() }
        } else {
            suggestions
        }
        
        return finalSuggestions.distinct().take(3)
    }

    /**
     * Identifies the single best word for auto-correction.
     */
    fun getAutoCorrectSuggestion(currentWord: String): String? {
        if (currentWord.length < 2) return null
        val normalized = currentWord.lowercase()
        
        if (wordSet.contains(normalized)) return null
        
        return dictionary.asSequence()
            .filter { Math.abs(it.length - normalized.length) <= 1 }
            .filter { editDistance(it, normalized) <= 1 }
            .firstOrNull()
    }

    /**
     * Efficient Levenshtein distance with early termination
     */
    private fun editDistance(s1: String, s2: String, maxDist: Int = 2): Int {
        if (Math.abs(s1.length - s2.length) > maxDist) return maxDist + 1
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j
        for (i in 1..s1.length) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..s2.length) {
                dp[i][j] = if (s1[i - 1] == s2[j - 1]) {
                    dp[i - 1][j - 1]
                } else {
                    1 + minOf(dp[i - 1][j - 1], dp[i - 1][j], dp[i][j - 1])
                }
                rowMin = minOf(rowMin, dp[i][j])
            }
            // Early termination if entire row exceeds maxDist
            if (rowMin > maxDist) return maxDist + 1
        }
        return dp[s1.length][s2.length]
    }

    /**
     * Advanced Glide Typing matcher — Gboard-quality.
     * 
     * Algorithm:
     * 1. Filter candidates by first and last character (with neighbor tolerance)
     * 2. Check if the word characters form a subsequence of the swiped path
     * 3. Score candidates by:
     *    - Frequency rank (more common words rank higher)
     *    - Length match (word length ≈ expected from swipe length)
     *    - Subsequence density (how well the path covers the word)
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
        
        for ((freqIdx, word) in frequencyList.withIndex()) {
            if (word.length < 2) continue
            
            // Quick reject: word too short or too long relative to swipe
            if (word.length > input.length) continue
            if (word.length < 2) continue
            
            val wFirst = word.first()
            val wLast = word.last()
            
            // First char must match exactly or be a neighbor key
            if (wFirst != first && !firstNeighbors.contains(wFirst)) continue
            // Last char must match exactly or be a neighbor key
            if (wLast != last && !lastNeighbors.contains(wLast)) continue
            
            // Subsequence check with neighbor tolerance
            if (!isFlexibleSubsequence(word, input)) continue
            
            // Score the match
            var score = 0f
            
            // Frequency bonus (earlier in list = more common = higher score)
            score += (1000f - freqIdx.coerceAtMost(999)) / 1000f * 40f
            
            // Exact first/last char bonus
            if (wFirst == first) score += 10f
            if (wLast == last) score += 10f
            
            // Length match bonus (penalize words far from expected length)
            val lenDiff = Math.abs(word.length - expectedLen)
            score += (10f - lenDiff * 2f).coerceAtLeast(0f)
            
            // Longer words get a slight bonus (prefer "hello" over "ho")
            score += word.length.coerceAtMost(8).toFloat()
            
            // Exact dictionary match bonus
            if (wordSet.contains(word)) score += 5f
            
            scored.add(word to score)
        }
        
        return scored
            .sortedByDescending { it.second }
            .take(5)
            .map { it.first }
            .distinct()
            .take(3)
    }

    /**
     * Flexible subsequence check that tolerates neighbor-key mismatches.
     * This is key to making glide work when the finger path isn't perfectly accurate.
     */
    private fun isFlexibleSubsequence(word: String, fullPath: String): Boolean {
        var wordIdx = 0
        var pathIdx = 0
        while (wordIdx < word.length && pathIdx < fullPath.length) {
            val wChar = word[wordIdx]
            val pChar = fullPath[pathIdx]
            if (wChar == pChar) {
                wordIdx++
            } else if (neighbors[wChar]?.contains(pChar) == true) {
                // Neighbor key tolerance — the swiped char is adjacent to the expected char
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
