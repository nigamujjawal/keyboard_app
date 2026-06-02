package com.uj.desh.keyboard.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BigramDao {

    /**
     * Upsert a bigram — replaces if the (prevWord, nextWord) pair already exists.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bigram: BigramEntity)

    /**
     * Returns the top [limit] next-word predictions for a given previous word.
     */
    @Query("SELECT * FROM bigrams WHERE prevWord = :prevWord ORDER BY frequency DESC LIMIT :limit")
    suspend fun getNextWords(prevWord: String, limit: Int): List<BigramEntity>

    /**
     * Returns all stored bigrams for pre-warming the in-memory cache at startup.
     * Capped at 10 000 rows to stay within memory budget on low-end devices.
     */
    @Query("SELECT * FROM bigrams ORDER BY frequency DESC LIMIT 50000")
    suspend fun getAll(): List<BigramEntity>
}
