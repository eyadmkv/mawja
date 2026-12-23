package com.eyadmkv.mawja.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One thing that was played. It carries its own copy of what is needed to show and replay it,
 * because a country refresh can delete the station and an episode is never stored at all.
 */
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val isEpisode: Boolean,
    val title: String,
    val url: String,
    val logoUrl: String?,
    val countryCode: String?,
    val city: String?,
    val isCustom: Boolean,
    val showId: String?,
    val showTitle: String?,
    val lastPlayedAt: Long,
)
