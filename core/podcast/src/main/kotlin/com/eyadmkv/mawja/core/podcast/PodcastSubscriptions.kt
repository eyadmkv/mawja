package com.eyadmkv.mawja.core.podcast

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A show the user keeps.
 *
 * Enough is stored to draw the podcasts list and open the show without a network call, which is the
 * point of a subscription: the list works on a plane.
 */
@Serializable
data class SubscribedShow(
    val id: String,
    val title: String,
    val author: String? = null,
    val imageUrl: String? = null,
    val feedUrl: String? = null,
    val subscribedAtEpochMs: Long = 0,
)

/** Where subscriptions live. The DataStore binding is a five-line implementation of this. */
interface SubscriptionStore {
    fun load(): List<SubscribedShow>
    fun save(shows: List<SubscribedShow>)
}

/** For tests, and for the preview while the UI does not exist yet. */
class InMemorySubscriptionStore(initial: List<SubscribedShow> = emptyList()) : SubscriptionStore {
    private var shows: List<SubscribedShow> = initial
    override fun load(): List<SubscribedShow> = shows
    override fun save(shows: List<SubscribedShow>) {
        this.shows = shows
    }
}

/**
 * The subscription list, in the order the user added it.
 *
 * Adding a show that is already there does nothing, and removing one that is not there does
 * nothing: both are ordinary taps on a star, not errors.
 */
class PodcastSubscriptions(
    private val store: SubscriptionStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun all(): List<SubscribedShow> = store.load()

    fun isSubscribed(showId: String): Boolean = store.load().any { it.id == showId }

    /** Returns true when the show ended up subscribed. */
    fun toggle(show: PodcastShow): Boolean {
        val current = store.load()
        val existing = current.any { it.id == show.id }
        return if (existing) {
            store.save(current.filterNot { it.id == show.id })
            false
        } else {
            store.save(current + show.toSubscription(clock()))
            true
        }
    }

    fun subscribe(show: PodcastShow): List<SubscribedShow> {
        val current = store.load()
        if (current.any { it.id == show.id }) return current
        val updated = current + show.toSubscription(clock())
        store.save(updated)
        return updated
    }

    fun unsubscribe(showId: String): List<SubscribedShow> {
        val updated = store.load().filterNot { it.id == showId }
        store.save(updated)
        return updated
    }

    /** Keeps the stored copy fresh after a feed or directory refresh, without reordering the list. */
    fun refresh(show: PodcastShow): List<SubscribedShow> {
        val current = store.load()
        val index = current.indexOfFirst { it.id == show.id }
        if (index < 0) return current
        val updated = current.toMutableList()
        updated[index] = show.toSubscription(current[index].subscribedAtEpochMs)
        store.save(updated)
        return updated
    }
}

private fun PodcastShow.toSubscription(at: Long) = SubscribedShow(
    id = id,
    title = title,
    author = author,
    imageUrl = imageUrl,
    feedUrl = feedUrl,
    subscribedAtEpochMs = at,
)

/**
 * The stored form: a JSON array under one key.
 *
 * A JSON blob rather than a Room table, on purpose. Subscriptions are a handful of rows, they are
 * read whole and written whole, and this needs no schema migration while M4 is still moving the
 * database.
 */
object SubscriptionCodec {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(shows: List<SubscribedShow>): String = json.encodeToString(shows)

    /** A corrupt or empty value reads as "no subscriptions", never as a crash. */
    fun decode(raw: String?): List<SubscribedShow> {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() && it != "null" } ?: return emptyList()
        return runCatching { json.decodeFromString<List<SubscribedShow>>(text) }.getOrDefault(emptyList())
    }
}
