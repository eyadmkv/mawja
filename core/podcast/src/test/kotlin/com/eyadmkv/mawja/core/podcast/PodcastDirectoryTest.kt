package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The directory client against payloads shaped like the live ones, and against the ways Apple
 * fails: a throttle, an HTML page, an empty body, a network that is not there.
 */
class PodcastDirectoryTest {

    private val requests = mutableListOf<String>()

    private fun directory(
        responses: Map<String, String> = emptyMap(),
        failWith: (String) -> Exception? = { null },
    ): PodcastDirectory {
        val http = object : HttpSource {
            override fun get(url: String): ByteArray {
                requests.add(url)
                failWith(url)?.let { throw it }
                val body = responses.entries.firstOrNull { url.startsWith(it.key) }?.value
                    ?: throw IllegalStateException("no fixture for $url")
                return body.toByteArray()
            }
        }
        return PodcastDirectory(http)
    }

    private fun <T> DirectoryResult<T>.value(): T = when (this) {
        is DirectoryResult.Ok -> value
        is DirectoryResult.Failed -> throw AssertionError("expected a result but got $this")
    }

    private fun <T> DirectoryResult<T>.failure(): DirectoryResult.Failed = when (this) {
        is DirectoryResult.Failed -> this
        is DirectoryResult.Ok -> throw AssertionError("expected a failure but got $this")
    }

    private val searchJson = """
        {"resultCount":2,"results":[
          {"wrapperType":"track","kind":"podcast","collectionId":985515827,
           "collectionName":"فنجان مع عبدالرحمن أبومالح","artistName":"ثمانية/ thmanyah",
           "feedUrl":"https://files.hosting.thmanyah.com/podcasts/89/rss-feed.rss",
           "artworkUrl600":"https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/fa/cf/81/x.jpg/600x600bb.jpg",
           "artworkUrl100":"https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/fa/cf/81/x.jpg/100x100bb.jpg",
           "trackCount":364,"primaryGenreName":"Society & Culture","country":"EGY"},
          {"wrapperType":"track","kind":"podcast","collectionId":1847596356,
           "collectionName":"El Daheeh - الدحيح","artistName":"Global Digital Media",
           "feedUrl":"https://feeds.simplecast.com/97g_Tzxn",
           "artworkUrl600":"https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/5d/1f/f4/y.jpg/600x600bb.jpg",
           "trackCount":375,"primaryGenreName":"Education"}
        ]}
    """.trimIndent()

    private val chartJson = """
        {"feed":{"title":"Top Shows","country":"eg","updated":"Thu, 17 Dec 2026 19:35:55 +0000",
          "results":[
            {"artistName":"Global Digital Media","id":"1847596356","name":"El Daheeh - الدحيح",
             "kind":"podcasts",
             "artworkUrl100":"https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/5d/1f/f4/y.jpg/100x100bb.png",
             "genres":[{"genreId":"1304","name":"Education","url":"https://itunes.apple.com/eg/genre/id1304"}],
             "url":"https://podcasts.apple.com/eg/podcast/el-daheeh/id1847596356"}
          ]}}
    """.trimIndent()

    private val episodesChartJson = """
        {"feed":{"title":"Trending Episodes","country":"eg","results":[
          {"artistName":"Anas Bukhash","id":"1000807684278",
           "name":"#ABtalks with Aya Samaha | Chapter 272",
           "kind":"podcast-episodes",
           "artworkUrl100":"https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/79/02/a7/z.jpg/100x100bb.png",
           "url":"https://podcasts.apple.com/eg/podcast/abtalks/id1456108932?i=1000807684278"}
        ]}}
    """.trimIndent()

    private fun searchDirectory() = directory(mapOf("https://itunes.apple.com/search" to searchJson))

    @Test
    fun `search maps a show and its feed`() {
        val shows = searchDirectory().search("فنجان", "eg").value()
        assertEquals(2, shows.size)
        val finjan = shows.first()
        assertEquals("985515827", finjan.id)
        assertEquals("فنجان مع عبدالرحمن أبومالح", finjan.title)
        assertEquals("ثمانية/ thmanyah", finjan.author)
        assertEquals("https://files.hosting.thmanyah.com/podcasts/89/rss-feed.rss", finjan.feedUrl)
        assertEquals(364, finjan.episodeCount)
        assertEquals("Society & Culture", finjan.primaryGenre)
        assertEquals(null, finjan.description)
    }

    @Test
    fun `search builds the documented query and asks for no more than the real cap`() {
        searchDirectory().search("فنجان قهوة", "EG", limit = 500)
        val url = requests.single()
        assertTrue(url, url.startsWith("https://itunes.apple.com/search?"))
        assertTrue(url, url.contains("term=%D9%81%D9%86%D8%AC%D8%A7%D9%86%20%D9%82%D9%87%D9%88%D8%A9"))
        assertTrue(url, url.contains("media=podcast"))
        assertTrue(url, url.contains("entity=podcast"))
        assertTrue(url, url.contains("country=eg"))
        assertTrue("limit is clamped to the real cap", url.contains("limit=100"))
    }

