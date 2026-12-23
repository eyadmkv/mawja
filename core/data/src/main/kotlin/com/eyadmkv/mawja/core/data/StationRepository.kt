package com.eyadmkv.mawja.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.eyadmkv.mawja.core.database.HistoryDao
import com.eyadmkv.mawja.core.database.HistoryEntity
import com.eyadmkv.mawja.core.database.CacheMetaEntity
import com.eyadmkv.mawja.core.database.FavoriteEntity
import com.eyadmkv.mawja.core.database.StationDao
import com.eyadmkv.mawja.core.database.StationEntity
import com.eyadmkv.mawja.core.database.toEntity
import com.eyadmkv.mawja.core.database.toStation
import com.eyadmkv.mawja.core.model.ArabicText
import com.eyadmkv.mawja.core.model.BroadcastStations
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.model.StationOrder
import com.eyadmkv.mawja.core.network.StationDirectory
import com.eyadmkv.mawja.core.network.toStationOrNull
import java.io.IOException

/**
 * Stations for the screens (docs/ARCHITECTURE.md: Room is the source of truth, the directory
 * cache refreshes after 24 hours or on pull).
 *
 * A screen always reads the cache first, so Home has something to show offline, and a refresh is
 * a separate step whose failure is reported rather than thrown at the UI.
 */
