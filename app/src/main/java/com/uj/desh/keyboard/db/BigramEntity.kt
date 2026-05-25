package com.uj.desh.keyboard.db

import androidx.room.Entity

/**
 * Room entity representing a learned word pair (bigram).
 * Replaces SharedPreferences "prevWord|nextWord" composite key storage in NgramPredictor.
 */
@Entity(tableName = "bigrams", primaryKeys = ["prevWord", "nextWord"])
data class BigramEntity(
    val prevWord: String,
    val nextWord: String,
    val frequency: Int
)
