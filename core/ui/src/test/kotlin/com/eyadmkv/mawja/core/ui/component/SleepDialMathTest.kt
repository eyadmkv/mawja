package com.eyadmkv.mawja.core.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepDialMathTest {

    @Test
    fun `thirty minutes is a quarter of the ring and sixty is half`() {
        assertEquals(0.25f, SleepDialMath.fraction(30), 0.001f)
        assertEquals(0.5f, SleepDialMath.fraction(60), 0.001f)
        assertEquals(1f, SleepDialMath.fraction(120), 0.001f)
    }

    @Test
    fun `a quarter turn is thirty minutes and a half turn is sixty`() {
        assertEquals(30f, SleepDialMath.minutesAt(90f), 0.001f)
        assertEquals(60f, SleepDialMath.minutesAt(180f), 0.001f)
    }

    @Test
    fun `the range stops at five minutes either side of twelve`() {
        // The continuous value runs right up to the maximum, and snaps to it at the end of the turn.
        assertEquals(120, SleepDialMath.snap(SleepDialMath.minutesAt(359.9f)))
        assertEquals(5f, SleepDialMath.minutesAt(0f), 0.001f)
    }

    @Test
    fun `values snap to the five minute detents and stay inside the range`() {
        assertEquals(30, SleepDialMath.snap(31))
        assertEquals(35, SleepDialMath.snap(34))
        assertEquals(5, SleepDialMath.snap(0))
        assertEquals(120, SleepDialMath.snap(500))
    }

    @Test
    fun `stepping by a detent stops at both ends`() {
        assertEquals(35, SleepDialMath.stepBy(30, 1))
        assertEquals(25, SleepDialMath.stepBy(30, -1))
        assertEquals(5, SleepDialMath.stepBy(5, -1))
        assertEquals(120, SleepDialMath.stepBy(120, 1))
    }

    @Test
    fun `the ones column rolls with the value`() {
        assertEquals(5.4f, SleepDialMath.columnOffset(25.4f, 0), 0.001f)
    }

    @Test
    fun `the tens column only turns while the ones column wraps`() {
        // 25 to 29: the tens column is still on two.
        assertEquals(2f, SleepDialMath.columnOffset(25.4f, 1), 0.001f)
        assertEquals(2f, SleepDialMath.columnOffset(29f, 1), 0.001f)
        // 29 to 30: it carries as the ones column turns over.
        assertEquals(2.5f, SleepDialMath.columnOffset(29.5f, 1), 0.001f)
        assertEquals(3f, SleepDialMath.columnOffset(30f, 1), 0.001f)
    }

    @Test
    fun `the hundreds column appears only when the value reaches a hundred`() {
        assertEquals(0f, SleepDialMath.columnOffset(99f, 2), 0.001f)
        assertEquals(1f, SleepDialMath.columnOffset(100f, 2), 0.001f)
    }
}
