package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A number drawn as mechanical digit columns, driven by a continuous value: the ones column rolls
 * with it and a higher column only turns while the column under it is wrapping.
 *
 * It began inside the sleep dial and is shared, because the same roll is what a position indicator
 * wants when it steps from one episode to the next. Hidden from TalkBack, which hears the whole
 * number from the caller instead of every value passed through on the way.
 */
@Composable
fun Odometer(value: Float, style: TextStyle, color: Color) {
    val density = LocalDensity.current
    // sp goes through the user's font scale. A style with no size, or one in em, has nothing to
    // convert, and toDp() on it throws, so it takes a plain size instead.
    val fontSize = if (style.fontSize.isSp) style.fontSize else FALLBACK_FONT_SIZE
    val digitHeight: Dp = with(density) {
        // Never shorter than the text's own line, or the line is cut off inside its column.
        val line = if (style.lineHeight.isSp) style.lineHeight.toDp() else 0.dp
        maxOf((fontSize * 1.25f).toDp(), line)
    }
    val columnWidth: Dp = with(density) { (fontSize * 0.62f).toDp() }
    val digitStyle = remember(style) { style.copy(fontFeatureSettings = "tnum") }

    // A NaN or infinite value would make every offset non-finite, and a layer translated by that
    // draws nothing at all.
    val shown = if (value.isFinite()) value.coerceAtLeast(0f) else 0f
    val columns = odometerColumnCount(shown)

    // Numbers read left to right even in an RTL app.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = Modifier.clearAndSetSemantics { }) {
            for (column in columns - 1 downTo 0) {
                DigitColumn(
                    offset = SleepDialMath.columnOffset(shown, column),
                    // The column leading the number has no digit to its left, so its zero is blank:
                    // a number rolling from 9 to 10 brings the 1 in rather than a 0 before it.
                    blankZero = column == columns - 1 && column > 0,
                    height = digitHeight,
                    width = columnWidth,
                    style = digitStyle,
                    color = color,
                )
            }
        }
    }
}

/**
 * How many columns [value] needs while it rolls: the ones column always, and a higher column from
 * the moment it starts to turn, so the tens column is already there while nine becomes ten.
 */
internal fun odometerColumnCount(value: Float): Int {
    for (column in MAX_COLUMNS - 1 downTo 1) {
        if (SleepDialMath.columnOffset(value, column) > 0f) return column + 1
    }
    return 1
}

@Composable
private fun DigitColumn(
    offset: Float,
    blankZero: Boolean,
    height: Dp,
    width: Dp,
    style: TextStyle,
    color: Color,
) {
    val heightPx = with(LocalDensity.current) { height.toPx() }
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clipToBounds(),
    ) {
        Column(
            modifier = Modifier
                // This box is one digit tall, and a Column offers each child only the height the
                // children before it left over. Left bounded, the first digit got the whole box and
                // the other ten were measured at zero height, so every column read "0" or nothing.
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .graphicsLayer { translationY = -offset * heightPx },
        ) {
            // Eleven entries so a column turning from nine to zero has the zero waiting above it.
            for (digit in 0..10) {
                Text(
                    text = if (blankZero && digit % 10 == 0) "" else (digit % 10).toString(),
                    style = style,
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

private const val MAX_COLUMNS = 3
private val FALLBACK_FONT_SIZE = 14.sp
