package com.eyadmkv.mawja.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.FavoriteButton
import com.eyadmkv.mawja.core.ui.palette.ArtworkPalette
import com.eyadmkv.mawja.core.ui.palette.ArtworkPaletteRule
import com.eyadmkv.mawja.core.ui.palette.rememberArtworkPalette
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
    // The player surface takes the artwork's colour when the pipeline clears its contrast guards;
    // the bar and the rest of the app keep the system palette, so only this screen shifts.
    val fallbackPalette = ArtworkPalette.fallback(
        surface = MaterialTheme.colorScheme.background,
        accent = MaterialTheme.colorScheme.primary,
        onSurface = MaterialTheme.colorScheme.onBackground,
    )
    val palette = rememberArtworkPalette(station.logoUrl, fallbackPalette)
    // Every colour that changes with the artwork animates on the effects spec together, so the
    // screen never shows the new ink on the old background.
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val surface by androidx.compose.animation.animateColorAsState(
        targetValue = if (APPLY_ARTWORK_PALETTE) palette.surface else fallbackPalette.surface,
        animationSpec = effects,
        label = "playerSurface",
    )
    val ink by androidx.compose.animation.animateColorAsState(
        targetValue = if (APPLY_ARTWORK_PALETTE) palette.onSurface else fallbackPalette.onSurface,
        animationSpec = effects,
        label = "playerInk",
    )
    val accent by androidx.compose.animation.animateColorAsState(
        targetValue = if (APPLY_ARTWORK_PALETTE) palette.accent else fallbackPalette.accent,
        animationSpec = effects,
        label = "playerAccent",
    )

    // On a derived surface the screen's own colours come from the palette, because the theme's ink
    // is meant for a light background and would disappear on a dark one.
    // A derived surface is dark by construction, so the system's dark status bar icons would vanish
    // on it. The screen asks for light icons while it is open and puts the old look back on leave.
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(APPLY_ARTWORK_PALETTE) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.insetsController
        if (APPLY_ARTWORK_PALETTE && controller != null) {
            val light = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            controller.setSystemBarsAppearance(0, light)
            onDispose { controller.setSystemBarsAppearance(light, light) }
        } else {
            onDispose { }
        }
    }

    val playerScheme = if (APPLY_ARTWORK_PALETTE) {
        MaterialTheme.colorScheme.copy(
            background = surface,
            onBackground = ink,
            onSurface = ink,
            onSurfaceVariant = ink.copy(alpha = 0.78f),
            surfaceContainerLow = ArtworkPaletteRule.lighten(palette.surface, 0.06f),
            surfaceContainerHigh = ArtworkPaletteRule.lighten(palette.surface, 0.10f),
            surfaceContainerHighest = ArtworkPaletteRule.lighten(palette.surface, 0.14f),
            primary = accent,
        )
    } else {
        MaterialTheme.colorScheme
    }

    MaterialTheme(colorScheme = playerScheme) {
    Column(modifier = modifier.fillMaxSize().background(surface)) {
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

        // The device's media volume, the same one the keys move.
        val volume = rememberMediaVolume()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, start = 24.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MawjaIcon(
                icon = if (volume.muted) {
                    com.eyadmkv.mawja.core.ui.R.drawable.ic_volume_off
                } else {
                    com.eyadmkv.mawja.core.ui.R.drawable.ic_volume_up
                },
                contentDescription = stringResource(R.string.now_playing_volume),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = volume.level.toFloat(),
                onValueChange = { volume.set(it.toInt()) },
                valueRange = 0f..volume.max.toFloat(),
                steps = (volume.max - 1).coerceAtLeast(0),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            )
        }
    }
    }
}

/**
 * Whether the player surface takes its colour from the artwork. The pipeline is built and tested;
 * it is off until someone can look at the result, because turning it on changes this screen to a
 * dark surface derived from the cover, and that is a visual decision, not a code one.
 */
private const val APPLY_ARTWORK_PALETTE = true