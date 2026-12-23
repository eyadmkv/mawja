package com.eyadmkv.mawja.core.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The difference between a station that is off air and one whose request went wrong.
 *
 * The off-air body was taken from the live service on 23 December 2026, for إذاعة صوت العرب: the
 * metadata answers 200 with `live_public_status: "unprogrammed"`, an `error` of "Channel offline"
 * and no `qualities` at all. The on-air body is the same call for the stations next to it.
 */
class BroadcastOffAirTest {

    @Test
    fun `a live video that is not broadcasting is off air`() {
        assertTrue(broadcastIsOffAir(OFF_AIR))
    }

    @Test
    fun `a live video that is broadcasting is not off air`() {
        assertFalse(broadcastIsOffAir(ON_AIR))
    }

    @Test
    fun `a configuration that could not be read is not called off air`() {
        assertFalse(broadcastIsOffAir(null))
        assertFalse(broadcastIsOffAir("not json"))
    }

    @Test
    fun `an off-air station fails with a reason that says so`() = runTest {
        val resolver = BroadcastResolver(
            configuration = { OFF_AIR },
            master = { "" },
            browser = SilentBrowser(),
        )

        val failure = runCatching { resolver.resolve(VIDEO_ID) }.exceptionOrNull()

        assertTrue(failure is BroadcastUnavailable)
        assertTrue((failure as BroadcastUnavailable).offAir)
        assertTrue(failure.message.orEmpty().contains("off air"))
    }

    @Test
    fun `a station that is on air but unplayable is not called off air`() = runTest {
        val resolver = BroadcastResolver(
            configuration = { ON_AIR },
            master = { "" },
            browser = SilentBrowser(),
        )

        val failure = runCatching { resolver.resolve(VIDEO_ID) }.exceptionOrNull() as BroadcastUnavailable

        assertFalse(failure.offAir)
        assertEquals(false, failure.message.orEmpty().contains("off air"))
    }

    /** A browser that answers nothing, so resolution has to fail on the configuration alone. */
    private class SilentBrowser : BroadcastBrowser {
        override suspend fun manifest(metadataUrl: String) =
            BrowserAnswer(reason = "the browser was not answered")

        override suspend fun document(url: String) =
            BrowserAnswer(reason = "the master was not answered")
    }

    private companion object {
        const val VIDEO_ID = "x8n6dqq"

        const val OFF_AIR = """
            {"id":"x8n6dqq","live_public_status":"unprogrammed","thumbnails":{"60":"https://s1.dmcdn.net/v/V9o8I1hA6C3ufXAJf/x60"},
             "error":{"title":"Channel offline.","code":"DM003","status_code":403}}
        """

        const val ON_AIR = """
            {"id":"x8n6dt3","live_public_status":"on_air",
             "qualities":{"auto":[{"type":"application/x-mpegURL","url":"https://cdndirector.dailymotion.com/cdn/live/video/x8n6dt3.m3u8?sec=abc"}]}}
        """
    }
}
