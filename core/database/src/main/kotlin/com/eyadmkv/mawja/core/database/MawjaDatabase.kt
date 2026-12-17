package com.eyadmkv.mawja.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [StationEntity::class, CacheMetaEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class MawjaDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao

    companion object {
        const val NAME = "mawja.db"
    }
}
