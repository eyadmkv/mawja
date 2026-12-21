package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.podcast.DirectoryResult
import com.eyadmkv.mawja.core.podcast.FeedResult
import com.eyadmkv.mawja.core.podcast.FeedSource
import com.eyadmkv.mawja.core.podcast.FeedUrlCache
import com.eyadmkv.mawja.core.podcast.InMemoryFeedUrlCache
import com.eyadmkv.mawja.core.podcast.HttpSource
import com.eyadmkv.mawja.core.podcast.PodcastFeedParser
import com.eyadmkv.mawja.core.podcast.TranscriptReader
import com.eyadmkv.mawja.core.podcast.TranscriptRef
import com.eyadmkv.mawja.core.podcast.TranscriptResult
import com.eyadmkv.mawja.core.podcast.PodcastDirectory
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.podcast.SubscribedShow
import com.eyadmkv.mawja.core.podcast.SubscriptionStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.IOException
import kotlinx.coroutines.withContext

/**
 * Shows for the podcast screens.
 *
 * The directory is blocking, so every call is moved to [io] here rather than in each ViewModel. A
 * failure stays a value ([DirectoryResult.Failed]) all the way to the screen, because throttled,
 * unavailable and nothing-found are three different things to say and the screen says them
 * differently.
 */
class PodcastRepository(
    private val directory: PodcastDirectory,
    private val subscriptions: SubscriptionStore,
    private val http: HttpSource,
    private val parser: PodcastFeedParser = PodcastFeedParser(),
    private val reader: TranscriptReader = TranscriptReader(),
    private val feedUrls: FeedUrlCache = InMemoryFeedUrlCache(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** What a feed that gives no show title, or no episode title, is called. The app's language. */
    private val fallbackShowTitle: String = "Podcast",
    private val fallbackEpisodeTitle: String = "Episode",
) {

    suspend fun topShows(countryCode: String, limit: Int = CHART_LIMIT): DirectoryResult<List<PodcastShow>> =
        withContext(io) { directory.topShows(countryCode, limit) }

    suspend fun search(
        term: String,
        countryCode: String,
        limit: Int = SEARCH_LIMIT,
    ): DirectoryResult<List<PodcastShow>> = withContext(io) {
        directory.search(term, countryCode, limit)
    }

    suspend fun browseGenre(
        genre: String,
        countryCode: String,
        limit: Int = SEARCH_LIMIT,
    ): DirectoryResult<List<PodcastShow>> = withContext(io) {
        directory.browseGenre(genre, countryCode, limit)
    }

    /**
     * A show's feed, parsed. The failure stays a [FeedResult] because the ways a feed can fail are
     * different things to say: too large, not a feed, empty, or a body that broke part way and still
     * carries the episodes it held.
     */
    suspend fun feed(show: PodcastShow): FeedResult = withContext(io) {
        // A chart entry carries a collection id and no feed, so the address is resolved first.
        // The three ways that can end are three different sentences on the screen: a show with no
        // feed, a directory that could not be reached, and a feed that could not be reached.
        val url = show.feedUrl?.takeIf { it.isNotBlank() } ?: when (val resolved = resolveFeedUrl(show)) {
            is Resolved.Found -> resolved.url
            Resolved.Missing -> return@withContext FeedResult.NotAFeed("the directory lists no feed for this show")
            is Resolved.Failed -> return@withContext FeedResult.Unreachable(resolved.reason)
        }
        val bytes = try {
            http.get(url)
        } catch (error: IOException) {
            return@withContext FeedResult.Unreachable(error.message ?: "unreachable")
        }
        parser.parse(
            bytes = bytes,
            source = FeedSource(
                feedUrl = url,
                showId = show.id,
                fallbackTitle = show.title.ifBlank { fallbackShowTitle },
                fallbackImageUrl = show.imageUrl,
                fallbackEpisodeTitle = fallbackEpisodeTitle,
            ),
        )
    }

    /** Where a feed address came from, or why there is none. */
    private sealed interface Resolved {
        data class Found(val url: String) : Resolved
        data object Missing : Resolved
        data class Failed(val reason: String) : Resolved
    }

    /** The cached address, the lookup's answer, or the reason there is no address. */
    private fun resolveFeedUrl(show: PodcastShow): Resolved {
        feedUrls.get(show.id)?.let { return Resolved.Found(it) }
        return when (val found = directory.resolveFeedUrl(show.id)) {
            is DirectoryResult.Ok -> found.value
                ?.let { url ->
                    feedUrls.put(show.id, url)
                    Resolved.Found(url)
                }
                ?: Resolved.Missing
            is DirectoryResult.Failed -> Resolved.Failed(found.detail ?: found.reason.name)
        }
    }

    /**
     * One transcript file, read. Every way it can fail is a value the player renders as a sentence,
     * and none of them touch the episode: it stays playable with the transcript simply absent.
     */
    suspend fun transcript(ref: TranscriptRef): TranscriptResult = withContext(io) {
        val bytes = try {
            http.get(ref.url)
        } catch (error: IOException) {
            return@withContext TranscriptResult.Unsupported(error.message ?: "unreachable")
        }
        reader.read(bytes, ref.mimeType, ref.url)
    }

    suspend fun subscriptions(): List<SubscribedShow> = withContext(io) { subscriptions.load() }

    suspend fun isSubscribed(showId: String): Boolean = withContext(io) {
        subscriptions.load().any { it.id == showId }
    }

    /** Subscribe or unsubscribe, and answer the state the screen should now show. */
    suspend fun setSubscribed(show: PodcastShow, subscribed: Boolean, now: Long = System.currentTimeMillis()): Boolean =
        withContext(io) {
            val current = subscriptions.load()
            val next = if (subscribed) {
                if (current.any { it.id == show.id }) current
                else current + show.toSubscribed(now)
            } else {
                current.filterNot { it.id == show.id }
            }
            subscriptions.save(next)
            next.any { it.id == show.id }
        }

    companion object {
        const val CHART_LIMIT = 100
        const val SEARCH_LIMIT = 50
    }
}

private fun PodcastShow.toSubscribed(now: Long) = SubscribedShow(
    id = id,
    title = title,
    author = author,
    imageUrl = imageUrl,
    feedUrl = feedUrl,
    subscribedAtEpochMs = now,
)
