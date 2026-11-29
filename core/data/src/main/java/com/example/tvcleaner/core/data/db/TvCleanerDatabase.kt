package com.example.tvcleaner.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DeviceSnapshotEntity::class, OperationJournalEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TvCleanerDatabase : RoomDatabase() {
    abstract fun deviceSnapshotDao(): DeviceSnapshotDao
    abstract fun operationJournalDao(): OperationJournalDao

    companion object {
        @Volatile
        private var INSTANCE: TvCleanerDatabase? = null

        fun getInstance(context: Context): TvCleanerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TvCleanerDatabase::class.java,
                    "tv_cleaner.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
