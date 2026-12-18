package com.eyadmkv.mawja.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The two things that can be decided without a network: which URL the configuration names, and
 * which rendition of it a radio app should play.
 */
class BroadcastSourceTest {

    @Test
    fun `the master manifest is the hls entry of the configuration`() {
        val configuration = """
            {"id":"x8n6dt3","title":"البرنامج العام","mode":"live",
             "qualities":{"auto":[{"type":"application/x-mpegURL","url":"https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8?sec=abc"}]}}
        """.trimIndent()

        assertEquals(
            "https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8?sec=abc",
            masterManifestUrl(configuration),
        )
    }

    @Test
    fun `a configuration with no hls entry names no master`() {
        assertNull(masterManifestUrl("""{"id":"x8n6dt3","qualities":{"auto":[]}}"""))
        assertNull(masterManifestUrl("not json at all"))
    }

    @Test
    fun `the configuration asked for is the one for that video`() {
        assertEquals(
            "https://www.dailymotion.com/player/metadata/video/x8n6dqq" +
                "?embedder=https%3A%2F%2Fwww.maspero.eg",
            BroadcastSource.metadataUrl("x8n6dqq"),
        )
    }

    @Test
    fun `the broadcaster's largest published frame is the artwork`() {
        val configuration = """
            {"thumbnails":{"60":"https://s1.dmcdn.net/v/a/x60","480":"https://s2.dmcdn.net/v/b/x480"}}
        """.trimIndent()

        assertEquals("https://s2.dmcdn.net/v/b/x480", broadcastArtworkUrl(configuration))
    }

    @Test
    fun `a configuration with no frames has no artwork`() {
        assertNull(broadcastArtworkUrl("""{"id":"x8n6dt3"}"""))
    }

    @Test
    fun `the loudest audio-only rendition is the one to play`() {
        assertEquals(
            "https://live.example.net/sec2(token)/dm/010/3/x8n6dt3/s/live-aac-128.m3u8",
            audioRendition(MASTER, "https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8"),
        )
    }

    @Test
    fun `the cache fragment is dropped from the rendition`() {
        val chosen = audioRendition(MASTER, "https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8")
        assertEquals(false, chosen!!.contains("#"))
    }

    @Test
    fun `a master with no audio group has no rendition to play`() {
        val videoOnly = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=475136,RESOLUTION=320x240,CODECS="avc1.42000d,mp4a.40.5"
            https://live.example.net/video-240.m3u8
        """.trimIndent()

        assertNull(audioRendition(videoOnly, "https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8"))
    }

    @Test
    fun `a relative rendition is resolved against the playlist that named it`() {
        assertEquals(
            "https://cdn.example.net/cdn/live/video/audio.m3u8",
            absoluteUrl("audio.m3u8", "https://cdn.example.net/cdn/live/video/master.m3u8?sec=abc"),
        )
    }

    private companion object {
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
