package com.eyadmkv.mawja.feature.player

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.PlaybackFailureKind
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.component.StationWave

/** What the bar needs to know. The controller stays in the app module. */
data class PlayerBarState(
    val station: Station? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    /** The sleep timer's remaining time, when one is running. */
    val sleepRemaining: String? = null,
    /** Why the item did not play, when it did not: the bar and the player screen name the cause. */
    val failure: PlaybackFailureKind? = null,
) {
    val failed: Boolean get() = failure != null
}

/**
 * The persistent player bar: the same wave as the card, at 14dp, so the wave has one home on every
 * screen. It holds the app's single play control and the only signal orange.
 */
@Composable
fun MawjaPlayerBar(
    state: PlayerBarState,
    levels: FloatArray,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    artworkModifier: Modifier = Modifier,
    /**
     * How far the playing card has scrolled away: the bar rises in as the card gives way. A lambda,
     * because the scroll changes it every frame: it is read while drawing, so a frame moves the bar
     * without recomposing it.
     */
    appear: () -> Float = { 1f },
    modifier: Modifier = Modifier,
) {
    val station = state.station ?: return
    val currentAppear by rememberUpdatedState(appear)
    // Only the crossing of the threshold recomposes, not every frame on the way to it.
    val interactive by remember { derivedStateOf { currentAppear() > 0.5f } }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val shown = appear().coerceIn(0f, 1f)
                alpha = shown
                translationY = (1f - shown) * 24.dp.toPx()
            }
            // A floating bar: inset from the edges, lifted off the content, and translucent enough
            // that the list passing underneath still reads as underneath rather than as a new screen.
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(elevation = 6.dp, shape = MaterialTheme.shapes.extraLarge, clip = false)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
            // While the card still owns the screen the bar is invisible; an invisible control must
            // not swallow the tap that was meant for the row underneath it.
            .clickable(enabled = interactive, onClick = onOpen)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationArtwork(
            logoUrl = station.logoUrl,
            size = 40.dp,
            shape = MaterialTheme.shapes.medium,
            modifier = artworkModifier,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.failed) {
                Text(
                    text = stringResource(
                        playbackFailureMessage(state.failure ?: PlaybackFailureKind.Unknown),
                        state.station?.name.orEmpty(),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1,
                )
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                StationWave(
                    levels = levels,
                    playing = state.playing && !state.buffering,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .width(84.dp)
                        .height(14.dp),
                    barWidth = 2.dp,
                    gap = 2.dp,
                )
                if (state.sleepRemaining != null) {
                    Text(
                        text = state.sleepRemaining,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        PlayPauseButton(
            playing = state.playing,
            buffering = state.buffering,
            onClick = onToggle,
            // Same rule as the bar itself: invisible is not tappable.
            enabled = interactive,
            size = 44.dp,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
