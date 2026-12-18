package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.database.CacheMetaEntity
import com.eyadmkv.mawja.core.database.FavoriteEntity
import com.eyadmkv.mawja.core.database.StationDao
import com.eyadmkv.mawja.core.database.StationEntity
import com.eyadmkv.mawja.core.network.StationDirectory
import com.eyadmkv.mawja.core.network.StationDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A station typed in by hand: what the form refuses, what it accepts, and what the store does with
 * it. The same rule decides both, so the form cannot accept something the store then rejects.
 */
class CustomStationTest {

    private class FakeDao : StationDao {
        val stations = mutableListOf<StationEntity>()
        val meta = mutableMapOf<String, Long>()
        override suspend fun stationsInCountry(country: String) = stations.filter { it.cachedCountry == country }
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
        override suspend fun customStations() = stations.filter { it.isCustom }.sortedBy { it.name }
        override suspend fun deleteCustomStation(id: String) {
            stations.removeAll { it.id == id && it.isCustom }
        }
        override suspend fun clearCountry(country: String) {
            stations.removeAll { it.cachedCountry == country }
        }
        override suspend fun fetchedAt(key: String) = meta[key]
        override suspend fun putCacheMeta(meta: CacheMetaEntity) {
            this.meta[meta.key] = meta.fetchedAt
        }
        override suspend fun favorites(): List<FavoriteEntity> = emptyList()
        override suspend fun setFavoritePosition(stationId: String, position: Int) = Unit
        override suspend fun favoriteIds(): List<String> = emptyList()
        override suspend fun saveFavorite(favorite: FavoriteEntity) = Unit
        override suspend fun removeFavorite(stationId: String) = Unit
    }

    /** Custom stations never touch the network, so this one refuses to pretend it has any. */
    private class NoNetwork : StationDirectory {
        override suspend fun stationsInCountry(countryCode: String, limit: Int) = emptyList<StationDto>()
        override suspend fun search(query: String, limit: Int, countryCode: String?) = emptyList<StationDto>()
        override suspend fun discover(
            tag: String?,
            language: String?,
            countryCode: String?,
            order: com.eyadmkv.mawja.core.model.StationOrder,
            limit: Int,
        ) = emptyList<StationDto>()
        override suspend fun stationByUuid(uuid: String) = emptyList<StationDto>()
        override suspend fun reportPlay(stationUuid: String) = Unit
    }

    @Test
    fun `an http address with a name is accepted`() {
        assertNull(CustomStationRule.error("Nile FM", "https://stream.example/nile.mp3"))
        assertNull(CustomStationRule.error("Nile FM", "http://stream.example:8000/live"))
    }

    @Test
    fun `a name is required`() {
        assertEquals(CustomStationError.BLANK_NAME, CustomStationRule.error("   ", "https://stream.example/a"))
    }

    @Test
    fun `an address is required`() {
        assertEquals(CustomStationError.BLANK_URL, CustomStationRule.error("Nile", "  "))
    }

    @Test
    fun `anything that is not http or https is refused`() {
        assertEquals(CustomStationError.NOT_HTTP, CustomStationRule.error("Nile", "rtsp://stream.example/a"))
        assertEquals(CustomStationError.NOT_HTTP, CustomStationRule.error("Nile", "stream.example/a"))
    }

    @Test
    fun `an address with no host is refused`() {
        assertEquals(CustomStationError.NO_HOST, CustomStationRule.error("Nile", "https://"))
    }

    @Test
    fun `the same address twice is refused`() {
        assertEquals(
            CustomStationError.DUPLICATE,
            CustomStationRule.error("Nile", "https://stream.example/a", listOf("https://stream.example/a ")),
        )
    }

    @Test
    fun `adding stores the station where a refresh cannot delete it`() = runTest {
        val dao = FakeDao()
        val repository = StationRepository(client = NoNetwork(), stationDao = dao)

        assertNull(repository.addCustomStation("  Nile   FM ", "https://stream.example/nile.mp3"))

        val stored = repository.customStations().single()
        assertEquals("Nile FM", stored.name)
        assertEquals("https://stream.example/nile.mp3", stored.streamUrl)
        assertTrue(stored.isCustom)
        assertNull(dao.stations.single().cachedCountry)

        // A country refresh clears its own rows and leaves this one alone.
        dao.clearCountry("EG")
        assertEquals(1, repository.customStations().size)

        // Adding it again is refused, not duplicated.
        assertEquals(
            CustomStationError.DUPLICATE,
            repository.addCustomStation("Nile FM again", "https://stream.example/nile.mp3"),
        )
        assertEquals(1, repository.customStations().size)

        repository.removeCustomStation(stored.id)
        assertTrue(repository.customStations().isEmpty())
    }
}
