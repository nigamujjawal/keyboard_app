package com.uj.desh.keyboard.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a word the user has typed and learned.
 * Replaces SharedPreferences key-per-word storage in UserDictionary.
 */
@Entity(tableName = "user_words")
data class UserWordEntity(
    @PrimaryKey val word: String,
    val frequency: Int,
    val lastUsedTimestamp: Long = System.currentTimeMillis()
)
