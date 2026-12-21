package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** The failure modes and the odd corners, one fixture each. */
class PodcastFeedParserEdgeCaseTest {

    private val parser = PodcastFeedParser()
    private val fetchedAt = Instant.parse("2026-12-17T19:00:00Z")
    private val source = FeedSource(
        feedUrl = "https://example.test/feed.rss",
        showId = "show-1",
        fallbackTitle = "بودكاست",
        fallbackEpisodeTitle = "حلقة",
    )

    private fun parse(name: String): FeedResult =
        parser.parse(fixture(name), source, fetchedAt)

    private fun feed(name: String): PodcastFeed = when (val result = parse(name)) {
        is FeedResult.Ok -> result.feed
        is FeedResult.Malformed -> result.feed
        else -> throw AssertionError("expected a feed from $name but got $result")
    }

    @Test
    fun `an episode with no title still has one`() {
        val episode = feed("rss_no_title.xml").episodes.single()
        assertEquals("حلقة", episode.title)
        assertEquals("ep-7", episode.id)
    }

    @Test
    fun `a duration that is not a duration is null`() {
        val episodes = feed("rss_bad_duration.xml").episodes
        assertEquals(2, episodes.size)
        assertTrue(episodes.all { it.duration == null })
    }

    @Test
    fun `media content is used when there is no enclosure, and only when it is audio`() {
        val episodes = feed("rss_media_content.xml").episodes
        assertEquals(1, episodes.size)
        val episode = episodes.single()
        assertEquals("https://example.test/media.mp3", episode.audioUrl)
        assertEquals(Duration.ofSeconds(1830), episode.duration)
    }

    @Test
    fun `a channel image tag is used when there is no itunes image`() {
        assertEquals("https://example.test/channel.png", feed("rss_channel_image.xml").show.imageUrl)
    }

    @Test
    fun `episode and season numbers are kept`() {
        val episode = feed("rss_episode_numbers.xml").episodes.single()
        assertEquals(272, episode.episodeNumber)
        assertEquals(4, episode.seasonNumber)
    }

    @Test
    fun `a raw ampersand breaks the file but not the episodes before it`() {
        val result = parse("rss_bad_ampersand.xml")
        assertTrue(result is FeedResult.Malformed)
        val feed = (result as FeedResult.Malformed).feed
        assertEquals(1, feed.episodes.size)
        assertEquals("سليمة", feed.episodes.single().title)
    }

    @Test
    fun `an opml file is not a feed`() {
        assertTrue(parse("rss_opml.xml") is FeedResult.NotAFeed)
    }

    @Test
    fun `an enclosure with no url leaves nothing to play`() {
        assertTrue(parse("rss_empty_enclosure.xml") is FeedResult.EmptyFeed)
    }

    @Test
    fun `two episodes sharing one audio file are still two episodes`() {
        val episodes = feed("rss_same_audio_two_guids.xml").episodes
        assertEquals(2, episodes.size)
        assertEquals(setOf("a", "b"), episodes.map { it.id }.toSet())
    }

    @Test
    fun `an empty body is not a feed`() {
        val result = parser.parse(ByteArray(0), source, fetchedAt)
        assertTrue(result is FeedResult.NotAFeed)
    }

    @Test
    fun `bytes that are not xml at all are not a feed`() {
        val result = parser.parse(byteArrayOf(0x00, 0x01, 0x02, 0x03), source, fetchedAt)
        assertTrue(result is FeedResult.NotAFeed)
    }

    @Test
    fun `the show id comes from the directory when we have one, from the url otherwise`() {
        val withId = feed("rss_minimal.xml")
        assertEquals("show-1", withId.show.id)
        val without = parser.parse(
            fixture("rss_minimal.xml"),
            FeedSource(
                feedUrl = "https://example.test/feed.rss",
                fallbackTitle = "بودكاست",
                fallbackEpisodeTitle = "حلقة",
            ),
            fetchedAt,
        )
        assertEquals("https://example.test/feed.rss", (without as FeedResult.Ok).feed.show.id)
    }

    @Test
    fun `every episode of a parsed feed belongs to its show`() {
        val feed = feed("rss_durations.xml")
        assertTrue(feed.episodes.all { it.showId == feed.show.id })
        assertNull(feed.etag)
    }

    private fun fixture(name: String): ByteArray =
        javaClass.classLoader!!.getResourceAsStream("feeds/$name")!!.readBytes()
}
