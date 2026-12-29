package com.scoree.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Local offline SQLite database storing matches, deliveries, and player name memory.
 */
@Database(
    entities = [MatchEntity::class, DeliveryEntity::class, PlayerNameEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ScoreeDatabase : RoomDatabase() {
    abstract fun scoreeDao(): ScoreeDao

    companion object {
        @Volatile
        private var INSTANCE: ScoreeDatabase? = null

        fun getInstance(context: Context): ScoreeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScoreeDatabase::class.java,
                    "scoree.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
