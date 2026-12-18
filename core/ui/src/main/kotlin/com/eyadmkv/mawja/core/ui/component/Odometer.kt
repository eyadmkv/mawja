package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * A number drawn as mechanical digit columns, driven by a continuous value: the ones column rolls
 * with it and a higher column only turns while the column under it is wrapping.
 *
 * It began inside the sleep dial and is shared, because the same roll is what a position indicator
 * wants when it steps from one episode to the next. Hidden from TalkBack, which hears the whole
 * number from the caller instead of every value passed through on the way.
 */
/**
 * The value as digit columns driven by a continuous number, the way a mechanical counter reads:
 * the ones column rolls with the value, a higher column only turns while the column under it is
 * wrapping. Hidden from TalkBack, which hears the snapped value from the dial instead of every
 * number passed through on the way.
 */
@Composable
fun Odometer(value: Float, style: TextStyle, color: Color) {
    val density = LocalDensity.current
    val digitHeight: Dp = with(density) { (style.fontSize * 1.25f).toDp() }
    val columnWidth: Dp = with(density) { (style.fontSize * 0.62f).toDp() }
    val digits = if (value >= 100f) 3 else if (value >= 10f) 2 else 1

    // Numbers read left to right even in an RTL app.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = Modifier.clearAndSetSemantics { }) {
            for (column in digits - 1 downTo 0) {
                DigitColumn(
                    offset = SleepDialMath.columnOffset(value, column),
                    height = digitHeight,
                    width = columnWidth,
                    style = style,
                    color = color,
                )
            }
        }
    }
}

@Composable
private fun DigitColumn(offset: Float, height: Dp, width: Dp, style: TextStyle, color: Color) {
    val heightPx = with(LocalDensity.current) { height.toPx() }
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clipToBounds(),
    ) {
        Column(
            modifier = Modifier.graphicsLayer { translationY = -offset * heightPx },
        ) {
            // Eleven entries so a column turning from nine to zero has the zero waiting above it.
            for (digit in 0..10) {
                Text(
                    text = (digit % 10).toString(),
                    style = style.copy(fontFeatureSettings = "tnum"),
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .width(width)
                        .height(height),
                )
            }
        }
    }
}

