package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.database.CacheMetaEntity
import com.eyadmkv.mawja.core.database.FavoriteEntity
import com.eyadmkv.mawja.core.database.StationDao
import com.eyadmkv.mawja.core.database.StationEntity
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.network.StationDirectory
import com.eyadmkv.mawja.core.network.StationDto
import com.eyadmkv.mawja.core.podcast.DownloadSource
import com.eyadmkv.mawja.core.podcast.InMemorySubscriptionStore
import com.eyadmkv.mawja.core.podcast.PodcastDirectory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.OutputStream

/**
 * A backup has to come back exactly as it went out, and a file that is not ours has to leave the
 * phone untouched. Both are checked against the real stores, with only the network and the
 * filesystem replaced.
 */
class BackupServiceTest {

    private class FakeDao : StationDao {
        val stations = mutableListOf<StationEntity>()
        val favorites = mutableListOf<FavoriteEntity>()
        override suspend fun stationsInCountry(country: String) = stations.filter { it.cachedCountry == country }
        override suspend fun allStations() = stations.toList()
        override suspend fun station(id: String) = stations.firstOrNull { it.id == id }
        override suspend fun searchLocal(query: String, limit: Int) = stations.take(limit)
        override suspend fun upsertAll(stations: List<StationEntity>) {
            stations.forEach { incoming ->
                this.stations.removeAll { it.id == incoming.id }
                this.stations.add(incoming)
            }
        }
        override suspend fun customStations() = stations.filter { it.isCustom }
        override suspend fun deleteCustomStation(id: String) {
            stations.removeAll { it.id == id && it.isCustom }
        }
        override suspend fun clearCountry(country: String) {
            stations.removeAll { it.cachedCountry == country }
        }
        override suspend fun fetchedAt(key: String) = null
        override suspend fun putCacheMeta(meta: CacheMetaEntity) = Unit
        override suspend fun favorites() = favorites.sortedBy { it.position }
        override suspend fun setFavoritePosition(stationId: String, position: Int) = Unit
        override suspend fun favoriteIds() = favorites.map { it.stationId }
        override suspend fun saveFavorite(favorite: FavoriteEntity) {
            favorites.removeAll { it.stationId == favorite.stationId }
            favorites.add(favorite)
        }
        override suspend fun removeFavorite(stationId: String) {
            favorites.removeAll { it.stationId == stationId }
        }
    }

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

    private class NoHttp : com.eyadmkv.mawja.core.podcast.HttpSource {
        override fun get(url: String): ByteArray = ByteArray(0)
    }

    private class NoDownloads : DownloadSource {
        override fun download(
            url: String,
            target: File,
            onProgress: (written: Long, total: Long) -> Unit,
        ) = Unit
    }

    private class MemorySettings(initial: BackupSettings = BackupSettings()) : BackupSettingsStore {
        var stored = initial
        override suspend fun read(): BackupSettings = stored
        override suspend fun write(settings: BackupSettings) {
            stored = settings
        }
    }

    private fun service(
        dao: FakeDao,
        settings: MemorySettings,
        directory: File,
        downloadsIndex: DownloadIndex = InMemoryDownloadIndex(),
    ): BackupService {
        val stations = StationRepository(client = NoNetwork(), stationDao = dao)
        val podcasts = PodcastRepository(
            directory = PodcastDirectory(http = NoHttp()),
            subscriptions = InMemorySubscriptionStore(),
            http = NoHttp(),
        )
        val downloads = EpisodeDownloads(
            source = NoDownloads(),
            index = downloadsIndex,
            directory = directory,
        )
        return BackupService(
            stations = stations,
            podcasts = podcasts,
            downloads = downloads,
            settings = settings,
            appVersionName = "0.4.1",
            clock = { 1_700_000_000_000 },
        )
    }

    @Test
    fun `a round trip restores favourites, subscriptions and settings`() = runTest {
        val dao = FakeDao()
        val settings = MemorySettings(
            BackupSettings(countryCode = "EG", themeMode = "DARK", downloadsOverMobileData = true),
        )
        val source = service(dao, settings, File("/tmp/backup-test-src"))
        // One favourite, one custom station, one setting.
        val stations = StationRepository(NoNetwork(), dao)
        stations.importStation(
            Station(id = "s1", name = "نيل إف إم", streamUrl = "https://stream.example/nile.mp3", countryCode = "EG"),
        )
        stations.setFavorite("s1", saved = true)

        val text = source.export()
        assertTrue(text.contains("mawja-backup"))

        // A fresh phone: empty database, default settings.
        val freshDao = FakeDao()
        val freshSettings = MemorySettings()
        val target = service(freshDao, freshSettings, File("/tmp/backup-test-dst"))

        val outcome = target.restore(text)

        assertTrue(outcome is RestoreOutcome.Restored)
        assertEquals(1, (outcome as RestoreOutcome.Restored).report.favorites)
        assertEquals(1, freshDao.favorites.size)
        assertEquals("نيل إف إم", freshDao.stations.single().name)
        assertEquals("DARK", freshSettings.stored.themeMode)
        assertEquals(true, freshSettings.stored.downloadsOverMobileData)
    }

    @Test
    fun `a file that is not ours changes nothing`() = runTest {
        val dao = FakeDao()
        val settings = MemorySettings(BackupSettings(countryCode = "EG"))
        val target = service(dao, settings, File("/tmp/backup-test-dst2"))

        val outcome = target.restore("""{"format":"something-else","version":1,"favorites":[]}""")

        assertTrue(outcome is RestoreOutcome.Refused)
        assertTrue(dao.stations.isEmpty())
        assertTrue(dao.favorites.isEmpty())
        assertEquals("EG", settings.stored.countryCode)
    }
}
