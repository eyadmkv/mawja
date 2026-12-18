package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The container ladder, as numbers rather than opinions.
 *
 * A container that is one step up from the page is only worth having if the eye can see the step.
 * These ratios are computed with the WCAG 2.1 relative-luminance formula, the same one the contrast
 * checks in the roadmap use, so the palette cannot quietly flatten the ladder.
 */
class ContainerContrastTest {

    private fun channel(value: Float): Double {
        val c = value.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun schemes(): List<Pair<String, ColorScheme>> = listOf(
        "light" to MawjaLightScheme,
        "dark" to MawjaDarkScheme,
    )

    @Test
    fun `the two lowest steps are one plane and are not used as a container`() {
        for ((name, scheme) in schemes()) {
            val low = ratio(scheme.surface, scheme.surfaceContainerLow)
            val container = ratio(scheme.surface, scheme.surfaceContainer)
            assertTrue(
                "$name: surfaceContainerLow reads as the page ($low), it must stay under 1.10",
                low < 1.10,
            )
            assertTrue(
                "$name: surfaceContainer is still one plane ($container), it must stay under 1.15",
                container < 1.15,
            )
        }
    }

    @Test
    fun `the list fill clears the visible-plane floor in both themes`() {
        for ((name, scheme) in schemes()) {
            val high = ratio(scheme.surface, scheme.surfaceContainerHigh)
            assertTrue(
                "$name: surfaceContainerHigh is $high against the page, it must clear " +
                    "${Containers.VISIBLE_PLANE} to read as its own plane",
                high >= Containers.VISIBLE_PLANE,
            )
        }
    }

    @Test
    fun `selection cannot ride on the fill alone in light, so it carries the border`() {
        val light = ratio(MawjaLightScheme.surfaceContainerHigh, MawjaLightScheme.surfaceContainerHighest)
        assertTrue(
            "light: High to Highest is only $light, so the selected row needs more than a fill",
            light < 1.15,
        )
        for ((name, scheme) in schemes()) {
            val border = ratio(scheme.surfaceContainerHigh, scheme.primary)
            assertTrue(
                "$name: the selection border is $border against the row, it must be at least 4.5",
                border >= 4.5,
            )
        }
    }

    @Test
    fun `the table in the documentation is the table in the palette`() {
        // Every number quoted in Containers' comment, held to the scheme. If a token moves, this
        // fails and the comment has to be corrected with it.
        val expected = listOf(
            Triple("light low", ratio(MawjaLightScheme.surface, MawjaLightScheme.surfaceContainerLow), 1.051),
            Triple("dark low", ratio(MawjaDarkScheme.surface, MawjaDarkScheme.surfaceContainerLow), 1.080),
            Triple("light container", ratio(MawjaLightScheme.surface, MawjaLightScheme.surfaceContainer), 1.109),
            Triple("dark container", ratio(MawjaDarkScheme.surface, MawjaDarkScheme.surfaceContainer), 1.130),
            Triple("light high", ratio(MawjaLightScheme.surface, MawjaLightScheme.surfaceContainerHigh), 1.169),
            Triple("dark high", ratio(MawjaDarkScheme.surface, MawjaDarkScheme.surfaceContainerHigh), 1.281),
            Triple("light highest", ratio(MawjaLightScheme.surface, MawjaLightScheme.surfaceContainerHighest), 1.229),
            Triple("dark highest", ratio(MawjaDarkScheme.surface, MawjaDarkScheme.surfaceContainerHighest), 1.500),
        )
        for ((label, measured, quoted) in expected) {
            assertTrue(
                "$label is $measured but the documentation says $quoted",
                abs(measured - quoted) < 0.002,
            )
        }
    }
}
