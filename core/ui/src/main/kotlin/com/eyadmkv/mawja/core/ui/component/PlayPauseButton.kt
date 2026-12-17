package com.eyadmkv.mawja.core.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.R
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.LocalMawjaAccent
import com.eyadmkv.mawja.core.ui.theme.MawjaSignalInk

/**
 * The one control that makes sound, and the only place the signal accent is allowed
 * (docs/DESIGN_SYSTEM.md, "Signal accent").
 *
 * Playing and paused differ by shape as well as glyph: a circle at rest, settling to a rounded
 * square while playing, so the state change reads in peripheral vision. While the stream is
 * connecting the glyph becomes a ring, because a first tap that looks dead is the worst thing this
 * control can do.
 */
@Composable
fun PlayPauseButton(
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    buffering: Boolean = false,
    size: Dp = 48.dp,
) {
    val corner by animateDpAsState(
        targetValue = if (playing) size * ROUNDED_SQUARE else size / 2,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "playPauseCorner",
    )

    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(size),
        shape = RoundedCornerShape(corner),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = LocalMawjaAccent.current,
            contentColor = MawjaSignalInk,
        ),
    ) {
        if (buffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(size * 0.4f),
                color = MawjaSignalInk,
                strokeWidth = 2.dp,
            )
        } else {
            Crossfade(targetState = playing, label = "playPauseGlyph") { isPlaying ->
                if (isPlaying) {
                    MawjaIcon(
                        icon = R.drawable.ic_pause,
                        contentDescription = stringResource(R.string.action_pause),
                        modifier = Modifier.size(size * 0.45f),
                    )
                } else {
                    MawjaIcon(
                        icon = R.drawable.ic_play,
                        contentDescription = stringResource(R.string.action_play),
                        modifier = Modifier.size(size * 0.45f),
                    )
                }
            }
        }
    }
}

/** Corner radius while playing, as a fraction of the control's size. */
private const val ROUNDED_SQUARE = 0.3f
