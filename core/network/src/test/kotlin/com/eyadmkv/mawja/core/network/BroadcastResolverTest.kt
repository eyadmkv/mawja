package com.eyadmkv.mawja.core.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The half of a broadcast that can be decided without a network: which attempt wins, what a refusal
 * looks like, and that a failure carries a reason instead of going quiet.
 *
 * The shape of every body here was taken from the live service on 20 December 2026.
 */
class BroadcastResolverTest {

    @Test
    fun `the app's own client is used when it is answered`() = runTest {
        val browser = FakeBrowser(manifestAnswer = BrowserAnswer(reason = "the browser should not be asked"))
        val resolver = BroadcastResolver(
            configuration = { CONFIGURATION },
            master = { MASTER },
            browser = browser,
        )

        val stream = resolver.resolve(VIDEO_ID)

        assertEquals(RENDITION, stream.url)
        assertEquals(ARTWORK, stream.artworkUrl)
        assertEquals(0, browser.manifestCalls)
    }

    @Test
    fun `the browser's manifest becomes the rendition the player gets`() = runTest {
        val resolver = BroadcastResolver(
            configuration = { CONFIGURATION },
            // The CDN refuses the app's own client: a 403 with an empty body behind it.
            master = { "" },
            browser = FakeBrowser(
                manifestAnswer = BrowserAnswer(manifest = MASTER, masterUrl = MASTER_URL),
            ),
        )

        val stream = resolver.resolve(VIDEO_ID)

        assertEquals(RENDITION, stream.url)
        assertEquals(ARTWORK, stream.artworkUrl)
    }

    @Test
    fun `a refused master is never read as a manifest`() = runTest {
        // This is the shape of the old failure: both clients hand back an empty body, and an empty
        // body read as a playlist is a station that does nothing at all.
        val resolver = BroadcastResolver(
            configuration = { CONFIGURATION },
            master = { "" },
            browser = FakeBrowser(
                manifestAnswer = BrowserAnswer(manifest = null, masterUrl = MASTER_URL, reason = "the manifest host answered HTTP 403"),
                documentAnswer = BrowserAnswer(manifest = null, reason = "the browser played the stream instead of showing it"),
            ),
        )

        val failure = runCatching { resolver.resolve(VIDEO_ID) }.exceptionOrNull()

        assertTrue(failure is BroadcastUnavailable)
        assertEquals(false, (failure as BroadcastUnavailable).message!!.contains(RENDITION))
    }

    @Test
    fun `every attempt that failed is named in the reason`() = runTest {
        val resolver = BroadcastResolver(
            configuration = { CONFIGURATION },
            master = { null },
            browser = FakeBrowser(
                manifestAnswer = BrowserAnswer(reason = "the manifest host answered HTTP 403"),
                documentAnswer = BrowserAnswer(reason = "the browser played the stream instead of showing it"),
            ),
        )

        val message = (runCatching { resolver.resolve(VIDEO_ID) }.exceptionOrNull() as BroadcastUnavailable).message

        assertTrue(message!!.contains("HTTP 403"))
        assertTrue(message.contains("the app's own request for the master was refused"))
        assertTrue(message.contains("played the stream instead of showing it"))
    }

    @Test
    fun `a broadcast that fails before the master is known still says why`() = runTest {
        val browser = FakeBrowser(manifestAnswer = BrowserAnswer(reason = "the browser did not answer within 12 s"))
        val resolver = BroadcastResolver(
            configuration = { null },
            master = { null },
            browser = browser,
        )

        val message = (runCatching { resolver.resolve(VIDEO_ID) }.exceptionOrNull() as BroadcastUnavailable).message

        assertTrue(message!!.contains("the player configuration could not be read"))
        assertTrue(message.contains("did not answer within 12 s"))
        assertTrue(message.contains("the master's address was never learned"))
        assertEquals(0, browser.documentCalls)
    }

    @Test
    fun `a manifest that is a playlist is an answer`() {
        val answer = readBrowserAnswer("""{"step":"manifest","status":200,"master":"$MASTER_URL","text":"#EXTM3U\n#EXT-X-VERSION:7"}""")

        assertEquals("#EXTM3U\n#EXT-X-VERSION:7", answer.manifest)
        assertEquals(MASTER_URL, answer.masterUrl)
    }

    @Test
    fun `a refused request is a reason, not an empty manifest`() {
        val answer = readBrowserAnswer("""{"step":"manifest","status":403,"master":"$MASTER_URL","text":""}""")

        assertNull(answer.manifest)
        assertEquals("the manifest host answered HTTP 403", answer.reason)
        assertEquals(MASTER_URL, answer.masterUrl)
    }

