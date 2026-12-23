package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.podcast.SubscribedShow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Everything the app keeps on the phone, in one file.
 *
 * A backup is a restore's only input, so the shape is versioned and self-identifying: [format] and
 * [version] are checked before a single field is applied, and a file that is not ours is refused
 * whole. Applying half of someone else's JSON is worse than refusing it.
 *
 * The records below are the file's own types rather than the app's: a backup written today has to
 * keep reading after the app's models gain fields, and a rename in the app must not silently change
 * the format.
 */
@Serializable
data class MawjaBackup(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val createdAtEpochMs: Long = 0,
    val appVersionName: String = "",
    val favorites: List<BackupStation> = emptyList(),
    val subscriptions: List<BackupSubscription> = emptyList(),
    val downloads: List<BackupDownload> = emptyList(),
    val settings: BackupSettings = BackupSettings(),
) {
    companion object {
        const val FORMAT = "mawja-backup"
        const val VERSION = 1
    }
}

@Serializable
data class BackupStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val countryCode: String? = null,
    val logoUrl: String? = null,
    val city: String? = null,
    val isCustom: Boolean = false,
    /** Added after format 1 shipped: absent in an older file, which reads as "no description". */
    val description: String? = null,
    val homepage: String? = null,
) {
    fun toStation(): Station = Station(
        id = id,
        name = name,
        streamUrl = streamUrl,
        countryCode = countryCode,
        logoUrl = logoUrl,
        city = city,
        isCustom = isCustom,
        description = description,
        homepage = homepage,
    )

    companion object {
        fun of(station: Station): BackupStation = BackupStation(
            id = station.id,
            name = station.name,
            streamUrl = station.streamUrl,
            countryCode = station.countryCode,
            logoUrl = station.logoUrl,
            city = station.city,
            isCustom = station.isCustom,
            description = station.description,
            homepage = station.homepage,
        )
    }
}

@Serializable
data class BackupSubscription(
    val id: String,
    val title: String,
    val author: String? = null,
    val imageUrl: String? = null,
    val feedUrl: String? = null,
    val subscribedAtEpochMs: Long = 0,
) {
    fun toSubscription(): SubscribedShow = SubscribedShow(
        id = id,
        title = title,
        author = author,
        imageUrl = imageUrl,
        feedUrl = feedUrl,
        subscribedAtEpochMs = subscribedAtEpochMs,
    )

    companion object {
        fun of(show: SubscribedShow): BackupSubscription = BackupSubscription(
            id = show.id,
            title = show.title,
            author = show.author,
            imageUrl = show.imageUrl,
            feedUrl = show.feedUrl,
            subscribedAtEpochMs = show.subscribedAtEpochMs,
        )
    }
}

@Serializable
data class BackupDownload(
    val episodeId: String,
    val showId: String,
    val title: String,
    val showTitle: String,
    val path: String,
    val downloadedAtEpochMs: Long = 0,
    val audioUrl: String = "",
    val imageUrl: String? = null,
) {
    fun toDownload(): DownloadedEpisode = DownloadedEpisode(
        episodeId = episodeId,
        showId = showId,
        title = title,
        showTitle = showTitle,
        path = path,
        downloadedAtEpochMs = downloadedAtEpochMs,
        audioUrl = audioUrl,
        imageUrl = imageUrl,
    )

    companion object {
        fun of(episode: DownloadedEpisode): BackupDownload = BackupDownload(
            episodeId = episode.episodeId,
            showId = episode.showId,
            title = episode.title,
            showTitle = episode.showTitle,
            path = episode.path,
            downloadedAtEpochMs = episode.downloadedAtEpochMs,
            audioUrl = episode.audioUrl,
            imageUrl = episode.imageUrl,
        )
    }
}

/** The settings a backup carries. Every one of them is a user choice, not a cache. */
@Serializable
data class BackupSettings(
    val countryCode: String? = null,
    val themeMode: String? = null,
    val layoutMode: String? = null,
    val downloadsOverMobileData: Boolean? = null,
)

/** What reading a backup file produced. */
sealed interface BackupReadResult {
    data class Ok(val backup: MawjaBackup) : BackupReadResult

    /** Not a Mawja backup at all, or not one this version can read. Nothing was applied. */
    data class Refused(val reason: String) : BackupReadResult
}

/**
 * The file format itself: JSON, one object, with the format tag checked before anything else.
 *
 * Reading is deliberately stricter than writing. An unknown field is ignored, because a newer
 * backup may carry more than this build knows, but a missing or different format tag, a version
 * this build cannot read, or JSON that does not parse is a refusal, never a partial restore.
 */
object BackupCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(backup: MawjaBackup): String = json.encodeToString(backup)

    fun decode(text: String): BackupReadResult {
        // The tag is read off the raw object first. Decoding straight into the model would accept a
        // foreign object, because every field has a default and would simply be filled in.
        val element = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
            ?: return BackupReadResult.Refused("not a Mawja backup")
        val format = (element["format"] as? JsonPrimitive)?.contentOrNull
        if (format != MawjaBackup.FORMAT) return BackupReadResult.Refused("not a Mawja backup")
        val version = (element["version"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
            ?: return BackupReadResult.Refused("no version in the backup")
        if (version > MawjaBackup.VERSION) {
            return BackupReadResult.Refused("made by a newer version of the app")
        }
        if (version < 1) return BackupReadResult.Refused("unknown backup version")
        val parsed = runCatching { json.decodeFromString<MawjaBackup>(text) }.getOrNull()
            ?: return BackupReadResult.Refused("the backup is damaged")
        return BackupReadResult.Ok(parsed)
    }
}

/** What a restore did, in the terms the screen says out loud. */
data class RestoreReport(
    val favorites: Int = 0,
    val subscriptions: Int = 0,
    val downloads: Int = 0,
    /** Entries whose audio file is not on this phone, so the row would point at nothing. */
    val downloadsSkipped: Int = 0,
    val settingsApplied: Boolean = false,
)
