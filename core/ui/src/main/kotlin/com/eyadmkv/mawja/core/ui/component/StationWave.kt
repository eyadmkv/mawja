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
 * wave is flat: nothing moves when nothing plays, which is what keeps the motion meaningful.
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
        val radius = CornerRadius(barPx / 2f)
        val centreY = size.height / 2f

        for (index in 0 until count) {
            val level = if (playing) {
                val fromEnd = count - index
                levels.getOrNull(levels.size - fromEnd)?.coerceIn(minFraction, 1f) ?: minFraction
            } else {
                minFraction
            }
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
