package com.eyadmkv.mawja.core.ui.component

import kotlin.math.floor
import kotlin.math.pow

/**
 * The sleep dial's scale, kept apart from the drawing so the mapping is testable.
 *
 * The ring is a clock face: twelve o'clock is zero, the fill runs clockwise, and the value is a
 * fraction of the maximum, so thirty minutes is a quarter of the ring and sixty is half.
 */
object SleepDialMath {
    const val MIN_MINUTES = 5
    const val MAX_MINUTES = 120
    const val STEP_MINUTES = 5

    /** Where the fill and the knob sit for a duration, from 0 to 1. */
    fun fraction(minutes: Int): Float = fraction(minutes.toFloat())

    fun fraction(minutes: Float): Float = (minutes / MAX_MINUTES).coerceIn(0f, 1f)

    /** A touch at [degrees] clockwise from twelve o'clock becomes a duration, unrounded. */
    fun minutesAt(degrees: Float): Float {
        val wrapped = ((degrees % 360f) + 360f) % 360f
        return (wrapped / 360f * MAX_MINUTES).coerceIn(MIN_MINUTES.toFloat(), MAX_MINUTES.toFloat())
    }

    /** The nearest step, so a drag lands on a detent rather than between two. */
    fun snap(minutes: Int): Int {
        val steps = ((minutes.toFloat() / STEP_MINUTES) - 0.5f).toInt() + 1
        return (steps * STEP_MINUTES).coerceIn(MIN_MINUTES, MAX_MINUTES)
    }

    fun snap(minutes: Float): Int = snap(minutes.toInt())

    /** The next duration up or down one detent, for the accessibility actions. */
    fun stepBy(minutes: Int, detents: Int): Int =
        (snap(minutes) + detents * STEP_MINUTES).coerceIn(MIN_MINUTES, MAX_MINUTES)

    /**
     * How far a digit column has turned, as a continuous count of digits, so the number reads like
     * a mechanical counter: the ones column rolls with the value, and a higher column only turns
     * while the column under it is wrapping, which is what makes 29 become 30 rather than 25 slide
     * slowly towards 30.
     */
    fun columnOffset(value: Float, column: Int): Float {
        val scale = 10f.pow(column)
        val base = floor(value / scale) % 10f
        val carry = ((value % scale) - (scale - 1f)).coerceIn(0f, 1f)
        return base + carry
    }
}
