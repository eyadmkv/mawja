package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

/**
 * The parser against the fixtures in `src/test/resources/feeds`, each one a shape a real feed
 * actually produced. See docs/podcasts/FEED_PARSER_CONTRACT.md for the rules being asserted.
 */
class PodcastFeedParserTest {

    private val parser = PodcastFeedParser()
    private val fetchedAt = Instant.parse("2026-12-17T19:00:00Z")
    private val source = FeedSource(
        feedUrl = "https://example.test/feed.rss",
        showId = "985515827",
        fallbackTitle = "عنوان من الدليل",
        fallbackImageUrl = "https://example.test/art.jpg",
        fallbackEpisodeTitle = "حلقة",
    )

    private fun parse(name: String, feedSource: FeedSource = source): FeedResult =
        parser.parse(fixture(name), feedSource, fetchedAt)

    private fun feed(name: String, feedSource: FeedSource = source): PodcastFeed {
        val result = parse(name, feedSource)
        return when (result) {
            is FeedResult.Ok -> result.feed
            is FeedResult.Malformed -> result.feed
            else -> throw AssertionError("expected a feed from $name but got $result")
        }
    }

    @Test
    fun `minimal rss gives one playable episode`() {
        val result = parse("rss_minimal.xml")
        assertTrue(result is FeedResult.Ok)
        val feed = (result as FeedResult.Ok).feed
        assertEquals("فنجان", feed.show.title)
        assertEquals("985515827", feed.show.id)
        assertEquals(1, feed.episodes.size)
        val episode = feed.episodes.single()
        assertEquals("الحلقة الأولى", episode.title)
        assertEquals("https://example.test/audio/1.mp3", episode.audioUrl)
        assertEquals("audio/mpeg", episode.mimeType)
        assertEquals(48_210_000L, episode.sizeBytes)
        assertNull("a feed without a duration must not invent one", episode.duration)
        assertEquals(Instant.parse("2026-04-05T03:00:50Z"), episode.publishedAt)
    }

    @Test
    fun `every duration shape the wild uses reads the same`() {
        val episodes = feed("rss_durations.xml").episodes.associateBy { it.title }
        assertEquals(Duration.ofSeconds(3753), episodes["ساعة وثلاث دقائق"]?.duration)
        assertEquals(Duration.ofSeconds(760), episodes["اثنتا عشرة دقيقة"]?.duration)
        assertEquals(Duration.ofSeconds(3753), episodes["ثوان"]?.duration)
        assertEquals(Duration.ofSeconds(3753), episodes["ثوان وكسر"]?.duration)
        assertNull(episodes["بلا مدة"]?.duration)
    }

    @Test
    fun `dates arrive with an offset, with GMT, as iso, or not at all`() {
        val episodes = feed("rss_dates.xml").episodes.associateBy { it.title }
        assertEquals(Instant.parse("2026-12-01T07:15:00Z"), episodes["إزاحة رقمية"]?.publishedAt)
        assertEquals(Instant.parse("2026-12-02T21:45:00Z"), episodes["جرينتش"]?.publishedAt)
        assertEquals(Instant.parse("2026-12-03T08:00:00Z"), episodes["أيزو"]?.publishedAt)
        assertNull(episodes["بلا تاريخ"]?.publishedAt)
        assertEquals("an undated episode sorts last", "بلا تاريخ", feed("rss_dates.xml").episodes.last().title)
    }

    @Test
    fun `explicit is read from the loose values feeds actually send`() {
        assertFalse(feed("rss_explicit_false.xml").show.explicit)
        assertTrue(feed("rss_explicit_yes.xml").show.explicit)
        assertEquals(ShowType.SERIAL, feed("rss_explicit_yes.xml").show.type)
        assertEquals(ShowType.EPISODIC, feed("rss_minimal.xml").show.type)
    }

    @Test
    fun `a missing guid falls back to the audio url and stays stable`() {
        val first = feed("rss_no_guid.xml").episodes.map { it.id }
        val second = feed("rss_no_guid.xml").episodes.map { it.id }
        assertEquals(first, second)
        assertEquals(2, first.size)
        assertTrue(first.none { it.startsWith("https://") })
        assertEquals(32, first.first().length)
    }

    @Test
    fun `a relative enclosure is resolved against the feed`() {
        val episode = feed("rss_relative_enclosure.xml").episodes.single()
        assertEquals("https://example.test/audio/1.mp3", episode.audioUrl)
    }

    @Test
    fun `a plain http enclosure is kept, because many Arabic streams are http only`() {
        val episode = feed("rss_http_enclosure.xml").episodes.single()
        assertEquals("http://example.test/plain.mp3", episode.audioUrl)
    }

    @Test
    fun `an item without audio is dropped, not treated as an error`() {
        val result = parse("rss_no_enclosure.xml")
        assertTrue(result is FeedResult.Ok)
        val feed = (result as FeedResult.Ok).feed
        assertEquals(1, feed.episodes.size)
        assertEquals("بصوت", feed.episodes.single().title)
    }

