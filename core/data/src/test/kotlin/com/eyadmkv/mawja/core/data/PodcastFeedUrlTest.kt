package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.podcast.FeedResult
import com.eyadmkv.mawja.core.podcast.HttpSource
import com.eyadmkv.mawja.core.podcast.InMemoryFeedUrlCache
import com.eyadmkv.mawja.core.podcast.InMemorySubscriptionStore
import com.eyadmkv.mawja.core.podcast.PodcastDirectory
import com.eyadmkv.mawja.core.podcast.PodcastShow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * A show opened from a chart has a collection id and no feed URL. These are the two things that
 * have to be true: the lookup finds the feed and the show loads, and a lookup that fails says so
 * instead of claiming the podcast publishes nothing.
 */
class PodcastFeedUrlTest {

    private val chartShow = PodcastShow(
        id = "1535026338",
        title = "الضاحك",
        imageUrl = "https://img.test/art.jpg",
        feedUrl = null,
    )

    private class FakeHttp(private val bodies: MutableMap<String, ByteArray>) : HttpSource {
        val requested = mutableListOf<String>()
        override fun get(url: String): ByteArray {
            requested += url
            return bodies[url] ?: throw IOException("unreachable: $url")
        }
    }

    private val feedXml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0">
          <channel>
            <title>الضاحك</title>
            <item>
              <title>الحلقة الأولى</title>
              <guid>ep-1</guid>
              <enclosure url="https://audio.test/1.mp3" type="audio/mpeg" length="1000"/>
            </item>
          </channel>
        </rss>
    """.trimIndent().toByteArray()

    private val lookupJson = """
        {"resultCount":1,"results":[{"collectionId":1535026338,"collectionName":"الضاحك",
        "artistName":"Someone","feedUrl":"https://feeds.test/show.xml"}]}
    """.trimIndent().toByteArray()

    @Test
    fun `a chart show with no feed url resolves through the lookup and then loads`() = runTest {
        val http = FakeHttp(
            mutableMapOf(
                "https://itunes.apple.com/lookup?id=1535026338&entity=podcast" to lookupJson,
                "https://feeds.test/show.xml" to feedXml,
            ),
        )
        val repository = PodcastRepository(
            directory = PodcastDirectory(http),
            subscriptions = InMemorySubscriptionStore(),
            http = http,
            feedUrls = InMemoryFeedUrlCache(),
        )

        val first = repository.feed(chartShow)

        assertTrue("expected a parsed feed, got $first", first is FeedResult.Ok)
        assertEquals(1, (first as FeedResult.Ok).feed.episodes.size)

        // The second open asks the feed again but never the directory.
        repository.feed(chartShow)
        assertEquals(1, http.requested.count { it.contains("itunes.apple.com/lookup") })
    }

    @Test
    fun `a lookup that fails is unreachable, not a show without a feed`() = runTest {
        val http = FakeHttp(mutableMapOf())
        val repository = PodcastRepository(
            directory = PodcastDirectory(http),
            subscriptions = InMemorySubscriptionStore(),
            http = http,
            feedUrls = InMemoryFeedUrlCache(),
        )

        val result = repository.feed(chartShow)

        assertTrue("expected Unreachable, got $result", result is FeedResult.Unreachable)
    }

    @Test
    fun `a lookup that answers with no feed url is a show without a feed`() = runTest {
        val noFeed = """{"resultCount":1,"results":[{"collectionId":1535026338,"collectionName":"الضاحك"}]}"""
            .toByteArray()
        val http = FakeHttp(
            mutableMapOf("https://itunes.apple.com/lookup?id=1535026338&entity=podcast" to noFeed),
        )
        val repository = PodcastRepository(
            directory = PodcastDirectory(http),
            subscriptions = InMemorySubscriptionStore(),
            http = http,
            feedUrls = InMemoryFeedUrlCache(),
        )

        assertTrue(repository.feed(chartShow) is FeedResult.NotAFeed)
    }
}
