package com.uj.desh.keyboard.db


import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TrigramDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(trigram: TrigramEntity)

    @Query("SELECT * FROM trigrams WHERE word1 = :w1 AND word2 = :w2 ORDER BY frequency DESC LIMIT :limit")
    suspend fun getNextWords(w1: String, w2: String, limit: Int): List<TrigramEntity>

    @Query("SELECT * FROM trigrams ORDER BY frequency DESC LIMIT 30000")
    suspend fun getAll(): List<TrigramEntity>
}