    @Test
    fun `html in titles and descriptions becomes plain text, entities decoded once`() {
        val feed = feed("rss_html_in_text.xml")
        assertEquals("فنجان & قهوة", feed.show.title)
        val episode = feed.episodes.single()
        assertEquals("حلقة مهمة & مختلفة", episode.title)
        val description = episode.description.orEmpty()
        assertTrue(description.contains("نص عربي"))
        assertTrue(description.contains("سطر آخر"))
        assertFalse("script bodies must not survive", description.contains("alert"))
        assertFalse(description.contains("<p>"))
    }

    @Test
    fun `duplicate guids collapse to one episode`() {
        assertEquals(1, feed("rss_duplicate_guids.xml").episodes.size)
    }

    @Test
    fun `a date in the future is clamped rather than trusted`() {
        val episode = feed("rss_future_date.xml").episodes.single()
        assertEquals(fetchedAt, episode.publishedAt)
    }

    @Test
    fun `an atom feed is read with the same ladder`() {
        val feed = feed("rss_atom.xml")
        assertEquals("أتوم", feed.show.title)
        val episode = feed.episodes.single()
        assertEquals("حلقة أتوم", episode.title)
        assertEquals("https://example.test/atom.mp3", episode.audioUrl)
        assertEquals(Instant.parse("2026-11-20T10:00:00Z"), episode.publishedAt)
        assertEquals("urn:uuid:1", episode.id)
    }

    @Test
    fun `an html error page is not a feed`() {
        assertTrue(parse("html_error_page.xml") is FeedResult.NotAFeed)
    }

    @Test
    fun `a truncated feed keeps the episodes it did contain`() {
        val result = parse("truncated.xml")
        assertTrue(result is FeedResult.Malformed)
        val feed = (result as FeedResult.Malformed).feed
        assertEquals(1, feed.episodes.size)
        assertEquals("وصلت", feed.episodes.single().title)
    }

    @Test
    fun `a blank channel still produces a show with a title`() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel>
              <item><title>حلقة</title><enclosure url="https://example.test/x.mp3"/></item>
            </channel></rss>""".toByteArray()
        val result = parser.parse(
            xml,
            FeedSource("https://example.test/blank.rss", fallbackTitle = "بودكاست"),
            fetchedAt,
        )
        val feed = (result as FeedResult.Ok).feed
        assertEquals("بودكاست", feed.show.title)
        assertEquals("https://example.test/blank.rss", feed.show.id)
    }

    @Test
    fun `a feed with no playable items is empty, not broken`() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel><title>فارغ</title></channel></rss>""".toByteArray()
        val result = parser.parse(xml, source, fetchedAt)
        assertTrue(result is FeedResult.EmptyFeed)
    }

    @Test
    fun `a body over the cap is refused before it is parsed`() {
        val parser = PodcastFeedParser(FeedLimits(maxBytes = 32))
        val result = parser.parse(fixture("rss_minimal.xml"), source, fetchedAt)
        assertTrue(result is FeedResult.FeedTooLarge)
        assertEquals(32, (result as FeedResult.FeedTooLarge).cap)
    }

    @Test
    fun `only the newest items are kept, and the feed says it was truncated`() {
        val parser = PodcastFeedParser(FeedLimits(maxItems = 3))
        val items = (1..8).joinToString("") { index ->
            "<item><title>حلقة $index</title>" +
                "<pubDate>Mon, 0$index Dec 2026 10:00:00 GMT</pubDate>" +
                "<enclosure url=\"https://example.test/$index.mp3\"/></item>"
        }
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel><title>كثير</title>$items</channel></rss>""".toByteArray()
        val result = parser.parse(xml, source, fetchedAt)
        val feed = (result as FeedResult.Ok).feed
        assertEquals(3, feed.episodes.size)
        assertEquals("حلقة 8", feed.episodes.first().title)
        assertTrue(feed.truncated)
    }

    @Test
    fun `windows-1256 arabic decodes when the declaration says so`() {
        val body = """<?xml version="1.0" encoding="windows-1256"?>
            <rss version="2.0"><channel><title>بودكاست قديم</title>
            <item><title>حلقة</title><enclosure url="https://example.test/w.mp3"/></item>
            </channel></rss>"""
        val bytes = body.toByteArray(charset("windows-1256"))
        val result = parser.parse(bytes, source, fetchedAt)
        val feed = (result as FeedResult.Ok).feed
        assertEquals("بودكاست قديم", feed.show.title)
        assertNotNull(feed.episodes.single().title)
    }

    private fun fixture(name: String): ByteArray =
        javaClass.classLoader!!.getResourceAsStream("feeds/$name")!!.readBytes()

    @Test
    fun readsTheTranscriptsAPublisherShips() {
        val parsed = feed("transcripts.rss")
        val withTranscripts = parsed.episodes.first { it.title.startsWith("سيفار") }

        assertEquals(2, withTranscripts.transcripts.size)
        assertEquals("https://transcript-files.example.invalid/ep1.srt", withTranscripts.transcripts[0].url)
        assertEquals("application/x-subrip", withTranscripts.transcripts[0].mimeType)
        assertEquals("text/plain", withTranscripts.transcripts[1].mimeType)
        assertEquals("ar", withTranscripts.transcripts[1].language)

        // An episode with no transcript tag is normal, not an error: the player says so plainly.
        val without = parsed.episodes.first { it.title.startsWith("حلقة") }
        assertTrue(without.transcripts.isEmpty())
    }
}
