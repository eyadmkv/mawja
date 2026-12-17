package com.eyadmkv.mawja.core.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Reads the level of the audio that is actually playing, without recording it and without a second
 * decoder: it sits in the audio processor chain, copies every buffer through untouched, and takes
 * the RMS of each [windowMs] of samples on the way past.
 *
 * Live radio is decoded to PCM before the audio sink, so a processor sees real samples. Two things
 * a device has to confirm: the sink must not be in offload or passthrough mode (nothing to read),
 * and this adds one copy per buffer to the audio path.
 */
@UnstableApi
class WaveformTap(
    private val windowMs: Int = DEFAULT_WINDOW_MS,
    private val onLevel: (Float) -> Unit,
) : BaseAudioProcessor() {

    private var samplesPerWindow = 1
    private var encoding = C.ENCODING_PCM_16BIT
    private var sumSquares = 0.0
    private var sampleCount = 0

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        samplesPerWindow = (inputAudioFormat.sampleRate * windowMs / 1000).coerceAtLeast(1)
        encoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size <= 0) return

        val bytes = ByteArray(size)
        inputBuffer.get(bytes)

        val output = replaceOutputBuffer(size)
        output.put(bytes)
        output.flip()

        measure(bytes)
    }

    override fun onFlush() {
        sumSquares = 0.0
        sampleCount = 0
    }

    override fun onReset() {
        sumSquares = 0.0
        sampleCount = 0
    }

    private fun measure(bytes: ByteArray) {
        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val shorts = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                while (shorts.hasRemaining()) {
                    accumulate(shorts.get() / 32768f)
                }
            }

            C.ENCODING_PCM_FLOAT -> {
                val floats = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                while (floats.hasRemaining()) {
                    accumulate(floats.get())
                }
            }

            else -> Unit
        }
    }

    private fun accumulate(sample: Float) {
        sumSquares += (sample * sample).toDouble()
        sampleCount++
        if (sampleCount >= samplesPerWindow) {
            onLevel(sqrt(sumSquares / sampleCount).toFloat())
            sumSquares = 0.0
            sampleCount = 0
        }
    }

    private companion object {
        /** Twelve and a half frames a second: enough to read as sound, cheap enough to ignore. */
        const val DEFAULT_WINDOW_MS = 80
    }
}
