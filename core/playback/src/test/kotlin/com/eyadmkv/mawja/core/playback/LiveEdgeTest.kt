package com.eyadmkv.mawja.core.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveEdgeTest {

    @Test
    fun neverLeftLiveEdgeIsNotStale() {
        assertFalse(LiveEdge.isStale(nowMs = 60_000, leftLiveEdgeAtMs = null))
    }

    @Test
    fun quickPauseIsNotStale() {
        assertFalse(LiveEdge.isStale(nowMs = 2_000, leftLiveEdgeAtMs = 1_000))
    }

    @Test
    fun pauseAtTheToleranceIsStillAccepted() {
        assertFalse(
            LiveEdge.isStale(
                nowMs = 1_000 + LiveEdge.TOLERANCE_MS,
                leftLiveEdgeAtMs = 1_000,
            )
        )
    }

    @Test
    fun oneMillisecondPastToleranceIsStale() {
        assertTrue(
            LiveEdge.isStale(
                nowMs = 1_001 + LiveEdge.TOLERANCE_MS,
                leftLiveEdgeAtMs = 1_000,
            )
        )
    }

    @Test
    fun longPauseIsStale() {
        assertTrue(LiveEdge.isStale(nowMs = 10 * 60_000, leftLiveEdgeAtMs = 1_000))
    }
}
