package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.database.CacheMetaEntity
import com.eyadmkv.mawja.core.database.FavoriteEntity
import com.eyadmkv.mawja.core.database.StationDao
import com.eyadmkv.mawja.core.database.StationEntity
import com.eyadmkv.mawja.core.model.StationOrder
import com.eyadmkv.mawja.core.model.BroadcastStations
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

    val favorites = mutableListOf<FavoriteEntity>()

    override suspend fun favoriteIds() = favorites.map { it.stationId }

    override suspend fun favorites() = favorites.sortedWith(compareBy({ it.position }, { it.savedAt }))

    override suspend fun setFavoritePosition(stationId: String, position: Int) {
        val index = favorites.indexOfFirst { it.stationId == stationId }
        if (index >= 0) favorites[index] = favorites[index].copy(position = position)
    }

    override suspend fun saveFavorite(favorite: FavoriteEntity) {
        favorites.removeAll { it.stationId == favorite.stationId }
        favorites.add(favorite)
    }

    override suspend fun removeFavorite(stationId: String) {
        favorites.removeAll { it.stationId == stationId }
    }
}

/**
 * The repository only needs the client's few calls; overriding them keeps the test offline.
 * [discovered] is what Explore's question answers, and the last call is kept so a test can check
 * that the filters reached the directory instead of being dropped on the way.
 */
private class FakeClient(
    private val response: List<StationDto> = emptyList(),
    private val fails: Boolean = false,
    private val discovered: List<StationDto> = emptyList(),
) : StationDirectory {
    var lastDiscover: DiscoverCall? = null
        private set

    override suspend fun stationsInCountry(countryCode: String, limit: Int): List<StationDto> {
        if (fails) throw IOException("offline")
        return response
    }

    override suspend fun search(query: String, limit: Int, countryCode: String?): List<StationDto> =
        response

    override suspend fun stationByUuid(uuid: String): List<StationDto> {
        if (fails) throw IOException("offline")
        return response.filter { it.uuid == uuid }
    }

    override suspend fun discover(
        tag: String?,
        language: String?,
        countryCode: String?,
        order: StationOrder,
        limit: Int,
    ): List<StationDto> {
        lastDiscover = DiscoverCall(tag, language, countryCode, order, limit)
        if (fails) throw IOException("offline")
        return discovered
    }

    override suspend fun reportPlay(stationUuid: String) = Unit
}

private data class DiscoverCall(
    val tag: String?,
    val language: String?,
    val countryCode: String?,
    val order: StationOrder,
    val limit: Int,
)

class StationRepositoryTest {

    private val dto = StationDto(
        uuid = "abc",
        name = "Radio 9090",
        urlResolved = "https://example/stream",
        countryCode = "EG",
        clickCount = 10,
    )

    @Test
    fun discoverAsksTheDirectoryForWhatTheScreenChose() = runTest {
        val client = FakeClient(discovered = listOf(dto))
        val repository = StationRepository(client, FakeDao(), clock = { 0L })

        val result = repository.discover(
            tag = "quran",
            language = "arabic",
            countryCode = "EG",
            order = StationOrder.Voted,
            limit = 40,
        )

        assertFalse(result.offline)
        assertEquals("Radio 9090", result.stations.single().name)
        assertEquals(
            DiscoverCall("quran", "arabic", "EG", StationOrder.Voted, 40),
            client.lastDiscover,
        )
    }

    @Test
    fun discoverSaysOfflineRatherThanEmptyWhenTheDirectoryIsUnreachable() = runTest {
        val repository = StationRepository(FakeClient(fails = true), FakeDao(), clock = { 0L })

        val result = repository.discover(language = "arabic")

        assertTrue(result.offline)
        assertTrue(result.stations.isEmpty())
    }

    @Test
    fun refreshFillsTheCacheAndServesIt() = runTest {
        val dao = FakeDao()
        val repository = StationRepository(FakeClient(listOf(dto)), dao, clock = { 0L })

        assertTrue(repository.refreshTopInCountry("EG"))

        val stations = repository.cachedTopInCountry("EG")
        // The broadcaster's own stations sit in front of the directory's, which is the whole list
        // for Egypt now: four of theirs, then the one the fake directory published.
        assertEquals(BroadcastStations.stations().size + 1, stations.size)
        assertEquals(BroadcastStations.stations().map { it.id }, stations.dropLast(1).map { it.id })
        assertEquals("Radio 9090", stations.last().name)
    }

    @Test
    fun aCountryThatIsNotTheirsHasNoBroadcastStations() = runTest {
        val dao = FakeDao()
        val repository = StationRepository(FakeClient(listOf(dto)), dao, clock = { 0L })

        assertTrue(repository.refreshTopInCountry("SA"))

        val stations = repository.cachedTopInCountry("SA")
        assertEquals(1, stations.size)
        assertEquals("Radio 9090", stations.single().name)
    }

    @Test
    fun aFailedRefreshLeavesTheCacheAlone() = runTest {
        val dao = FakeDao()
        StationRepository(FakeClient(listOf(dto)), dao, clock = { 0L }).refreshTopInCountry("EG")

        val offline = StationRepository(FakeClient(fails = true), dao, clock = { 1L })
        assertFalse(offline.refreshTopInCountry("EG", force = true))

        // The point is that the failed refresh did not clear what was there: the directory's
        // station is still served, in front of the broadcaster's.
        val stations = offline.cachedTopInCountry("EG")
        assertEquals(BroadcastStations.stations().size + 1, stations.size)
        assertEquals("Radio 9090", stations.last().name)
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

/** Favourites keep their order and a reorder cannot leave two rows on the same position. */
class FavoriteOrderTest {

    private fun repository(dao: FakeDao) = StationRepository(
        client = FakeClient(),
        stationDao = dao,
        clock = { 0L },
    )

    @Test
    fun newFavouritesGoToTheEnd() = runTest {
        val dao = FakeDao()
        dao.stations += station("a", "A")
        dao.stations += station("b", "B")
        val repository = repository(dao)

        repository.setFavorite("a", true)
        repository.setFavorite("b", true)

        assertEquals(listOf("a", "b"), repository.favorites().map { it.id })
    }

    @Test
    fun movingAFavouriteRewritesTheOrderWithoutDuplicates() = runTest {
        val dao = FakeDao()
        listOf("a", "b", "c").forEach { id -> dao.stations += station(id, id.uppercase()) }
        val repository = repository(dao)
        listOf("a", "b", "c").forEach { repository.setFavorite(it, true) }

        repository.moveFavorite("c", 0)

        assertEquals(listOf("c", "a", "b"), repository.favorites().map { it.id })
        assertEquals(listOf(0, 1, 2), dao.favorites().map { it.position }.sorted())
    }

    private fun station(id: String, name: String) = StationEntity(
        id = id,
        name = name,
        streamUrl = "https://example/$id",
        countryCode = "EG",
        logoUrl = null,
        clickCount = 0,
        cachedCountry = "EG",
        city = null,
    )
}
