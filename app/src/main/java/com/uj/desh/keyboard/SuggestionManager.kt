package com.uj.desh.keyboard

import android.content.Context
import android.util.Log

/**
 * Enhanced SuggestionManager inspired by HeliBoard.
 * Handles prefix matching, emoji suggestions, and basic rank logic.
 */
/**
 * Enhanced SuggestionManager inspired by HeliBoard.
 * Handles prefix matching, fuzzy auto-correct, emoji suggestions, and basic rank logic.
 */
class SuggestionManager(private val context: Context) {
    
    private val TAG = "SuggestionManager"
    private val dictionary = DictionaryData.wordList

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
        
        // 2. Best Match for Auto-correct (will be at index 1 for UI highlighting)
        val bestMatch = getAutoCorrectSuggestion(currentWord)
        if (bestMatch != null && bestMatch != normalized) {
            suggestions.add(bestMatch)
        }

        // 3. Prefix matching from dictionary
        val prefixMatches = dictionary.filter { it.startsWith(normalized) && it != normalized && it != bestMatch }
            .sortedBy { it.length }
            .take(5)
        suggestions.addAll(prefixMatches)
        
        // 4. Fuzzy matching for Auto-correct (backup)
        if (suggestions.size < 4 && normalized.length > 2) {
            val fuzzyMatches = dictionary.filter { !suggestions.contains(it) && editDistance(it, normalized) <= 1 }
                .take(3)
            suggestions.addAll(fuzzyMatches)
        }
        
        // 5. Case matching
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
     * Returns the suggestion if it's much better than the current input, or null.
     */
    fun getAutoCorrectSuggestion(currentWord: String): String? {
        if (currentWord.length < 2) return null
        val normalized = currentWord.lowercase()
        
        // If it's already a perfect match, no need to autocorrect
        if (dictionary.contains(normalized)) return null
        
        // Look for very close fuzzy matches
        return dictionary.asSequence()
            .filter { Math.abs(it.length - normalized.length) <= 1 }
            .filter { editDistance(it, normalized) <= 1 }
            .firstOrNull()
    }

    /**
     * Efficient Levenshtein distance for keyboard (max k=2)
     */
    private fun editDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j
        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                if (s1[i - 1] == s2[j - 1]) {
                    dp[i][j] = dp[i - 1][j - 1]
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]))
                }
            }
        }
        return dp[s1.length][s2.length]
    }

    /**
     * Glide Matcher remains same, using the new larger dictionary
     */
    fun getGlideSuggestions(swipedChars: String): List<String> {
        if (swipedChars.length < 2) return emptyList()
        val input = swipedChars.lowercase()
        val first = input.first()
        val last = input.last()

        val matches = dictionary.filter { word ->
            word.length >= 2 &&
            word.startsWith(first) && word.endsWith(last) &&
            isSubsequence(word, input)
        }.sortedByDescending { it.length }.take(3)

        return matches
    }

    private fun isSubsequence(word: String, fullPath: String): Boolean {
        var wordIdx = 0
        var pathIdx = 0
        while (wordIdx < word.length && pathIdx < fullPath.length) {
            if (word[wordIdx] == fullPath[pathIdx]) {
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
