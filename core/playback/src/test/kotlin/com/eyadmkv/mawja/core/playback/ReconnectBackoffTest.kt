package com.eyadmkv.mawja.core.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class ReconnectBackoffTest {
    @Test
    fun doublesThenCapsThenStops() {
        assertEquals(listOf(null, 1_000L, 2_000L, 4_000L, 8_000L, 8_000L, null), (0..6).map(ReconnectBackoff::delayMs))
    }
}
