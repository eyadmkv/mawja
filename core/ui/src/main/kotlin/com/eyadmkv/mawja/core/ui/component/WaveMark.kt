package com.eyadmkv.mawja.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The app's mark: the wave, at header size.
 *
 * It is the same drawing as the hero wave, only smaller, so the identity is the thing the app does
 * rather than a logo that sits next to it. Idle it stands still; while a station plays it carries
 * the measured level of that station.
 */
@Composable
fun WaveMark(
    levels: FloatArray,
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    StationWave(
        levels = levels,
        playing = playing,
        modifier = modifier,
        barWidth = 3.dp,
        gap = 3.dp,
        minFraction = 0.14f,
    )
}
