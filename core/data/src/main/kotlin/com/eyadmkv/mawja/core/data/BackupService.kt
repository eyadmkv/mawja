package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.podcast.SubscribedShow

/** The settings a backup carries, read and written by whatever stores them on this build. */
interface BackupSettingsStore {
    suspend fun read(): BackupSettings
    suspend fun write(settings: BackupSettings)
}

/** What a restore ended as. */
sealed interface RestoreOutcome {
    data class Restored(val report: RestoreReport) : RestoreOutcome
    data class Refused(val reason: String) : RestoreOutcome
}

/**
 * Export and import of everything the app keeps.
 *
 * Two rules hold this together. Export reads the same stores the screens read, so a backup cannot
 * disagree with what the user sees. Restore reads and validates the whole file before it applies
 * anything, so a file that is not ours, or one from a newer app, leaves the phone exactly as it was.
 */
class BackupService(
    private val stations: StationRepository,
    private val podcasts: PodcastRepository,
    private val downloads: EpisodeDownloads,
    private val settings: BackupSettingsStore,
    private val appVersionName: String = "",
    private val clock: () -> Long = System::currentTimeMillis,
) {

    suspend fun export(): String {
        val backup = MawjaBackup(
            createdAtEpochMs = clock(),
            appVersionName = appVersionName,
            favorites = stations.favorites().map(BackupStation::of),
            subscriptions = podcasts.subscriptions().map(BackupSubscription::of),
            downloads = downloads.downloaded().map(BackupDownload::of),
            settings = settings.read(),
        )
        return BackupCodec.encode(backup)
    }

    suspend fun restore(text: String): RestoreOutcome {
        val backup = when (val read = BackupCodec.decode(text)) {
            is BackupReadResult.Refused -> return RestoreOutcome.Refused(read.reason)
            is BackupReadResult.Ok -> read.backup
        }

        // Favourites: the station row first, then the favourite, in the order the file has them.
        backup.favorites.forEach { entry ->
            stations.importStation(entry.toStation())
            stations.setFavorite(entry.id, saved = true)
        }

        backup.subscriptions.forEach { entry ->
            podcasts.setSubscribed(entry.toSubscription().asShow(), subscribed = true)
        }

        val (kept, skipped) = downloads.adopt(backup.downloads.map(BackupDownload::toDownload))
        settings.write(backup.settings)

        return RestoreOutcome.Restored(
            RestoreReport(
                favorites = backup.favorites.size,
                subscriptions = backup.subscriptions.size,
                downloads = kept,
                downloadsSkipped = skipped,
                settingsApplied = true,
            ),
        )
    }
}

/** A stored subscription as the show it describes, which is what subscribing needs. */
private fun SubscribedShow.asShow(): PodcastShow = PodcastShow(
    id = id,
    title = title,
    author = author,
    imageUrl = imageUrl,
    feedUrl = feedUrl,
)
