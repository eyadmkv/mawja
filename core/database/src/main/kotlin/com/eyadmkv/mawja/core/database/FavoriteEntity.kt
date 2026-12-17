package com.eyadmkv.mawja.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A station the user saved. Only the id is stored: the station itself already lives in `stations`,
 * so a favourite survives a directory refresh instead of going stale.
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val stationId: String,
    val savedAt: Long,
    /** Where the user put it. Saved stations are reorderable, so the order is stored, not derived. */
    val position: Int = 0,
)
