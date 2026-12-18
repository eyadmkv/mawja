package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.podcast.DownloadSource
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One episode that is on the phone.
 *
 * [bytes] is read from the file when the list is built rather than stored when it was written, so
 * the size a screen shows is the size the file actually takes.
 */
data class DownloadedEpisode(
    val episodeId: String,
    val showId: String,
    val title: String,
    val showTitle: String,
    val path: String,
    val downloadedAtEpochMs: Long = 0,
    /** The feed's own address for the audio, kept so the entry can become an episode again offline. */
    val audioUrl: String = "",
    /** The episode's artwork, or the show's when the episode had none. */
    val imageUrl: String? = null,
) {
    /** The file itself, or null when something outside the app removed it. */
    fun file(): File? = File(path).takeIf { it.exists() }
}

/** Where the index of downloaded episodes lives. The DataStore binding is a few lines. */
interface DownloadIndex {
    fun load(): List<DownloadedEpisode>
    fun save(episodes: List<DownloadedEpisode>)
}

/** For tests, and for the preview before the binding exists. */
class InMemoryDownloadIndex(initial: List<DownloadedEpisode> = emptyList()) : DownloadIndex {
    private var episodes = initial
    override fun load(): List<DownloadedEpisode> = episodes
    override fun save(episodes: List<DownloadedEpisode>) {
        this.episodes = episodes
    }
}

/** What a download ended as. Every one of these is a state the row can say out loud. */
sealed interface DownloadOutcome {
    data class Done(val bytes: Long) : DownloadOutcome

    /** The user stopped it, so nothing is kept. */
    data object Cancelled : DownloadOutcome

    /** The network or the file system failed. Nothing half-written is left behind. */
    data class Failed(val reason: String) : DownloadOutcome
}

/**
 * Episode downloads, kept as plain files.
 *
 * The rule this class enforces: a download is written to a `.part` file and only becomes an episode
 * when it is complete and renamed. A download that is cancelled, or that dies when the phone loses
 * signal, therefore cannot leave something that later looks finished: the index is only written
 * after the rename.
 */
class EpisodeDownloads(
    private val source: DownloadSource,
    private val index: DownloadIndex,
    private val directory: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    /**
     * Downloads [episode]. [onProgress] is called with the bytes written and the total when the
     * server declares one, so a row can show real progress rather than a spinner.
     */
    suspend fun download(
        episode: PodcastEpisode,
        show: PodcastShow,
        onProgress: (written: Long, total: Long) -> Unit = { _, _ -> },
    ): DownloadOutcome = withContext(io) {
        val finalFile = fileFor(episode)
        val part = File(directory, "${episode.id}.part")
        // A previous attempt's leftovers are never resumed over: they are deleted, so a stale part
        // can never be mistaken for progress this attempt made.
        part.delete()
        return@withContext try {
            source.download(episode.audioUrl, part, onProgress)
            if (!part.exists() || part.length() == 0L) {
                part.delete()
                DownloadOutcome.Failed("empty")
            } else if (!part.renameTo(finalFile)) {
                part.delete()
                DownloadOutcome.Failed("rename")
            } else {
                index.save(
                    index.load().filterNot { it.episodeId == episode.id } + DownloadedEpisode(
                        episodeId = episode.id,
                        showId = show.id,
                        title = episode.title,
                        showTitle = show.title,
                        path = finalFile.absolutePath,
                        downloadedAtEpochMs = clock(),
                        audioUrl = episode.audioUrl,
                        imageUrl = episode.imageUrl ?: show.imageUrl,
                    ),
                )
                DownloadOutcome.Done(finalFile.length())
            }
        } catch (error: IOException) {
            part.delete()
            DownloadOutcome.Failed(error.message ?: "network")
        } catch (error: SecurityException) {
            part.delete()
            DownloadOutcome.Failed("storage")
        }
    }

    /** Cancelling throws away the part file, so a cancelled download leaves nothing at all. */
    suspend fun cancel(episode: PodcastEpisode) = withContext(io) {
        File(directory, "${episode.id}.part").delete()
    }

    /** Deleting frees the space and takes the row with it. */
    suspend fun remove(episodeId: String) = withContext(io) {
        val entry = index.load().firstOrNull { it.episodeId == episodeId }
        entry?.let { File(it.path).delete() }
        index.save(index.load().filterNot { it.episodeId == episodeId })
    }

    /**
     * Puts a deleted download back, which is what the Undo on the delete snackbar means. The file is
     * fetched again from the feed's own address, because deleting it really did free the space.
     */
    suspend fun restore(episode: DownloadedEpisode): Boolean = withContext(io) {
        if (episode.audioUrl.isBlank()) return@withContext false
        val extension = episode.audioUrl.substringBefore('?').substringAfterLast('.', "")
        val safe = extension.lowercase().takeIf { it in AUDIO_EXTENSIONS } ?: "audio"
        val target = File(directory, "${episode.episodeId}.$safe")
        val part = File(directory, "${episode.episodeId}.part")
        part.delete()
        val ok = runCatching { source.download(episode.audioUrl, part) { _, _ -> } }.isSuccess
        if (!ok || !part.exists() || part.length() == 0L) {
            part.delete()
            return@withContext false
        }
        if (!part.renameTo(target)) {
            part.delete()
            return@withContext false
        }
        index.save(
            index.load().filterNot { it.episodeId == episode.episodeId } +
                episode.copy(path = target.absolutePath),
        )
        true
    }

    /**
     * What is on the phone now, with sizes read from the files. An entry whose file has gone is
     * dropped rather than shown as a download that is not there.
     */
    /**
     * Re-index the entries of an imported backup.
     *
     * Only entries whose audio file is actually on this phone are kept: an index row pointing at a
     * file that is not there is a download the list would offer to play and then fail. The number
     * kept and the number skipped are returned so the screen can say what happened.
     */
    suspend fun adopt(entries: List<DownloadedEpisode>): Pair<Int, Int> = withContext(io) {
        val current = index.load().associateBy { it.episodeId }.toMutableMap()
        var kept = 0
        var skipped = 0
        entries.forEach { entry ->
            if (File(entry.path).exists()) {
                current[entry.episodeId] = entry
                kept++
            } else {
                skipped++
            }
        }
        index.save(current.values.toList())
        kept to skipped
    }

    suspend fun downloaded(): List<DownloadedEpisode> = withContext(io) {
        val entries = index.load()
        val present = entries.filter { File(it.path).exists() }
        if (present.size != entries.size) index.save(present)
        present
    }

    /** The file a downloaded episode plays from, or null when it is not downloaded. */
    suspend fun fileFor(episodeId: String): File? = withContext(io) {
        index.load().firstOrNull { it.episodeId == episodeId }?.let { File(it.path).takeIf(File::exists) }
    }

    suspend fun isDownloaded(episodeId: String): Boolean = fileFor(episodeId) != null

    private fun fileFor(episode: PodcastEpisode): File {
        val extension = episode.audioUrl.substringBefore('?').substringAfterLast('.', "")
        val safe = extension.lowercase().takeIf { it in AUDIO_EXTENSIONS } ?: "audio"
        return File(directory, "${episode.id}.$safe")
    }

    private companion object {
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "opus", "mp4", "m4b")
    }
}
