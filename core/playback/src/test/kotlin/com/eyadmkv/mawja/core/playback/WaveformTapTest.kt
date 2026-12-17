package com.eyadmkv.mawja.core.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tap sits in the audio path, so it must be transparent: the same bytes come out that went in,
 * and the levels it reports are the level of the audio it saw. If this test fails the app has no
 * sound, which is exactly what it is here to prevent.
 */
@OptIn(UnstableApi::class)
class WaveformTapTest {

    private fun pcm(samples: Int, sampleRate: Int = 8000, amplitude: Double = 0.5): ByteBuffer {
        val buffer = ByteBuffer.allocate(samples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (index in 0 until samples) {
            val value = (sin(2 * PI * 440 * index / sampleRate) * amplitude * Short.MAX_VALUE).toInt()
            buffer.putShort(value.toShort())
        }
        buffer.flip()
        return buffer
    }

    @Test
    fun passesTheAudioThroughUnchanged() {
        val tap = WaveformTap { }
        tap.configure(AudioFormat(8000, 1, C.ENCODING_PCM_16BIT))

        val input = pcm(samples = 800)
        val expected = ByteArray(input.remaining()).also { input.duplicate().get(it) }

        tap.queueInput(input)

        val output = tap.output
        assertTrue("the tap produced no output", output.remaining() > 0)
        val actual = ByteArray(output.remaining()).also { output.get(it) }
        assertArrayEquals(expected, actual)
        tap.reset()
    }

    @Test
    fun reportsOneLevelPerWindow() {
        val levels = mutableListOf<Float>()
        val tap = WaveformTap(windowMs = 10) { levels.add(it) }
        tap.configure(AudioFormat(8000, 1, C.ENCODING_PCM_16BIT))

        // 800 samples at 8 kHz is 100 ms, so ten 10 ms windows.
        tap.queueInput(pcm(samples = 800))

        assertEquals(10, levels.size)
        assertTrue("levels should be positive for a tone", levels.all { it > 0.2f })
        tap.reset()
    }

    @Test
    fun silenceReportsZero() {
        val levels = mutableListOf<Float>()
        val tap = WaveformTap(windowMs = 10) { levels.add(it) }
        tap.configure(AudioFormat(8000, 1, C.ENCODING_PCM_16BIT))

        tap.queueInput(ByteBuffer.allocate(1600))

        assertTrue(levels.isNotEmpty())
        assertTrue(levels.all { it == 0f })
        tap.reset()
    }
}
