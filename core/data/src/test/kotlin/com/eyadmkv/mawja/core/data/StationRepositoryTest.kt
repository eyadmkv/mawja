package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.database.CacheMetaEntity
import com.eyadmkv.mawja.core.database.FavoriteEntity
import com.eyadmkv.mawja.core.database.StationDao
import com.eyadmkv.mawja.core.database.StationEntity
import com.eyadmkv.mawja.core.network.StationDirectory
import com.eyadmkv.mawja.core.network.StationDto
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeDao : StationDao {
    val stations = mutableListOf<StationEntity>()
    val meta = mutableMapOf<String, Long>()

    override suspend fun stationsInCountry(country: String) =
        stations.filter { it.cachedCountry == country }.sortedByDescending { it.clickCount }

    override suspend fun allStations() = stations.toList()
    override suspend fun station(id: String) = stations.firstOrNull { it.id == id }

    override suspend fun searchLocal(query: String, limit: Int) =
        stations.filter { it.name.contains(query, ignoreCase = true) }.take(limit)

    override suspend fun upsertAll(stations: List<StationEntity>) {
        stations.forEach { incoming ->
            this.stations.removeAll { it.id == incoming.id }
            this.stations.add(incoming)
        }
    }

    override suspend fun clearCountry(country: String) {
        stations.removeAll { it.cachedCountry == country }
    }

    override suspend fun fetchedAt(key: String) = meta[key]

    override suspend fun putCacheMeta(meta: CacheMetaEntity) {
        this.meta[meta.key] = meta.fetchedAt
    }

    val favorites = mutableSetOf<String>()

    override suspend fun favoriteIds() = favorites.toList()

    override suspend fun saveFavorite(favorite: FavoriteEntity) {
        favorites.add(favorite.stationId)
    }

    override suspend fun removeFavorite(stationId: String) {
        favorites.remove(stationId)
    }
}

/** The repository only needs the client's two calls; overriding them keeps the test offline. */
private class FakeClient(
    private val response: List<StationDto> = emptyList(),
    private val fails: Boolean = false,
) : StationDirectory {
    override suspend fun stationsInCountry(countryCode: String, limit: Int): List<StationDto> {
        if (fails) throw IOException("offline")
        return response
    }

    override suspend fun search(query: String, limit: Int, countryCode: String?): List<StationDto> =
        response

    override suspend fun reportPlay(stationUuid: String) = Unit
}

class StationRepositoryTest {

    private val dto = StationDto(
        uuid = "abc",
        name = "Radio 9090",
        urlResolved = "https://example/stream",
        countryCode = "EG",
        clickCount = 10,
    )

    @Test
    fun refreshFillsTheCacheAndServesIt() = runTest {
        val dao = FakeDao()
        val repository = StationRepository(FakeClient(listOf(dto)), dao, clock = { 0L })

        assertTrue(repository.refreshTopInCountry("EG"))

        val stations = repository.cachedTopInCountry("EG")
        assertEquals(1, stations.size)
        assertEquals("Radio 9090", stations.single().name)
    }

    @Test
    fun aFailedRefreshLeavesTheCacheAlone() = runTest {
        val dao = FakeDao()
        StationRepository(FakeClient(listOf(dto)), dao, clock = { 0L }).refreshTopInCountry("EG")

        val offline = StationRepository(FakeClient(fails = true), dao, clock = { 1L })
        assertFalse(offline.refreshTopInCountry("EG", force = true))

        assertEquals(1, offline.cachedTopInCountry("EG").size)
    }

    @Test
    fun theCacheIsFreshForTwentyFourHours() = runTest {
        val dao = FakeDao()
        val start = 1_000_000L
        StationRepository(FakeClient(listOf(dto)), dao, clock = { start }).refreshTopInCountry("EG")

        val justInside = StationRepository(
            FakeClient(fails = true),
            dao,
            clock = { start + StationRepository.CACHE_LIFETIME_MS - 1 },
        )
        assertTrue(justInside.refreshTopInCountry("EG"))

        val justOutside = StationRepository(
            FakeClient(fails = true),
            dao,
            clock = { start + StationRepository.CACHE_LIFETIME_MS + 1 },
        )
        assertFalse(justOutside.refreshTopInCountry("EG"))
    }

    @Test
    fun aTooShortSearchDoesNotHitTheDirectory() = runTest {
        val dao = FakeDao()
        val repository = StationRepository(FakeClient(listOf(dto)), dao, clock = { 0L })
        assertEquals(emptyList<Any>(), repository.search("a"))
    }
}
