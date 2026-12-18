package com.eyadmkv.mawja.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface StationDao {

    @Query("SELECT * FROM stations WHERE cachedCountry = :country ORDER BY clickCount DESC, name ASC")
    suspend fun stationsInCountry(country: String): List<StationEntity>

    @Query("SELECT * FROM stations ORDER BY clickCount DESC, name ASC")
    suspend fun allStations(): List<StationEntity>

    @Query("SELECT * FROM stations WHERE id = :id LIMIT 1")
    suspend fun station(id: String): StationEntity?

    @Query("SELECT * FROM stations WHERE name LIKE '%' || :query || '%' ORDER BY clickCount DESC LIMIT :limit")
    suspend fun searchLocal(query: String, limit: Int): List<StationEntity>

    @Upsert
    suspend fun upsertAll(stations: List<StationEntity>)

    @Query("SELECT * FROM stations WHERE isCustom = 1 ORDER BY name ASC")
    suspend fun customStations(): List<StationEntity>

    @Query("DELETE FROM stations WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomStation(id: String)

    @Query("DELETE FROM stations WHERE cachedCountry = :country")
    suspend fun clearCountry(country: String)

    @Query("SELECT fetchedAt FROM cache_meta WHERE key = :key")
    suspend fun fetchedAt(key: String): Long?

    @Upsert
    suspend fun putCacheMeta(meta: CacheMetaEntity)

    @Query("SELECT * FROM favorites ORDER BY position ASC, savedAt ASC")
    suspend fun favorites(): List<FavoriteEntity>

    @Query("UPDATE favorites SET position = :position WHERE stationId = :stationId")
    suspend fun setFavoritePosition(stationId: String, position: Int)

    @Query("SELECT stationId FROM favorites")
    suspend fun favoriteIds(): List<String>

    @Upsert
    suspend fun saveFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE stationId = :stationId")
    suspend fun removeFavorite(stationId: String)
}
