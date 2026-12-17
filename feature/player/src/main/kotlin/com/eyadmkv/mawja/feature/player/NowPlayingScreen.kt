package com.eyadmkv.mawja.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.FavoriteButton
import com.eyadmkv.mawja.core.ui.theme.LocalMawjaAccent
import com.eyadmkv.mawja.core.ui.component.LiveChip
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.component.StationWave
import com.eyadmkv.mawja.core.ui.component.stationMeta
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon

/**
 * Now Playing: the wave as the hero. This is the only screen where the wave is large, because it
 * is the only screen that is about the sound rather than about finding something to play.
 */
@Composable
fun NowPlayingScreen(
    station: Station,
    playing: Boolean,
    buffering: Boolean,
    saved: Boolean,
    levels: FloatArray,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    sleepRemaining: String?,
    onSleepTimer: () -> Unit,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_down,
                    contentDescription = stringResource(R.string.now_playing_close),
                )
            }
            Text(
                text = stringResource(R.string.now_playing_title),
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Box(modifier = Modifier.size(48.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            StationArtwork(
                logoUrl = station.logoUrl,
                size = 248.dp,
                shape = MaterialTheme.shapes.extraLarge,
                contentDescription = null,
                modifier = artworkModifier,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = stationMeta(station)
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Box(modifier = Modifier.padding(top = 10.dp)) {
                LiveChip()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            StationWave(
                levels = levels,
                playing = playing && !buffering,
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(92.dp),
                barWidth = 3.dp,
                gap = 4.dp,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FavoriteButton(saved = saved, onToggle = onToggleFavorite)
            // The second door to the sleep sheet. While a timer runs the button carries the time
            // instead of the glyph, so the state is visible without opening anything.
            IconButton(onClick = onSleepTimer) {
                if (sleepRemaining != null) {
                    Text(
                        text = sleepRemaining,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = LocalMawjaAccent.current,
                    )
                } else {
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_timer,
                        contentDescription = stringResource(R.string.now_playing_sleep),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            PlayPauseButton(
                playing = playing,
                buffering = buffering,
                onClick = onTogglePlay,
                size = 76.dp,
            )
            IconButton(onClick = onShare) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_share,
                    contentDescription = stringResource(R.string.now_playing_share),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
