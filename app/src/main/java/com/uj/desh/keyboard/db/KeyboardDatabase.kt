package com.uj.desh.keyboard.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Singleton Room database for the Desh Keyboard.
 * Replaces SharedPreferences for UserDictionary and NgramPredictor persistence.
 *
 * Version history:
 *  1 — Initial schema: user_words + bigrams
 */


@Database(
    entities = [UserWordEntity::class, BigramEntity::class, TrigramEntity::class],
    version = 2,                          // ← bump version
    exportSchema = false
)

abstract class KeyboardDatabase : RoomDatabase() {

    abstract fun userWordDao(): UserWordDao
    abstract fun bigramDao(): BigramDao
    abstract fun trigramDao(): TrigramDao

    companion object {
        @Volatile
        private var INSTANCE: KeyboardDatabase? = null

        fun getInstance(context: Context): KeyboardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KeyboardDatabase::class.java,
                    "keyboard_db"
                )
                // Wipe and rebuild instead of migrating, since user-learned words
                // are a nice-to-have cache (not business-critical data).
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
