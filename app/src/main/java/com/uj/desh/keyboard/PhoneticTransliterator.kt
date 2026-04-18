package com.uj.desh.keyboard

import java.lang.StringBuilder

/**
 * Enhanced Phonetic Transliterator for Hinglish to Hindi.
 * Uses a hybrid approach: Pre-defined mappings for common words + Rule-based for everything else.
 */
object PhoneticTransliterator {
    private val wordMapping = mapOf(
        "hello" to "नमस्ते",
        "namaste" to "नमस्ते",
        "kaise" to "कैसे",
        "ho" to "हो",
        "kya" to "क्या",
        "kar" to "कर",
        "rahe" to "रहे",
        "hai" to "है",
        "hain" to "हैं",
        "theek" to "ठीक",
        "aap" to "आप",
        "kaun" to "कौन",
        "kab" to "कब",
        "kahan" to "कहाँ",
        "kyun" to "क्यों",
        "kyu" to "क्यों",
        "mera" to "मेरा",
        "naam" to "नाम",
        "desh" to "देश",
        "dhanyawad" to "धन्यवाद",
        "shukriya" to "शुक्रिया",
        "acha" to "अच्छा",
        "achha" to "अच्छा",
        "main" to "मैं",
        "hoon" to "हूँ",
        "han" to "हाँ",
        "nahi" to "नहीं",
        "nahin" to "नहीं",
        "ghar" to "घर",
        "khana" to "खाना",
        "pani" to "पानी",
        "chai" to "चाय",
        "pyar" to "प्यार",
        "bhai" to "भाई",
        "baat" to "बात",
        "abhi" to "अभी",
        "aaj" to "आज",
        "kal" to "कल",
        "parso" to "परसों",
        "subah" to "सुबह",
        "shaam" to "शाम",
        "raat" to "रात",
        "din" to "दिन",
        "saal" to "साल",
        "sahi" to "सही",
        "galat" to "गलत",
        "kuch" to "कुछ",
        "sab" to "सब",
        "log" to "लोग",
        "duniya" to "दुनिया",
        "zindagi" to "ज़िन्दगी",
        "shadi" to "शादी",
        "paisa" to "पैसा",
        "kam" to "काम",
        "kaam" to "काम",
        "baad" to "बाद",
        "kaal" to "काल",
        "shubh" to "शुभ",
        "yatra" to "यात्रा",
        "dhanyavaad" to "धन्यवाद",
        "kripya" to "कृपया",
        "ek" to "एक",
        "do" to "दो",
        "teen" to "तीन",
        "char" to "चार",
        "paanch" to "पाँच"
    )

    // Rule-based mappings (Consonants, Vowels, Matras)
    private val ruleMapping = mapOf(
        "kh" to "ख", "gh" to "घ", "ch" to "च", "chh" to "छ", "jh" to "झ", 
        "th" to "थ", "dh" to "ध", "ph" to "फ", "bh" to "भ", "sh" to "श",
        "k" to "क", "g" to "ग", "j" to "ज", "t" to "त", "d" to "द", 
        "n" to "न", "p" to "प", "b" to "ब", "m" to "म", "y" to "य", 
        "r" to "र", "l" to "ल", "v" to "व", "s" to "स", "h" to "ह"
    )

    private val vowelMapping = mapOf(
        "aa" to "ा", "i" to "ि", "ee" to "ी", "u" to "ु", "oo" to "ू",
        "e" to "े", "ai" to "ै", "o" to "ो", "au" to "ौ", "n" to "ं"
    )

    fun transliterate(text: String): String {
        val lower = text.lowercase()
        // Try word-level mapping first
        wordMapping[lower]?.let { return it }
        
        // Rule-based fallback (very basic but works for many simple words)
        val result = StringBuilder()
        var i = 0
        while (i < lower.length) {
            var found = false
            // Check 3-char rules
            if (i + 3 <= lower.length) {
                val sub = lower.substring(i, i + 3)
                if (ruleMapping.containsKey(sub)) {
                    result.append(ruleMapping[sub])
                    i += 3
                    found = true
                }
            }
            // Check 2-char rules
            if (!found && i + 2 <= lower.length) {
                val sub = lower.substring(i, i + 2)
                if (ruleMapping.containsKey(sub)) {
                    result.append(ruleMapping[sub])
                    i += 2
                    found = true
                }
                if (!found && vowelMapping.containsKey(sub)) {
                    result.append(vowelMapping[sub])
                    i += 2
                    found = true
                }
            }
            // Check 1-char rules
            if (!found) {
                val sub = lower.substring(i, i + 1)
                if (ruleMapping.containsKey(sub)) {
                    result.append(ruleMapping[sub])
                } else if (vowelMapping.containsKey(sub) || sub == "a") {
                    // Start of word vowel or Matra
                    if (i == 0) {
                       val startVowel = when(sub) {
                           "a" -> "अ"; "i" -> "इ"; "u" -> "उ"; "e" -> "ए"; "o" -> "ओ"; else -> sub
                       }
                       result.append(startVowel)
                    } else if (sub != "a") {
                       result.append(vowelMapping[sub])
                    }
                } else {
                    result.append(sub)
                }
                i++
            }
        }
        return result.toString()
    }

    /**
     * Now returns true for almost any reasonable word to ensure phonetic mode always tries to help.
     */
    fun hasMapping(text: String): Boolean {
        // Return true for any word if we want to force phonetic transliteration in phonetic mode
        return text.isNotEmpty() && text.all { it.isLetter() }
    }
}
