package com.eyadmkv.mawja.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [StationEntity::class, CacheMetaEntity::class, FavoriteEntity::class, HistoryEntity::class],
    version = 7,
    exportSchema = true,
)
abstract class MawjaDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
    abstract fun historyDao(): HistoryDao

    companion object {
        const val NAME = "mawja.db"
    }
}
