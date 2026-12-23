package com.eyadmkv.mawja.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        StationEntity::class,
        CacheMetaEntity::class,
        FavoriteEntity::class,
        HistoryEntity::class,
        CollectionEntity::class,
        CollectionItemEntity::class,
    ],
    version = 8,
    exportSchema = true,
)
abstract class MawjaDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
    abstract fun historyDao(): HistoryDao
    abstract fun collectionDao(): CollectionDao

    companion object {
        const val NAME = "mawja.db"
    }
}
