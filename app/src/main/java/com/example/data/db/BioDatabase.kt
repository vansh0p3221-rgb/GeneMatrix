package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SavedSequenceEntity::class, SavedAnalysisEntity::class], version = 1, exportSchema = false)
abstract class BioDatabase : RoomDatabase() {
    abstract fun bioDao(): BioDao

    companion object {
        @Volatile
        private var INSTANCE: BioDatabase? = null

        fun getDatabase(context: Context): BioDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BioDatabase::class.java,
                    "biogenomix_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
