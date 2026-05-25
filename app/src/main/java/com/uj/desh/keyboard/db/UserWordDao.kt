package com.uj.desh.keyboard.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserWordDao {

    /**
     * Upsert a word — if it already exists, replace it with the updated frequency.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(word: UserWordEntity)

    /**
     * Returns words starting with [prefix], sorted by frequency descending.
     * Used by UserDictionary.getSuggestions().
     */
    @Query("SELECT * FROM user_words WHERE word LIKE :prefix || '%' ORDER BY frequency DESC LIMIT :limit")
    suspend fun findByPrefix(prefix: String, limit: Int): List<UserWordEntity>

    /**
     * Returns the stored frequency for a single word, or null if not learned.
     */
    @Query("SELECT frequency FROM user_words WHERE word = :word LIMIT 1")
    suspend fun getFrequency(word: String): Int?

    /**
     * Removes words that haven't been used in the last [keepDays] days
     * to prevent unbounded growth of the dictionary table.
     */
    @Query("DELETE FROM user_words WHERE lastUsedTimestamp < :cutoffTimestamp")
    suspend fun pruneOldWords(cutoffTimestamp: Long)
}