    @Test
    fun `an empty term makes no request at all`() {
        val directory = directory()
        assertTrue(directory.search("   ", "eg").value().isEmpty())
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `a chart row has no feed url and is mapped anyway`() {
        val shows = directory(
            mapOf("https://rss.applemarketingtools.com/api/v2/eg/podcasts/top/50/podcasts.json" to chartJson),
        ).topShows("eg", limit = 50).value()
        val show = shows.single()
        assertEquals("1847596356", show.id)
        assertEquals("El Daheeh - الدحيح", show.title)
        assertEquals(null, show.feedUrl)
        assertEquals("Education", show.primaryGenre)
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/5d/1f/f4/y.jpg/600x600bb.jpg", show.imageUrl)
    }

    @Test
    fun `trending episodes keep their show id so the row can open the show`() {
        val episodes = directory(
            mapOf("https://rss.applemarketingtools.com/api/v2/eg/podcasts/top/25/podcast-episodes.json" to episodesChartJson),
        ).trendingEpisodes("eg", limit = 25).value()
        val episode = episodes.single()
        assertEquals("1000807684278", episode.episodeId)
        assertEquals("1456108932", episode.showId)
        assertEquals("#ABtalks with Aya Samaha | Chapter 272", episode.title)
        assertEquals("Anas Bukhash", episode.showName)
    }

    @Test
    fun `lookup asks for every id in one call`() {
        searchDirectory().lookup(listOf("985515827", "1847596356", "985515827"), "eg")
        val url = requests.single()
        assertTrue(url, url.contains("id=985515827,1847596356"))
        assertTrue(url, url.contains("entity=podcast"))
    }

    @Test
    fun `genre browse uses the genre index attribute`() {
        searchDirectory().browseGenre("Education", "sa")
        val url = requests.single()
        assertTrue(url, url.contains("attribute=genreIndex"))
        assertTrue(url, url.contains("term=Education"))
    }

    @Test
    fun `an html page instead of json is a bad response, not a crash`() {
        val directory = directory(mapOf("https://itunes.apple.com/search" to "<html>blocked</html>"))
        assertEquals(DirectoryResult.Reason.BAD_RESPONSE, directory.search("anything", "eg").failure().reason)
    }

    @Test
    fun `plain text instead of json is a bad response`() {
        val directory = directory(mapOf("https://itunes.apple.com/search" to "hello"))
        assertEquals(DirectoryResult.Reason.BAD_RESPONSE, directory.search("anything", "eg").failure().reason)
    }

    @Test
    fun `an empty body is a bad response`() {
        val directory = directory(mapOf("https://itunes.apple.com/search" to ""))
        assertEquals(DirectoryResult.Reason.BAD_RESPONSE, directory.search("anything", "eg").failure().reason)
    }

    @Test
    fun `a throttle is its own reason, because it means wait rather than fail`() {
        val directory = directory(failWith = { HttpFailure(403) })
        assertEquals(DirectoryResult.Reason.THROTTLED, directory.search("x", "eg").failure().reason)
        assertEquals(DirectoryResult.Reason.THROTTLED, directory.topShows("eg").failure().reason)
    }

    @Test
    fun `too many requests is a throttle as well`() {
        val directory = directory(failWith = { HttpFailure(429) })
        assertEquals(DirectoryResult.Reason.THROTTLED, directory.search("x", "eg").failure().reason)
    }

    @Test
    fun `a dead host is unavailable`() {
        val directory = directory(failWith = { HttpFailure(503) })
        assertEquals(DirectoryResult.Reason.UNAVAILABLE, directory.search("x", "eg").failure().reason)
    }

    @Test
    fun `a network that is not there is unavailable`() {
        val directory = directory(failWith = { java.io.IOException("no route to host") })
        assertEquals(DirectoryResult.Reason.UNAVAILABLE, directory.search("x", "eg").failure().reason)
    }

    @Test
    fun `a chart that answers with html is a bad response`() {
        val directory = directory(
            mapOf("https://rss.applemarketingtools.com/api/v2/eg/podcasts/top/100/podcasts.json" to "<!DOCTYPE html><html>"),
        )
        assertEquals(DirectoryResult.Reason.BAD_RESPONSE, directory.topShows("eg").failure().reason)
    }

    @Test
    fun `artwork is asked for at the size the layout needs, as jpeg`() {
        val png = "https://is1-ssl.mzstatic.com/image/thumb/x/y.jpg/100x100bb.png"
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/x/y.jpg/600x600bb.jpg", PodcastDirectory.artworkAt(png, 600))
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/x/y.jpg/200x200bb.jpg", PodcastDirectory.artworkAt(png, 200))
        assertEquals(null, PodcastDirectory.artworkAt(null, 600))
        assertEquals(null, PodcastDirectory.artworkAt("  ", 600))
    }
}