class StationRepository(
    private val client: StationDirectory,
    private val stationDao: StationDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val historyDao: HistoryDao? = null,
) {

    suspend fun history(): List<HistoryEntity> = historyDao?.newestFirst().orEmpty()

    fun recentStations(limit: Int = 6): Flow<List<Station>> =
        historyDao?.recentStations(limit)?.map { entries ->
            entries.map {
                Station(
                    id = it.id, name = it.title, streamUrl = it.url, countryCode = it.countryCode,
                    logoUrl = it.logoUrl, city = it.city, isCustom = it.isCustom,
                )
            }
        } ?: flowOf(emptyList())

    suspend fun clearHistory() {
        historyDao?.clear()
    }

    suspend fun recordStation(station: Station) {
        historyDao?.upsert(
            HistoryEntity(
                id = station.id, isEpisode = false, title = station.name, url = station.streamUrl,
                logoUrl = station.logoUrl, countryCode = station.countryCode, city = station.city,
                isCustom = station.isCustom, showId = null, showTitle = null, lastPlayedAt = clock(),
            ),
        )
    }

    suspend fun recordEpisode(id: String, title: String, url: String, logoUrl: String?, showId: String, showTitle: String) {
        historyDao?.upsert(
            HistoryEntity(
                id = id, isEpisode = true, title = title, url = url, logoUrl = logoUrl,
                countryCode = null, city = null, isCustom = false,
                showId = showId, showTitle = showTitle, lastPlayedAt = clock(),
            ),
        )
    }

    /**
     * The country's list, with the broadcaster's own stations first when the country is theirs.
     *
     * They are prepended rather than stored into the country's cache, so a refresh of that cache
     * can never drop them and they never depend on a directory that does not know they exist.
     */
    suspend fun cachedTopInCountry(countryCode: String): List<Station> {
        val cached = stationDao.stationsInCountry(countryCode).map(StationEntity::toStation)
        if (countryCode != BroadcastStations.COUNTRY) return cached
        val broadcast = BroadcastStations.stations()
        val broadcastIds = broadcast.mapTo(mutableSetOf()) { it.id }
        return broadcast + cached.filterNot { it.id in broadcastIds }
    }

    /**
     * Writes the broadcaster's stations into the table, once per launch, so that a favourite or a
     * bar row can be read back by id like any other station. They carry no country of their own, so
     * a country refresh never deletes them, and they are not custom stations, so the user cannot
     * remove them by mistake.
     */
    suspend fun installBroadcastStations() {
        stationDao.upsertAll(BroadcastStations.stations().map { it.toEntity(cachedCountry = null) })
    }

    suspend fun cachedStation(id: String): Station? = stationDao.station(id)?.toStation()

    /**
     * @return true when the directory was reached and the cache replaced, false when it was not
     * and the caller should show the offline state over whatever the cache already holds.
     */
    suspend fun refreshTopInCountry(countryCode: String, force: Boolean = false): Boolean {
        if (!force && !isStale(countryKey(countryCode))) return true
        return try {
            val stations = client.stationsInCountry(countryCode)
                .mapNotNull { it.toStationOrNull() }
                .map { it.toEntity(cachedCountry = countryCode) }
            if (stations.isEmpty()) return false
            stationDao.clearCountry(countryCode)
            stationDao.upsertAll(stations)
            stationDao.putCacheMeta(CacheMetaEntity(countryKey(countryCode), clock()))
            true
        } catch (error: IOException) {
            false
        }
    }

    suspend fun search(query: String, limit: Int = 50, countryCode: String? = null): List<Station> {
        val trimmed = query.trim()
        if (trimmed.length < MIN_SEARCH_LENGTH) return emptyList()
        // Folded in Kotlin rather than SQL: a name typed with a plain alef has to find a station
        // published with a hamza, and SQLite's LIKE cannot do that.
        val local = stationDao.allStations()
            .filter { ArabicText.matches(it.name, trimmed) }
            .take(limit)
            .map(StationEntity::toStation)
        if (local.isNotEmpty()) return local
        return try {
            client.search(trimmed, limit, countryCode).mapNotNull { it.toStationOrNull() }
        } catch (error: IOException) {
            emptyList()
        }
    }

    /**
     * A station by its directory id, from the cache when it is there and from the directory when it
     * is not, which is the case a link opens in. Null means the directory does not know it either.
     */
    suspend fun stationById(id: String): Station? {
        stationDao.station(id)?.let { return it.toStation() }
        return try {
            client.stationByUuid(id).firstOrNull()?.toStationOrNull()?.also { station ->
                stationDao.upsertAll(listOf(station.toEntity(cachedCountry = station.countryCode)))
            }
        } catch (error: IOException) {
            null
        }
    }

    /**
     * What Explore asks the directory, with no cache in front of it: every filter combination would
     * be its own cache entry, and the directory already answers with its own ordering.
     * [DiscoverResult.offline] says the directory could not be reached, which the screen answers
     * with the offline banner over whatever it last showed; an empty list without it is a real
     * answer, meaning nothing matches.
     */
    suspend fun discover(
        tag: String? = null,
        language: String? = null,
        countryCode: String? = null,
        order: StationOrder = StationOrder.Popular,
        limit: Int = DISCOVER_LIMIT,
    ): DiscoverResult = try {
        DiscoverResult(
            stations = client.discover(tag, language, countryCode, order, limit)
                .mapNotNull { it.toStationOrNull() },
            offline = false,
        )
    } catch (error: IOException) {
        DiscoverResult(stations = emptyList(), offline = true)
    }

    suspend fun favoriteIds(): Set<String> = stationDao.favoriteIds().toSet()

    /** Saved stations in the order the user put them, newest last. */
    suspend fun favorites(): List<Station> = stationDao.favorites().mapNotNull { favorite ->
        stationDao.station(favorite.stationId)?.toStation()
    }

    /**
     * Reorder by moving one favourite to [toIndex]. Positions are rewritten from the resulting
     * order, so a drag cannot leave two rows sharing a position.
     */
    suspend fun moveFavorite(stationId: String, toIndex: Int) {
        val ordered = stationDao.favorites().map { it.stationId }.toMutableList()
        val from = ordered.indexOf(stationId)
        if (from < 0) return
        ordered.removeAt(from)
        ordered.add(toIndex.coerceIn(0, ordered.size), stationId)
        ordered.forEachIndexed { index, id -> stationDao.setFavoritePosition(id, index) }
    }

    /** Saving and unsaving, so Undo can call the same path in reverse. */
    suspend fun setFavorite(stationId: String, saved: Boolean) {
        if (saved) {
            // New favourites go to the end of the list rather than jumping to the top.
            val next = (stationDao.favorites().maxOfOrNull { it.position } ?: -1) + 1
            stationDao.saveFavorite(FavoriteEntity(stationId, clock(), next))
        } else {
            stationDao.removeFavorite(stationId)
        }
    }

    /** The stations typed in by hand, by name. Kept out of the country cache, so a refresh never loses them. */
    suspend fun customStations(): List<Station> = stationDao.customStations().map(StationEntity::toStation)

    /**
     * Add a station by hand.
     *
     * The address is validated with the same rule the form uses, and a station already in the list
     * is refused rather than duplicated. Nothing is written unless the whole station is acceptable,
     * so a half-typed form never leaves a row behind.
     */
    suspend fun addCustomStation(name: String, streamUrl: String): CustomStationError? {
        val existing = stationDao.customStations().map { it.streamUrl }
        CustomStationRule.error(name, streamUrl, existing)?.let { return it }
        val url = CustomStationRule.normaliseUrl(streamUrl)
        val station = Station(
            id = CustomStationRule.idFor(url),
            name = CustomStationRule.normaliseName(name),
            streamUrl = url,
            isCustom = true,
        )
        stationDao.upsertAll(listOf(station.toEntity(cachedCountry = null)))
        return null
    }

    /**
     * Put a station into the cache from somewhere other than the directory, which is how a restored
     * favourite gets its row back. A custom station is stored with no country, like one typed in.
     */
    suspend fun importStation(station: Station) {
        stationDao.upsertAll(listOf(station.toEntity(cachedCountry = if (station.isCustom) null else station.countryCode)))
    }

    /** Remove a station the user added. A directory station cannot be removed this way. */
    suspend fun removeCustomStation(id: String) {
        stationDao.deleteCustomStation(id)
    }

    /** Radio Browser asks to be told when a station starts playing. Best effort, never blocks. */
    suspend fun reportPlay(station: Station) {
        client.reportPlay(station.id)
    }

    private suspend fun isStale(key: String): Boolean {
        val fetchedAt = stationDao.fetchedAt(key) ?: return true
        return clock() - fetchedAt > CACHE_LIFETIME_MS
    }

    private fun countryKey(countryCode: String) = "stations:$countryCode"

    companion object {
        const val CACHE_LIFETIME_MS = 24L * 60L * 60L * 1000L
        const val MIN_SEARCH_LENGTH = 2
        const val DISCOVER_LIMIT = 100
    }
}