    @Test
    fun `a playlist behind an http error is the error, not a manifest`() {
        val answer = readBrowserAnswer(
            """{"step":"manifest","status":403,"master":"$MASTER_URL","text":"#EXTM3U\n#EXT-X-MEDIA:TYPE=AUDIO"}""",
        )

        assertNull(answer.manifest)
        assertEquals("the manifest host answered HTTP 403", answer.reason)
        assertEquals(MASTER_URL, answer.masterUrl)
    }

    @Test
    fun `a request that failed still hands on the master the page learned`() {
        val answer = readBrowserAnswer(
            """{"step":"fetch","error":"TypeError: Failed to fetch","master":"$MASTER_URL"}""",
        )

        assertNull(answer.manifest)
        assertEquals(MASTER_URL, answer.masterUrl)
        assertTrue(answer.reason!!.contains("TypeError: Failed to fetch"))
    }

    @Test
    fun `a request the browser refused is reported with what it said`() {
        val answer = readBrowserAnswer("""{"step":"fetch","error":"TypeError: Failed to fetch"}""")

        assertNull(answer.manifest)
        assertTrue(answer.reason!!.contains("TypeError: Failed to fetch"))
    }

    @Test
    fun `a page that played the stream has no manifest to give`() {
        val answer = readBrowserAnswer("""{"step":"document","text":""}""")

        assertNull(answer.manifest)
        assertEquals("the browser played the stream instead of showing it", answer.reason)
    }

    @Test
    fun `a page that showed something else is not a manifest`() {
        val answer = readBrowserAnswer("""{"step":"document","text":"<html>Access Denied</html>"}""")

        assertNull(answer.manifest)
        assertEquals("the browser showed something that is not a playlist", answer.reason)
    }

    @Test
    fun `a configuration that names no stream is its own reason`() {
        val answer = readBrowserAnswer("""{"step":"configuration","status":200}""")

        assertEquals("the player configuration named no stream", answer.reason)
    }

    @Test
    fun `an answer that is not json is a reason too`() {
        assertEquals("the browser gave no readable answer", readBrowserAnswer("not json").reason)
    }

    @Test
    fun `only a playlist counts as a playlist`() {
        assertEquals("#EXTM3U\n#EXT-X-MEDIA:TYPE=AUDIO", playlistOrNull("  #EXTM3U\n#EXT-X-MEDIA:TYPE=AUDIO  "))
        assertNull(playlistOrNull(""))
        assertNull(playlistOrNull("   "))
        assertNull(playlistOrNull(null))
        assertNull(playlistOrNull("https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8?sec=abc"))
        assertNull(playlistOrNull("<html><body>403 Forbidden</body></html>"))
    }

    private class FakeBrowser(
        private val manifestAnswer: BrowserAnswer = BrowserAnswer(reason = "not asked"),
        private val documentAnswer: BrowserAnswer = BrowserAnswer(reason = "not asked"),
    ) : BroadcastBrowser {
        var manifestCalls = 0
        var documentCalls = 0

        override suspend fun manifest(metadataUrl: String): BrowserAnswer {
            manifestCalls++
            return manifestAnswer
        }

        override suspend fun document(url: String): BrowserAnswer {
            documentCalls++
            return documentAnswer
        }
    }

    private companion object {
        const val VIDEO_ID = "x8n6dt3"
        const val MASTER_URL = "https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8?sec=abc"
        const val ARTWORK = "https://s2.dmcdn.net/v/b/x480"
        const val RENDITION = "https://live.example.net/sec2(token)/dm/010/3/x8n6dt3/s/live-aac-128.m3u8"

        val CONFIGURATION = """
            {"id":"x8n6dt3","mode":"live","live_public_status":"on_air",
             "thumbnails":{"60":"https://s1.dmcdn.net/v/a/x60","480":"$ARTWORK"},
             "qualities":{"auto":[{"type":"application/x-mpegURL","url":"$MASTER_URL"}]}}
        """.trimIndent()

        /** The shape of the master Dailymotion served for this channel, in December 2026. */
        val MASTER = """
            #EXTM3U
            #EXT-X-VERSION:7
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="group_A1",NAME="und",DEFAULT=YES,CHANNELS="2",URI="https://live.example.net/sec2(token)/dm/010/3/x8n6dt3/s/live-aac-64.m3u8#cell=lcf-eu-north-1b"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="group_A2",NAME="und",DEFAULT=YES,CHANNELS="2",URI="https://live.example.net/sec2(token)/dm/010/3/x8n6dt3/s/live-aac-128.m3u8#cell=lcf-eu-north-1b"
            #EXT-X-STREAM-INF:BANDWIDTH=475136,RESOLUTION=320x240,CODECS="avc1.42000d,mp4a.40.5",NAME="240",AUDIO="group_A1"
            https://live.example.net/sec2(token)/dm/010/3/x8n6dt3/s/live-240.m3u8#cell=lcf-eu-north-1b
        """.trimIndent()
    }
}
