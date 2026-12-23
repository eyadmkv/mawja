package com.eyadmkv.mawja

import android.content.Context
import androidx.room.Room
import com.eyadmkv.mawja.core.data.EpisodeDownloads
import com.eyadmkv.mawja.core.data.PodcastRepository
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.database.MawjaDatabase
import com.eyadmkv.mawja.core.datastore.CountryStore
import com.eyadmkv.mawja.core.datastore.DownloadIndexStore
import com.eyadmkv.mawja.core.datastore.DownloadsStore
import com.eyadmkv.mawja.core.datastore.LayoutStore
import com.eyadmkv.mawja.core.datastore.SettingsBackupStore
import com.eyadmkv.mawja.core.datastore.ThemeStore
import com.eyadmkv.mawja.core.datastore.UpdatePromptStore
import com.eyadmkv.mawja.core.datastore.SubscriptionsStore
import com.eyadmkv.mawja.core.network.OkHttpPodcastSource
import com.eyadmkv.mawja.core.network.RadioBrowserClient
import com.eyadmkv.mawja.core.podcast.PodcastDirectory

/**
 * The app's object graph, built once in the Application.
 *
 * Small and explicit on purpose: it is one database, one directory client and one repository.
 * When the screens grow their own ViewModels with Hilt, this becomes the modules that feed them.
 */
class AppGraph(context: Context) {

    private val database: MawjaDatabase = Room.databaseBuilder(
        context.applicationContext,
        MawjaDatabase::class.java,
        MawjaDatabase.NAME,
    )
        .addMigrations(*com.eyadmkv.mawja.core.database.MawjaMigrations.all)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    private val directory = RadioBrowserClient(userAgent = "Mawja/${BuildConfig.VERSION_NAME}")

    val countryStore = CountryStore(context.applicationContext)

    val layoutStore = LayoutStore(context.applicationContext)

    val themeStore = ThemeStore(context.applicationContext)

    val updatePromptStore = UpdatePromptStore(context.applicationContext)

    // Null in a store build: that build has no updater, so there is nothing to check with and
    // nothing that could install an APK. R8 drops the class along with the field.
    val updateChecker: com.eyadmkv.mawja.update.UpdateChecker? =
        if (BuildConfig.UPDATER_ENABLED) {
            com.eyadmkv.mawja.update.UpdateChecker(context.applicationContext)
        } else {
            null
        }
    val downloadsStore = DownloadsStore(context.applicationContext)

    /** Apple's directory and the feeds, over the same kind of client the radio side uses. */
    private val podcastSource = OkHttpPodcastSource(userAgent = "Mawja/${BuildConfig.VERSION_NAME}")

    private val podcastDirectory = PodcastDirectory(http = podcastSource)
    val podcastRepository: PodcastRepository = PodcastRepository(
        directory = podcastDirectory,
        subscriptions = SubscriptionsStore(context.applicationContext),
        http = podcastSource,
        feedUrls = com.eyadmkv.mawja.core.datastore.FeedUrlStore(context.applicationContext),
        fallbackShowTitle = context.getString(R.string.podcast_fallback_title),
        fallbackEpisodeTitle = context.getString(R.string.podcast_fallback_episode_title),
    )

    /** Downloads live in the app's own files directory, one file per episode. */
    val episodeDownloads = EpisodeDownloads(
        source = podcastSource,
        index = DownloadIndexStore(context.applicationContext),
        directory = java.io.File(context.filesDir, "episodes"),
    )

    /**
     * The broadcaster's stations. Not a directory client: each station's own live video is resolved
     * into an audio-only HLS rendition when it is played, because that URL is signed and expires.
     */
    val broadcast = com.eyadmkv.mawja.core.network.BroadcastSource(
        context = context.applicationContext,
        userAgent = "Mawja/${BuildConfig.VERSION_NAME}",
    )

    /** The stations the listener has reported as dead, kept on the device. */
    val reportedStations = com.eyadmkv.mawja.core.datastore.ReportedStationsStore(context.applicationContext)

    /** The collections the user makes out of stations and shows. */
    val collectionRepository = com.eyadmkv.mawja.core.data.CollectionRepository(
        dao = database.collectionDao(),
    )

    val stationRepository: StationRepository = StationRepository(
        client = directory,
        stationDao = database.stationDao(),
        historyDao = database.historyDao(),
    )

    /** One file for everything the app keeps, used by the two rows in settings. */
    val backupService: com.eyadmkv.mawja.core.data.BackupService =
        com.eyadmkv.mawja.core.data.BackupService(
            stations = stationRepository,
            podcasts = podcastRepository,
            downloads = episodeDownloads,
            settings = SettingsBackupStore(countryStore, themeStore, layoutStore, downloadsStore),
            appVersionName = BuildConfig.VERSION_NAME,
        )
}
