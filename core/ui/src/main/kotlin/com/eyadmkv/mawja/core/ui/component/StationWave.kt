package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The wave: the app's one living element, drawn from the audio actually playing.
 *
 * [levels] are measured from the decoded stream (core:playback, WaveformTap), oldest first, so the
 * shape on screen is the station's own sound rather than an animation. When [playing] is false the
 * wave holds the last shape it had instead of moving, so a paused station keeps its silhouette.
 *
 * A wave with no shape to show is not drawn at all. Every bar at the floor height is a row of dots,
 * and a row of dots under a station name reads as a seek bar that has lost its track - which is
 * exactly how a station that failed to play looked.
 */
@Composable
fun StationWave(
    levels: FloatArray,
    playing: Boolean,
    modifier: Modifier = Modifier,
    barWidth: Dp = 2.dp,
    gap: Dp = 3.dp,
    minFraction: Float = 0.06f,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier = modifier) {
        val barPx = barWidth.toPx()
        val gapPx = gap.toPx()
        val count = ((size.width + gapPx) / (barPx + gapPx)).toInt().coerceAtLeast(1)
        val bars = waveBars(levels, playing, count, minFraction)
        val radius = CornerRadius(barPx / 2f)
        val centreY = size.height / 2f

        for ((index, level) in bars.withIndex()) {
            val barHeight = (size.height * level).coerceAtLeast(barPx)
            val left = index * (barPx + gapPx)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, centreY - barHeight / 2f),
                size = Size(barPx, barHeight),
                cornerRadius = radius,
            )
        }
    }
}

/**
 * The heights the wave draws, one per bar, and nothing at all when there is no wave to draw.
 *
 * This is the rule the screen depends on, kept out of the drawing so it can be tested: a station
 * with no audio to show must not render as a row of bars at the floor, because a row of dots under
 * a station name reads as a seek bar that has lost its track. Nothing measured and nothing playing
 * means nothing drawn; a paused station keeps the shape it had, so it stops moving without
 * collapsing.
 */
fun waveBars(
    levels: FloatArray,
    playing: Boolean,
    count: Int,
    minFraction: Float = 0.06f,
): List<Float> {
    if (count <= 0) return emptyList()
    if (!playing && levels.none { it > 0f }) return emptyList()
    return (0 until count).map { index ->
        val fromEnd = count - index
        levels.getOrNull(levels.size - fromEnd)?.coerceIn(minFraction, 1f) ?: minFraction
    }
}
