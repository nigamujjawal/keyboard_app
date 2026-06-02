package com.uj.desh.keyboard.db

import androidx.room.Entity

@Entity(tableName = "trigrams", primaryKeys = ["word1", "word2", "nextWord"])
data class TrigramEntity(
    val word1: String,
    val word2: String,
    val nextWord: String,
    val frequency: Int
)