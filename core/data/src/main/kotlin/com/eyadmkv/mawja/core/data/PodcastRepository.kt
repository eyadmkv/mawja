package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.podcast.DirectoryResult
import com.eyadmkv.mawja.core.podcast.PodcastDirectory
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.podcast.SubscribedShow
import com.eyadmkv.mawja.core.podcast.SubscriptionStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
    private val io: CoroutineDispatcher = Dispatchers.IO,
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
