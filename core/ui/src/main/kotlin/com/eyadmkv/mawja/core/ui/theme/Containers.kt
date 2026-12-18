package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The one rule for a list container, chosen by measurement rather than by eye.
 *
 * Measured against `surface` with the WCAG contrast formula, the container ladder is:
 *
 * | token                   | light   | dark    |
 * |-------------------------|---------|---------|
 * | surfaceContainerLow     | 1.051:1 | 1.080:1 |
 * | surfaceContainer        | 1.109:1 | 1.130:1 |
 * | surfaceContainerHigh    | 1.170:1 | 1.282:1 |
 * | surfaceContainerHighest | 1.229:1 | 1.500:1 |
 *
 * Low and Container are under 1.15:1 in both themes, which is why a row on them reads as the page
 * itself with a seam around it. High is the lowest step that clears 1.15:1 in both, so a list row
 * uses High.
 *
 * Selection cannot ride on the fill: High to Highest is 1.170:1 in dark and 1.049:1 in light, so in
 * light the two are the same plane. A selected row therefore carries the fill plus a 1.5dp primary
 * border, and primary against High is 5.264:1 in light and 8.461:1 in dark.
 *
 * [ContainerContrastTest] holds these numbers to the scheme, so a palette change that flattens the
 * ladder fails the build instead of shipping a screen with no middle layer.
 */
object Containers {

    /** A list row's fill: the lowest step that reads as a separate plane in both themes. */
    @Composable
    fun listFill(): Color = MaterialTheme.colorScheme.surfaceContainerHigh

    /** The fill of the row that is playing or otherwise chosen, which also takes the border. */
    @Composable
    fun selectedFill(): Color = MaterialTheme.colorScheme.surfaceContainerHighest

    /** The border that carries selection where the fill alone cannot. */
    @Composable
    fun selectedBorder(): BorderStroke =
        BorderStroke(SELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.primary)

    const val SELECTED_BORDER_WIDTH_DP = 1.5f
    val SELECTED_BORDER_WIDTH = SELECTED_BORDER_WIDTH_DP.dp

    /**
     * A control that sits *inside* a list surface: a chip, a secondary button, a row that has to
     * look pressable.
     *
     * One step up is not enough on its own here. Highest against High is 1.050:1 in light and
     * 1.119:1 in dark, so a control filled with it inside a sheet is still the sheet. It therefore
     * carries [controlBorder] as well, and the hairline is what does the work: outlineVariant
     * against Highest is 1.315:1 in light and 1.384:1 in dark.
     */
    @Composable
    fun controlFill(): Color = MaterialTheme.colorScheme.surfaceContainerHighest

    @Composable
    fun controlBorder(): BorderStroke =
        BorderStroke(CONTROL_BORDER_WIDTH, MaterialTheme.colorScheme.outlineVariant)

    val CONTROL_BORDER_WIDTH = 1.dp

    /** The ratio below which two surfaces read as one plane. */
    const val VISIBLE_PLANE = 1.15
}
