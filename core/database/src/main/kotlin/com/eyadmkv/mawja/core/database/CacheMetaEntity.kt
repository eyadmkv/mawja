package com.eyadmkv.mawja.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** When a cache entry was last filled, so the 24 hour rule has something to read. */
@Entity(tableName = "cache_meta")
data class CacheMetaEntity(
    @PrimaryKey val key: String,
    val fetchedAt: Long,
)
