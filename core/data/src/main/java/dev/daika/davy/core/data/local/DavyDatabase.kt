package dev.daika.davy.core.data.local

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [WatchHistoryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class DavyDatabase : RoomDatabase() {
    abstract fun watchHistoryDao(): WatchHistoryDao
}
