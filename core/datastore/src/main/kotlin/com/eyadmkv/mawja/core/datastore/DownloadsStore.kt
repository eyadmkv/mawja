package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.eyadmkv.mawja.core.data.DownloadIndex
import com.eyadmkv.mawja.core.data.DownloadedEpisode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

private val Context.downloadsDataStore: DataStore<Preferences> by preferencesDataStore("mawja_downloads")

/**
 * Whether episodes may be downloaded over mobile data.
 *
 * Off by default, because he pays for his data: a download that starts on its own is the one thing
 * a download list must never do. This is a different question from whether to stream, which the app
 * does not gate at all, and the two are kept apart on purpose.
 */
class DownloadsStore(private val context: Context) {

    val overMobileData: Flow<Boolean> = context.downloadsDataStore.data.map { preferences ->
        preferences[OVER_MOBILE_DATA] ?: false
    }

    suspend fun setOverMobileData(allowed: Boolean) {
        context.downloadsDataStore.edit { it[OVER_MOBILE_DATA] = allowed }
    }

    private companion object {
        val OVER_MOBILE_DATA = booleanPreferencesKey("downloads_over_mobile_data")
    }
}

/**
 * The index of downloaded episodes, on the phone as one JSON list.
 *
 * [DownloadIndex] is blocking like the other store interfaces, and the downloader already runs its
 * own work on IO, so the DataStore read is bridged here. A list that will not parse is treated as no
 * downloads: a bad write must not cost the user the app.
 */
class DownloadIndexStore(context: Context) : DownloadIndex {

    private val context = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    override fun load(): List<DownloadedEpisode> = runBlocking {
        val stored = context.downloadsDataStore.data.first()[INDEX_KEY] ?: return@runBlocking null
        runCatching { json.decodeFromString<List<Row>>(stored) }.getOrNull()
    }.orEmpty().map { it.toEntry() }

    override fun save(episodes: List<DownloadedEpisode>) {
        runBlocking {
            context.downloadsDataStore.edit { it[INDEX_KEY] = json.encodeToString(episodes.map(Row::of)) }
        }
    }

    /** The stored shape. The data module keeps its own type free of a serialization dependency. */
    @kotlinx.serialization.Serializable
    private data class Row(
        val episodeId: String,
        val showId: String,
        val title: String,
        val showTitle: String,
        val path: String,
        val downloadedAtEpochMs: Long = 0,
        val audioUrl: String = "",
        val imageUrl: String? = null,
    ) {
        fun toEntry() = DownloadedEpisode(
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
            fun of(entry: DownloadedEpisode) = Row(
                entry.episodeId,
                entry.showId,
                entry.title,
                entry.showTitle,
                entry.path,
                entry.downloadedAtEpochMs,
                entry.audioUrl,
                entry.imageUrl,
            )
        }
    }

    private companion object {
        val INDEX_KEY = stringPreferencesKey("downloaded_episodes")
    }
}
