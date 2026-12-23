package com.eyadmkv.mawja.core.database

import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface HistoryDao {
    @Upsert
    suspend fun upsert(entry: HistoryEntity)

    @Query("SELECT * FROM history ORDER BY lastPlayedAt DESC")
    suspend fun newestFirst(): List<HistoryEntity>

    @Query("SELECT * FROM history WHERE isEpisode = 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun recentStations(limit: Int): Flow<List<HistoryEntity>>

    @Query("DELETE FROM history")
    suspend fun clear()
}
