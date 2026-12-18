package com.eyadmkv.mawja.core.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The odometer's columns, pinned by value.
 *
 * Two things are asserted here because two different faults were reported from the phone: the
 * column count and the per-column offset, which were always right and are now checked against the
 * rule that a column exists from the moment it starts to turn; and the sweep that no value puts a
 * column between two digits or off the eleven-entry strip.
 *
 * What no test here can do is prove a glyph is not clipped: that needs text layout, which needs a
 * device or an instrumented test, and there is no emulator in this environment. The clipping was a
 * layout fault - a Column inside a one-digit-tall Box giving its later children zero height - and it
 * is fixed in the composable, not here.
 */
class OdometerTest {

    /** Column count, then the offset of each column from the highest down to the ones. */
    private data class Case(val value: Float, val columns: Int, val offsets: List<Float>)

    private val cases = listOf(
        Case(0f, 1, listOf(0f)),
        Case(5f, 1, listOf(5f)),
        Case(9f, 1, listOf(9f)),
        Case(10f, 2, listOf(1f, 0f)),
        Case(30f, 2, listOf(3f, 0f)),
        Case(99f, 2, listOf(9f, 9f)),
        Case(100f, 3, listOf(1f, 0f, 0f)),
        Case(375f, 3, listOf(3f, 7f, 5f)),
    )

    @Test
    fun columnCountAndOffsetsForEachValue() {
        for (case in cases) {
            val columns = odometerColumnCount(case.value)
            assertEquals("columns for ${case.value}", case.columns, columns)
            val offsets = (columns - 1 downTo 0).map { SleepDialMath.columnOffset(case.value, it) }
            assertEquals("offsets for ${case.value}", case.offsets.size, offsets.size)
            offsets.forEachIndexed { i, offset ->
                assertEquals("column ${columns - 1 - i} of ${case.value}", case.offsets[i], offset, 1e-4f)
            }
        }
    }

    @Test
    fun everyOffsetIsFiniteAndInsideTheColumn() {
        for (case in cases) {
            for (column in 0 until odometerColumnCount(case.value)) {
                val offset = SleepDialMath.columnOffset(case.value, column)
                assertTrue("offset of column $column for ${case.value} is $offset", offset.isFinite())
                // The column has eleven entries, 0 through 10.
                assertTrue(offset in 0f..10f)
            }
        }
    }

    /** The sweep the reported values are a sample of: nothing between digits, nothing off the strip. */
    @Test
    fun everyWholeNumberFromZeroToFourHundredStaysOnTheStrip() {
        for (value in 0..400) {
            val columns = odometerColumnCount(value.toFloat())
            for (column in 0 until columns) {
                val offset = SleepDialMath.columnOffset(value.toFloat(), column)
                assertTrue("value $value column $column is off the strip at $offset", offset in 0f..10f)
            }
            // A whole number must not claim a column it has not reached.
            assertEquals(
                "columns for $value",
                when {
                    value >= 100 -> 3
                    value >= 10 -> 2
                    else -> 1
                },
                columns,
            )
        }
    }

    @Test
    fun rollingFromNineToTenBringsTheTensColumnIn() {
        assertEquals(1, odometerColumnCount(9f))
        assertEquals(2, odometerColumnCount(9.5f))
        assertEquals(0.5f, SleepDialMath.columnOffset(9.5f, 1), 1e-4f)
        assertEquals(9.5f, SleepDialMath.columnOffset(9.5f, 0), 1e-4f)
    }

    @Test
    fun rollingFromNinetyNineToAHundredBringsTheHundredsColumnIn() {
        assertEquals(2, odometerColumnCount(99f))
        assertEquals(3, odometerColumnCount(99.5f))
        assertEquals(0.5f, SleepDialMath.columnOffset(99.5f, 2), 1e-4f)
        assertEquals(9.5f, SleepDialMath.columnOffset(99.5f, 1), 1e-4f)
        assertEquals(9.5f, SleepDialMath.columnOffset(99.5f, 0), 1e-4f)
    }
}
