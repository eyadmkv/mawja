package com.eyadmkv.mawja.core.ui.component

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.R
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The sleep timer's dial: a clock face you can turn.
 *
 * Three ways in, because a ring must not be the only one: drag the knob, tap anywhere on the ring
 * to jump there, or use TalkBack's increase and decrease actions, which is what the adjustable
 * semantics below expose. Every detent is five minutes and every detent ticks, but only when the
 * phone's haptics are on.
 *
 * The number is a counter, not a label: it follows the turn continuously, so a fast turn spins it
 * and a slow one ticks digit by digit. The value the app is given, and the value TalkBack reads,
 * is the snapped one.
 */
@Composable
fun SleepDial(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val hapticsEnabled = remember(context) {
        runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1)
        }.getOrDefault(1) == 1
    }
    // The resting value the app knows, and the continuous value the number shows while turning.
    var turning by remember { mutableFloatStateOf(minutes.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val snapped by rememberUpdatedState(minutes)
    LaunchedEffect(minutes, dragging) {
        if (!dragging) turning = minutes.toFloat()
    }

    val setMinutes: (Int) -> Unit = { next ->
        val target = SleepDialMath.snap(next)
        if (target != snapped) {
            // The tick and the number move together: the haptic is never ahead of the value.
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onMinutesChange(target)
        }
    }
    val turnTo: (Float) -> Unit = { degrees ->
        val value = SleepDialMath.minutesAt(degrees)
        turning = value
        setMinutes(value.roundToInt())
    }

    val label = stringResource(R.string.sleep_dial)
    val increase = stringResource(R.string.sleep_dial_more)
    val decrease = stringResource(R.string.sleep_dial_less)
    val unit = stringResource(R.string.sleep_dial_unit)

    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val fill = MaterialTheme.colorScheme.primary
    val tickMajor = MaterialTheme.colorScheme.onSurfaceVariant
    val tickMinor = MaterialTheme.colorScheme.outlineVariant
    val knobDot = MaterialTheme.colorScheme.surfaceContainerLowest

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(DIAL_SIZE)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = minutes.toFloat(),
                    range = SleepDialMath.MIN_MINUTES.toFloat()..SleepDialMath.MAX_MINUTES.toFloat(),
                    steps = (SleepDialMath.MAX_MINUTES - SleepDialMath.MIN_MINUTES) / SleepDialMath.STEP_MINUTES - 1,
                )
                setProgress { target -> setMinutes(target.roundToInt()); true }
                customActions = listOf(
                    CustomAccessibilityAction(increase) {
                        setMinutes(SleepDialMath.stepBy(minutes, 1)); true
                    },
                    CustomAccessibilityAction(decrease) {
                        setMinutes(SleepDialMath.stepBy(minutes, -1)); true
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { offset ->
                        turnTo(degreesAt(offset, size.width, size.height) ?: return@detectTapGestures)
                    },
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        pressed = true
                        degreesAt(offset, size.width, size.height)?.let(turnTo)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        degreesAt(change.position, size.width, size.height)?.let(turnTo)
                    },
                    onDragEnd = { dragging = false; pressed = false },
                    onDragCancel = { dragging = false; pressed = false },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.055f
            val radius = size.minDimension / 2f - stroke / 2f
            drawCircle(color = track, radius = radius, style = Stroke(width = stroke))
            val sweep = 360f * SleepDialMath.fraction(turning)
            if (sweep > 0f) {
                drawArc(
                    color = fill,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            // The scale sits inside the ring: sixty minutes, the five-minute steps longer, the
            // quarters heavier again, quiet enough that the fill stays the shape.
            repeat(60) { index ->
                val quarter = index % 15 == 0
                val five = index % 5 == 0
                val length = when {
                    quarter -> stroke * 1.5f
                    five -> stroke * 1.0f
                    else -> stroke * 0.6f
                }
                val width = when {
                    quarter -> stroke * 0.30f
                    five -> stroke * 0.22f
                    else -> stroke * 0.14f
                }
                val outer = radius - stroke / 2f - stroke * 0.35f
                val inner = outer - length
                drawLine(
                    color = if (quarter || five) tickMajor else tickMinor,
                    start = pointAt(index * 6f, outer, center),
                    end = pointAt(index * 6f, inner, center),
                    strokeWidth = width,
                    cap = StrokeCap.Round,
                )
            }
            // The knob: proud of the track, with the touch target around it, not just the dot.
            val knob = pointAt(360f * SleepDialMath.fraction(turning), radius, center)
            // Pressed: the knob grows under the finger, which is the only feedback a drawn
            // control gets that a Material one would get from its ripple.
            drawCircle(color = fill, radius = stroke * (if (pressed) 1.1f else 0.85f), center = knob)
            drawCircle(color = knobDot, radius = stroke * 0.32f, center = knob)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Odometer(
                value = turning,
                style = MaterialTheme.typography.displaySmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * The value as digit columns driven by a continuous number, the way a mechanical counter reads:
 * the ones column rolls with the value, a higher column only turns while the column under it is
 * wrapping. Hidden from TalkBack, which hears the snapped value from the dial instead of every
 * number passed through on the way.
 */
@Composable
private fun Odometer(value: Float, style: TextStyle, color: Color) {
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

/** Twelve o'clock is zero degrees, and the angle grows clockwise like the fill. */
private fun pointAt(degrees: Float, radius: Float, centre: Offset): Offset {
    val radians = Math.toRadians((degrees - 90f).toDouble())
    return Offset(
        x = centre.x + radius * cos(radians).toFloat(),
        y = centre.y + radius * sin(radians).toFloat(),
    )
}

/**
 * A touch at [offset] becomes the angle clockwise from twelve o'clock, or null when it lands in the
 * middle of the dial, which belongs to the number rather than to the ring.
 */
private fun degreesAt(offset: Offset, width: Int, height: Int): Float? {
    val dx = offset.x - width / 2f
    val dy = offset.y - height / 2f
    if (dx * dx + dy * dy < (width * 0.18f) * (width * 0.18f)) return null
    val degrees = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
    return (degrees + 90f + 360f) % 360f
}

private val DIAL_SIZE = 240.dp
