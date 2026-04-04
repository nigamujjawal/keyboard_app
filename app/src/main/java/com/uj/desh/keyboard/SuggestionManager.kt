package com.uj.desh.keyboard

import android.content.Context
import android.util.Log

/**
 * Enhanced SuggestionManager inspired by HeliBoard.
 * Handles prefix matching, emoji suggestions, and basic rank logic.
 */
class SuggestionManager(private val context: Context) {
    
    private val TAG = "SuggestionManager"
    
    // Comprehensive word list (English & Hindi Transliterated)
    private val commonWords = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other", "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "hi", "how", "are", "good", "morning", "night", "keyboard", "android", "kotlin", "java", "google", "desh",
        "namaste", "mera", "naam", "kya", "aap", "kaise", "hai", "shubhkamnaye", "dhanyawad", "swagat", "aaj", "kal", "parso",
        "pyaar", "dost", "yaar", "dil", "zindagi", "khushi", "gham", "mausam", "baarish", "dhup", "chaand", "suraj", "taare",
        "ghar", "khana", "pani", "chai", "coffee", "daaru", "nasha", "paisa", "kaam", "shanti", "vidya", "gyaan", "bhagwan",
        "ishwar", "allah", "khuda", "jeevan", "mrityu", "sach", "jhooth", "sapna", "apna", "paraya", "desh", "videsh", "bharat",
        "hindustan", "india", "hindi", "urdu", "punjabi", "bengali", "marathi", "gujarati", "tamil", "telugu", "kannada", "malayalam"
    )

    fun getSuggestions(currentWord: String): List<String> {
        if (currentWord.isEmpty()) return emptyList()
        
        val normalized = currentWord.lowercase()
        val suggestions = mutableListOf<String>()
        
        // 1. Add Exact Match/Composing Word
        suggestions.add(currentWord)
        
        // 2. Add Emoji suggestions if found in mapping (HeliBoard feature)
        EmojiData.wordToEmoji[normalized]?.let { emojis ->
            suggestions.addAll(emojis.take(2))
        }
        
        // 3. Prefix matching from common words
        val matches = commonWords.filter { it.startsWith(normalized) && it != normalized }
            .sortedBy { it.length } // Shorter words first (predictive)
            .take(5)
            
        suggestions.addAll(matches)
        
        // 4. Case matching: If input is capitalized, capitalize suggestions
        val isCapitalized = currentWord.isNotEmpty() && currentWord[0].isUpperCase()
        val finalSuggestions = if (isCapitalized) {
            suggestions.map { it.capitalizeFirst() }
        } else {
            suggestions
        }
        
        return finalSuggestions.distinct().take(4)
    }
    
    private fun String.capitalizeFirst(): String {
        if (isEmpty()) return this
        return this[0].uppercaseChar() + substring(1)
    }
}
