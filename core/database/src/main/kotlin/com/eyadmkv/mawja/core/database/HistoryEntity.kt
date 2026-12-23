package com.eyadmkv.mawja.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One thing that was played. It carries its own copy of what is needed to show and replay it,
 * because a country refresh can delete the station and an episode is never stored at all.
 */
@Entity(tableName = "history", indices = [Index("lastPlayedAt")])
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
    /** How many times this item has been played, so a recents row can say more than "last time". */
    @ColumnInfo(defaultValue = "0") val playCount: Int = 0,
    /** Where an episode was left off, so replaying it from history resumes instead of restarting. */
    @ColumnInfo(defaultValue = "0") val lastPositionMs: Long = 0L,
)
