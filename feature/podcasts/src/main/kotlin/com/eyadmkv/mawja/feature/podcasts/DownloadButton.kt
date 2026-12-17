package com.eyadmkv.mawja.feature.podcasts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced

/** Where an episode's download stands, as the row has to show it. */
sealed interface EpisodeDownloadState {
    data object NotDownloaded : EpisodeDownloadState
    data class Downloading(val progress: Float) : EpisodeDownloadState
    data object Downloaded : EpisodeDownloadState
    data object Failed : EpisodeDownloadState
}

/**
 * The download control: arrow, then progress, then a check.
 *
 * The slot is one fixed size in every state, so a download never resizes the row around it. The
 * state change is answered by a single bounce of the icon itself, and with system animations off
 * the change is instant and the bounce does not happen at all.
 */
@Composable
fun DownloadButton(
    state: EpisodeDownloadState,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionReduced = rememberMotionReduced()
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(state) {
        if (motionReduced) {
            bounce.snapTo(1f)
        } else {
            bounce.snapTo(0.82f)
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }

    val onClick = when (state) {
        EpisodeDownloadState.NotDownloaded, EpisodeDownloadState.Failed -> onDownload
        is EpisodeDownloadState.Downloading -> onCancel
        EpisodeDownloadState.Downloaded -> onRemove
    }
    val label = when (state) {
        EpisodeDownloadState.NotDownloaded -> R.string.podcasts_download
        is EpisodeDownloadState.Downloading -> R.string.podcasts_cancel_download
        EpisodeDownloadState.Downloaded -> R.string.podcasts_delete_download
        EpisodeDownloadState.Failed -> R.string.podcasts_download_retry
    }

    Box(
        modifier = modifier
            .size(SLOT)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.scale(bounce.value), contentAlignment = Alignment.Center) {
            when (state) {
                EpisodeDownloadState.NotDownloaded, EpisodeDownloadState.Failed -> MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_download,
                    contentDescription = stringResource(label),
                    tint = if (state is EpisodeDownloadState.Failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )

                is EpisodeDownloadState.Downloading -> CircularProgressIndicator(
                    progress = { state.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )

                EpisodeDownloadState.Downloaded -> Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                        contentDescription = stringResource(label),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** One size for every state, so the row never reflows as the control changes. */
private val SLOT = 48.dp
