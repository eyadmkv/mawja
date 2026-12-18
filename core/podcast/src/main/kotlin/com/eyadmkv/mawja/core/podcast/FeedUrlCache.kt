package com.eyadmkv.mawja.core.podcast

import java.util.concurrent.ConcurrentHashMap

/**
 * Feed addresses learned from Apple's lookup, for shows whose chart entry carries none.
 *
 * A chart entry has a collection id and no feed URL, so the first open of such a show costs one
 * lookup. Keeping the answer means opening the same show again does not ask twice, and neither does
 * opening it from a second list. The DataStore binding in the app keeps it across a restart; this
 * interface is what the repository needs and what a test can replace.
 */
interface FeedUrlCache {
    fun get(showId: String): String?
    fun put(showId: String, feedUrl: String)
}

/** For tests, and for a process that has not been given a store. */
class InMemoryFeedUrlCache : FeedUrlCache {
    private val urls = ConcurrentHashMap<String, String>()
    override fun get(showId: String): String? = urls[showId]
    override fun put(showId: String, feedUrl: String) {
        urls[showId] = feedUrl
    }
}
