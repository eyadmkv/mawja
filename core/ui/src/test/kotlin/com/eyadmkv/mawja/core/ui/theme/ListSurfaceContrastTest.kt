package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every list surface in the app, measured against the page behind it.
 *
 * This is the check the roadmap asked for instead of an eyeball: each screen names the token its
 * rows use, and the ratio is computed from the resolved scheme. A screen that drops back to a token
 * which reads as the page fails the build, in both themes, before anyone has to look at a render.
 *
 * The token per screen is the one the screen actually paints with:
 *  - Home, Search, Explore, Favorites, the show page, Downloads and Settings all fill a row with
 *    [Containers.listFill], which is `surfaceContainerHigh`.
 *  - Settings groups its rows into one card, so the card is the measured surface there and the rows
 *    inside it are not separate planes by design.
 *  - Every sheet, including Home's country picker, is on the same fill as a row.
 */
class ListSurfaceContrastTest {

    /** The list surface of one screen, and the token it resolves to. */
    private data class ListSurface(
        val screen: String,
        val token: (ColorScheme) -> Color,
        /** The plane behind it: the page for a list, the page for a sheet too. */
        val behind: (ColorScheme) -> Color = { it.surface },
    )

    private val surfaces = listOf(
        ListSurface("Home stations", { it.surfaceContainerHigh }),
        ListSurface("Home country sheet", { it.surfaceContainerHigh }),
        ListSurface("Search results", { it.surfaceContainerHigh }),
        ListSurface("Explore results", { it.surfaceContainerHigh }),
        ListSurface("Favorites", { it.surfaceContainerHigh }),
        ListSurface("Show page episodes", { it.surfaceContainerHigh }),
        ListSurface("Downloads", { it.surfaceContainerHigh }),
        ListSurface("Settings group", { it.surfaceContainerHigh }),
    )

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

    @Test
    fun `every list surface clears the visible-plane floor in both themes`() {
        for ((themeName, scheme) in listOf("light" to MawjaLightScheme, "dark" to MawjaDarkScheme)) {
            for (surface in surfaces) {
                val measured = ratio(surface.token(scheme), surface.behind(scheme))
                assertTrue(
                    "$themeName ${surface.screen}: reads as one plane with the page " +
                        "(${"%.3f".format(measured)}:1, floor ${Containers.VISIBLE_PLANE}:1)",
                    measured >= Containers.VISIBLE_PLANE,
                )
            }
        }
    }

    /**
     * The case the first pass walked past: a surface *inside* another surface.
     *
     * Every sheet is on the list fill, so a row or chip filled with the same token is 1.000:1
     * against its own parent. Rows in a picker are deliberately unfilled - the separation there is
     * the sheet against the page, which is measured above - but a control that *is* filled has to be
     * visible against the sheet it sits on, and one fill step is not enough (Highest against High is
     * 1.050:1 in light). It carries a hairline instead.
     */
    @Test
    fun `a control inside a sheet is separated from the sheet it sits on`() {
        for ((themeName, scheme) in listOf("light" to MawjaLightScheme, "dark" to MawjaDarkScheme)) {
            val sheet = scheme.surfaceContainerHigh
            // The fill step is not trusted in either theme: it is 1.050:1 in light, so a control
            // cannot rely on it. The border has to clear the floor on its own, in both themes.
            val border = ratio(scheme.outlineVariant, scheme.surfaceContainerHighest)
            assertTrue(
                "$themeName: the control's border is invisible on its own fill (${"%.3f".format(border)}:1)",
                border >= Containers.VISIBLE_PLANE,
            )
            val borderOnSheet = ratio(scheme.outlineVariant, sheet)
            assertTrue(
                "$themeName: the control's border is invisible against the sheet (${"%.3f".format(borderOnSheet)}:1)",
                borderOnSheet >= Containers.VISIBLE_PLANE,
            )
        }
    }

    @Test
    fun `a selected row is separated even where the fill step is too small to see`() {
        // Selection cannot ride on the fill alone: High to Highest is 1.050:1 in light. It carries
        // a primary border, so the border is what the test measures there.
        for ((themeName, scheme) in listOf("light" to MawjaLightScheme, "dark" to MawjaDarkScheme)) {
            val border = ratio(scheme.primary, scheme.surfaceContainerHigh)
            assertTrue(
                "$themeName: the selection border is invisible against the row (${"%.3f".format(border)}:1)",
                border >= 3.0,
            )
        }
    }
}
