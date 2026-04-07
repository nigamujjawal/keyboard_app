package com.uj.desh.keyboard

/**
 * Extensive word list for suggestions and auto-correct.
 * Includes most common English words and Hinglish (Hindi in English script) words.
 */
object DictionaryData {
    val wordList = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other", "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "hi", "hey", "how", "are", "you", "thank", "thanks", "welcome", "please", "sorry", "excuse", "me", "night", "morning", "evening", "today", "tomorrow", "yesterday",
        "keyboard", "android", "google", "kotlin", "java", "coding", "programming", "developer", "application", "mobile", "smart", "phone", "best", "great", "nice", "awesome",
        "amazing", "wonderful", "beautiful", "happy", "sad", "angry", "love", "hate", "friend", "family", "help", "work", "school", "college", "office", "home", "house", "car",
        "bike", "food", "water", "coffee", "tea", "drink", "eat", "sleep", "dream", "life", "world", "india", "delhi", "mumbai", "hindi", "english", "language", "music",
        "movie", "song", "video", "photo", "image", "game", "play", "win", "lose", "money", "buy", "sell", "shop", "online", "internet", "web", "site", "page", "search", "find",
        "every", "each", "both", "neither", "either", "another", "other", "some", "any", "none", "all", "few", "many", "most", "much", "more", "less", "least", "best", "good",
        "better", "bad", "worse", "worst", "far", "near", "high", "low", "long", "short", "wide", "narrow", "thick", "thin", "hard", "soft", "heavy", "light", "hot", "cold",
        "warm", "cool", "clean", "dirty", "empty", "full", "fast", "slow", "old", "new", "young", "old", "rich", "poor", "strong", "weak", "easy", "difficult", "right", "wrong",
        "correct", "incorrect", "true", "false", "yes", "no", "maybe", "always", "never", "sometimes", "often", "seldom", "usually", "ever", "again", "already", "still", "yet",
        "just", "only", "even", "also", "too", "so", "very", "quite", "rather", "fairly", "pretty", "more", "most", "less", "least", "almost", "nearly", "about", "around",
        "well", "better", "best", "badly", "worse", "worst", "hard", "harder", "hardest", "fast", "faster", "fastest", "slowly", "early", "late", "now", "then", "soon", "late",
        "keyboard", "typing", "input", "method", "service", "suggestion", "dictionary", "autocorrect", "glide", "swipe", "themes", "stickers", "emoji", "translate", "clipboard",
        // Hinglish / Transliterated Hindi
        "namaste", "kaise", "ho", "kya", "kar", "rahe", "hai", "main", "theek", "hoon", "aap", "kaun", "kab", "kahan", "kyun", "kaise", "mera", "naam", "desh", "hai",
        "dhanyawad", "shukriya", "acha", "theek", "han", "nahi", "shadi", "ghar", "khana", "pani", "chai", "pyar", "ishq", "mohabat", "dosti", "yaar", "bhai", "behen",
        "maa", "papa", "paisa", "kaam", "baat", "socha", "dekha", "suna", "bola", "kaha", "likha", "padha", "samjha", "jaana", "milna", "aana", "jaana", "khana", "pina",
        "sona", "uthna", "baithna", "chalna", "daudna", "khelna", "rona", "hansna", "milte", "hain", "baad", "mein", "abhi", "aaj", "kal", "parso", "subah", "shaam", "raat",
        "din", "hafta", "mahina", "saal", "waqt", "samay", "jagah", "kaam", "zaroori", "shayad", "zaroor", "bilkul", "sahi", "galat", "pata", "nahi", "kyunki", "isliye",
        "toh", "phir", "kuch", "sab", "log", "duniya", "zindagi", "khushi", "gham", "yaad", "kaal", "aaj", "aane", "wala", "beeta", "hua", "raho", "khush", "hamesha"
    ).distinct().sorted()
}
