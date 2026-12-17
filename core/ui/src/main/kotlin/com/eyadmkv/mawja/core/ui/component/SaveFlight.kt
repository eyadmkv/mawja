package com.eyadmkv.mawja.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * The save confirmation: a small copy of what was saved flies from where it was saved to the place
 * it now lives, and the destination bumps when it lands. One implementation, so radio favourites and
 * podcast subscriptions behave the same way.
 *
 * Two things it refuses to do, because both would look wrong rather than subtle: it does not fly
 * when the destination is the screen the user is already on, and it does not fly when the phone has
 * animations off.
 */
@Stable
class SaveFlightState internal constructor() {

    internal var flight by mutableStateOf<Flight?>(null)
        private set

    /** The destination that should bump, cleared once the bump has played. */
    internal var bumping by mutableStateOf<String?>(null)
        private set

    internal fun start(flight: Flight) {
        this.flight = flight
    }

    internal fun finish() {
        bumping = flight?.destinationKey
        flight = null
    }

    internal fun clearBump() {
        bumping = null
    }

    /**
     * Fly [artworkUrl] from [from] to [to], and bump the destination called [destinationKey].
     * Do nothing when [to] is the screen that is already open, which the caller signals by passing
     * the same key as [currentDestinationKey].
     */
    fun save(
        artworkUrl: String?,
        from: Rect,
        to: Rect,
        destinationKey: String,
        currentDestinationKey: String?,
        animationsEnabled: Boolean = true,
    ) {
        if (!animationsEnabled) return
        if (destinationKey == currentDestinationKey) return
        if (to.width <= 0f || to.height <= 0f || from.width <= 0f) return
        start(Flight(artworkUrl, from, to, destinationKey))
    }
}

internal data class Flight(
    val artworkUrl: String?,
    val from: Rect,
    val to: Rect,
    val destinationKey: String,
)

@Composable
fun rememberSaveFlightState(): SaveFlightState = remember { SaveFlightState() }

/**
 * Hosts the flight above [content]. Put it once, at the root of the screen that owns the bar.
 */
@Composable
fun BoxScope.SaveFlightHost(state: SaveFlightState) {
    val flight = state.flight ?: return
    val density = LocalDensity.current
    val progress = remember(flight) { Animatable(0f) }
    val sizePx = with(density) { FLIGHT_SIZE.toPx() }

    LaunchedEffect(flight) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(FLIGHT_MS, easing = FastOutSlowInEasing))
        state.finish()
    }

    val start = Offset(
        x = flight.from.left + flight.from.width / 2f - sizePx / 2f,
        y = flight.from.top + flight.from.height / 2f - sizePx / 2f,
    )
    val end = Offset(
        x = flight.to.left + flight.to.width / 2f - sizePx / 2f,
        y = flight.to.top + flight.to.height / 2f - sizePx / 2f,
    )
    val t = progress.value
    val position = Offset(
        x = start.x + (end.x - start.x) * t,
        y = start.y + (end.y - start.y) * t - 40.dp.value * (1f - t) * 4f,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        StationArtwork(
            logoUrl = flight.artworkUrl,
            size = FLIGHT_SIZE,
            shape = androidx.compose.material3.MaterialTheme.shapes.small,
            contentDescription = null,
            modifier = Modifier
                .offset { IntOffset(position.x.roundToInt(), position.y.roundToInt()) }
                .graphicsLayer {
                    val shrink = 1f - 0.55f * t
                    scaleX = shrink
                    scaleY = shrink
                    alpha = 1f - 0.15f * t
                },
        )
    }
}

/** The bump the destination tab plays when the flight lands, or nothing. */
@Composable
fun rememberDestinationBump(state: SaveFlightState, key: String): Float {
    if (state.bumping != key) return 1f
    val scale = remember(state.bumping) { Animatable(1f) }
    LaunchedEffect(state.bumping) {
        scale.animateTo(1.18f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy))
        state.clearBump()
    }
    return scale.value
}

/** Reports a composable's bounds in root coordinates, which is what a flight needs. */
@Composable
fun Modifier.reportBounds(onBounds: (Rect) -> Unit): Modifier = this.onGloballyPositioned { coordinates ->
    val position = coordinates.positionInRoot()
    onBounds(Rect(position, androidx.compose.ui.geometry.Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat())))
}

private val FLIGHT_SIZE = 40.dp
private const val FLIGHT_MS = 420
