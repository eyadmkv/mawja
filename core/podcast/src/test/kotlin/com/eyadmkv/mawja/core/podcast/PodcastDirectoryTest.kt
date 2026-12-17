package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The directory client against payloads shaped like the live ones: the field names, the absence of
 * `feedUrl` in a chart row, and the artwork path that carries its size.
 */
class PodcastDirectoryTest {

    private val requests = mutableListOf<String>()

    private fun directory(responses: Map<String, String>): PodcastDirectory {
        val http = object : HttpSource {
            override fun get(url: String): ByteArray {
                requests.add(url)
                val body = responses.entries.firstOrNull { url.startsWith(it.key) }?.value
                    ?: throw IllegalStateException("no fixture for $url")
                return body.toByteArray()
            }
        }
        return PodcastDirectory(http)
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

    @Test
    fun `search maps a show and its feed`() {
        val shows = directory(mapOf("https://itunes.apple.com/search" to searchJson))
            .search("فنجان", "eg")
        assertEquals(2, shows.size)
        val finjan = shows.first()
        assertEquals("985515827", finjan.id)
        assertEquals("فنجان مع عبدالرحمن أبومالح", finjan.title)
        assertEquals("ثمانية/ thmanyah", finjan.author)
        assertEquals("https://files.hosting.thmanyah.com/podcasts/89/rss-feed.rss", finjan.feedUrl)
        assertEquals(364, finjan.episodeCount)
        assertEquals("Society & Culture", finjan.primaryGenre)
        assertNull("a search result has no episodes until its feed is read", finjan.description)
    }

    @Test
    fun `search builds the documented query and asks for no more than the real cap`() {
        directory(mapOf("https://itunes.apple.com/search" to searchJson)).search("فنجان قهوة", "EG", limit = 500)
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
        val directory = directory(emptyMap())
        assertTrue(directory.search("   ", "eg").isEmpty())
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `a chart row has no feed url and is mapped anyway`() {
        val shows = directory(
            mapOf("https://rss.applemarketingtools.com/api/v2/eg/podcasts/top/50/podcasts.json" to chartJson),
        ).topShows("eg", limit = 50)
        val show = shows.single()
        assertEquals("1847596356", show.id)
        assertEquals("El Daheeh - الدحيح", show.title)
        assertNull("the chart does not carry feeds; the lookup does", show.feedUrl)
        assertEquals("Education", show.primaryGenre)
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/5d/1f/f4/y.jpg/600x600bb.jpg", show.imageUrl)
    }

    @Test
    fun `trending episodes keep their show id so the row can open the show`() {
        val episodes = directory(
            mapOf("https://rss.applemarketingtools.com/api/v2/eg/podcasts/top/25/podcast-episodes.json" to episodesChartJson),
        ).trendingEpisodes("eg", limit = 25)
        val episode = episodes.single()
        assertEquals("1000807684278", episode.episodeId)
        assertEquals("1456108932", episode.showId)
        assertEquals("#ABtalks with Aya Samaha | Chapter 272", episode.title)
        assertEquals("Anas Bukhash", episode.showName)
    }

    @Test
    fun `lookup asks for every id in one call`() {
        directory(mapOf("https://itunes.apple.com/lookup" to searchJson)).lookup(listOf("985515827", "1847596356", "985515827"), "eg")
        val url = requests.single()
        assertTrue(url, url.contains("id=985515827,1847596356"))
        assertTrue(url, url.contains("entity=podcast"))
    }

    @Test
    fun `genre browse uses the genre index attribute`() {
        directory(mapOf("https://itunes.apple.com/search" to searchJson)).browseGenre("Education", "sa")
        val url = requests.single()
        assertTrue(url, url.contains("attribute=genreIndex"))
        assertTrue(url, url.contains("term=Education"))
    }

    @Test
    fun `a body that is not json is an empty list, not a crash`() {
        val directory = directory(mapOf("https://itunes.apple.com/search" to "<html>blocked</html>"))
        assertTrue(directory.search("anything", "eg").isEmpty())
    }

    @Test
    fun `artwork is asked for at the size the layout needs, as jpeg`() {
        val png = "https://is1-ssl.mzstatic.com/image/thumb/x/y.jpg/100x100bb.png"
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/x/y.jpg/600x600bb.jpg", PodcastDirectory.artworkAt(png, 600))
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/x/y.jpg/200x200bb.jpg", PodcastDirectory.artworkAt(png, 200))
        assertNull(PodcastDirectory.artworkAt(null, 600))
        assertNull(PodcastDirectory.artworkAt("  ", 600))
    }
}
