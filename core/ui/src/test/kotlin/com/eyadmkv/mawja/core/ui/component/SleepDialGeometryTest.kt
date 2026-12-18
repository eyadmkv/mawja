package com.eyadmkv.mawja.core.ui.component

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The fill must sit on the track, on any canvas.
 *
 * The reported fault was the fill arc bulging outside the ring and running off the sheet, because
 * the arc was given no box and incribed an ellipse in the whole canvas while the track was a circle
 * built from the shorter side. These assert the two shapes share one geometry, for a square canvas
 * and for the non-square one that broke it.
 */
class SleepDialGeometryTest {

    private val stroke = 12f

    @Test
    fun `the arc's box is the circle's box on a square canvas`() {
        val width = 400f
        val height = 400f
        val radius = SleepDialGeometry.trackRadius(width, height, stroke)
        val box = SleepDialGeometry.arcBox(width, height, radius)

        assertEquals(radius * 2f, box.width, 1e-3f)
        assertEquals(radius * 2f, box.height, 1e-3f)
        assertEquals(Offset(width / 2f - radius, height / 2f - radius), box.topLeft)
        // The circle's own bounds: centre plus or minus the radius.
        assertEquals(Offset(width / 2f, height / 2f), box.center)
    }

    @Test
    fun `the arc stays a circle on a canvas that is not square`() {
        // The case that broke: a wide canvas. The track is still a circle of the shorter side, so
        // the arc's box has to be square, not the shape of the canvas.
        for ((width, height) in listOf(600f to 400f, 400f to 600f)) {
            val radius = SleepDialGeometry.trackRadius(width, height, stroke)
            val box = SleepDialGeometry.arcBox(width, height, radius)

            assertEquals("arc is not square on ${width}x$height", box.width, box.height, 1e-3f)
            assertEquals("arc is not the ring's diameter on ${width}x$height", radius * 2f, box.width, 1e-3f)
            assertEquals("arc is not centred on ${width}x$height", Offset(width / 2f, height / 2f), box.center)
            // The ring's own bounds, which the arc must match exactly.
            assertEquals(width / 2f - radius, box.left, 1e-3f)
            assertEquals(width / 2f + radius, box.right, 1e-3f)
            assertEquals(height / 2f - radius, box.top, 1e-3f)
            assertEquals(height / 2f + radius, box.bottom, 1e-3f)
        }
    }

    @Test
    fun `the ring keeps its stroke inside the shorter side`() {
        val radius = SleepDialGeometry.trackRadius(600f, 400f, stroke)
        // Half the shorter side, less half the stroke: the painted ring is exactly the canvas's
        // shorter dimension, with nothing clipped.
        assertEquals(200f - stroke / 2f, radius, 1e-3f)
        assertEquals(400f, (radius + stroke / 2f) * 2f, 1e-3f)
    }
}
