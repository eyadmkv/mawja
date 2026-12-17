package com.eyadmkv.mawja.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserServersTest {

    private fun servers(vararg urls: String) = RadioBrowserServers { urls.toList() }

    @Test
    fun rotatesThroughEveryKnownServerAndWraps() {
        val rotation = servers("https://a", "https://b", "https://c")
        val first = rotation.current()
        val seen = buildSet {
            add(first)
            repeat(2) { add(rotation.rotate()) }
        }
        assertEquals(3, seen.size)

        // One more rotate lands back on where we started.
        rotation.rotate()
        assertEquals(first, rotation.current())
    }

    @Test
    fun fallsBackWhenResolutionFindsNothing() {
        val rotation = RadioBrowserServers { emptyList() }
        assertEquals(RadioBrowserServers.FALLBACK_SERVER, rotation.current())
    }

    @Test
    fun keepsEveryResolvedServer() {
        val rotation = servers("https://a", "https://a", "https://b")
        assertEquals(2, rotation.knownServers().size)
        assertTrue(rotation.knownServers().all { it.startsWith("https://") })
    }
}
