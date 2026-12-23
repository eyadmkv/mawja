package com.eyadmkv.mawja

import com.eyadmkv.mawja.core.ui.component.waveBars
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The wave's resting state.
 *
 * A station that did not play used to draw every bar at the 6% floor, which is a row of dots under
 * the station name: he read it as a seek bar that had lost its track. The rule now is that a wave
 * with nothing to show draws nothing.
 */
class WaveRestStateTest {

    @Test
    fun `a station with no audio draws no bars`() {
        val bars = waveBars(FloatArray(24), playing = false, count = 24)
        assertEquals(emptyList<Float>(), bars)
    }

    @Test
    fun `a station that failed before a byte was decoded draws no bars`() {
        // What the phone actually holds when the platform refuses the stream: levels that never
        // moved off zero.
        val bars = waveBars(FloatArray(48) { 0f }, playing = false, count = 32)
        assertTrue(bars.isEmpty())
    }

    @Test
    fun `a paused station keeps the shape it had instead of collapsing`() {
        val levels = FloatArray(32) { 0.5f }
        val bars = waveBars(levels, playing = false, count = 32)
        assertEquals(32, bars.size)
        assertTrue("every bar should keep its height", bars.all { it > 0.1f })
    }

    @Test
    fun `playing reads the newest levels`() {
        val levels = floatArrayOf(0.1f, 0.2f, 0.9f)
        val bars = waveBars(levels, playing = true, count = 3)
        assertEquals(listOf(0.1f, 0.2f, 0.9f), bars)
    }

    @Test
    fun `no room means no bars`() {
        assertTrue(waveBars(floatArrayOf(0.5f), playing = true, count = 0).isEmpty())
    }
}
