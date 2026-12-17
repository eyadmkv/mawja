package com.eyadmkv.mawja.core.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max

/**
 * The rolling window of measured levels that the wave draws.
 *
 * The player process and the UI are the same process, so this object is the shortest honest path
 * from decoded audio to the screen: the tap writes, the composables read. It holds no audio, only
 * one normalised level per frame, so five minutes of history costs nothing (the rewind buffer,
 * which does hold audio, is separate and comes last in M2).
 */
object WaveformBus {

    private const val COUNT = 64

    /** A station's loudness drifts; the peak falls slowly so the wave does not go flat. */
    private const val PEAK_DECAY = 0.995f
    private const val MIN_PEAK = 0.02f

    private var peak = 0.35f

    private val _levels = MutableStateFlow(FloatArray(COUNT))
    val levels: StateFlow<FloatArray> = _levels.asStateFlow()

    @Synchronized
    fun push(rms: Float) {
        peak = max(peak * PEAK_DECAY, rms).coerceAtLeast(MIN_PEAK)
        val normalised = (rms / peak).coerceIn(0f, 1f)
        val next = FloatArray(COUNT)
        System.arraycopy(_levels.value, 1, next, 0, COUNT - 1)
        next[COUNT - 1] = normalised
        _levels.value = next
    }

    @Synchronized
    fun reset() {
        peak = 0.35f
        _levels.value = FloatArray(COUNT)
    }
}
