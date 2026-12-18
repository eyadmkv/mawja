package com.eyadmkv.mawja.feature.player

import android.app.Activity
import android.view.WindowInsetsController
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.R as UiR
import com.eyadmkv.mawja.core.ui.component.FavoriteButton
import com.eyadmkv.mawja.core.ui.component.LiveChip
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.component.StationWave
import com.eyadmkv.mawja.core.ui.component.stationMeta
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.palette.ArtworkPalette
import com.eyadmkv.mawja.core.ui.palette.ArtworkPaletteRule
import com.eyadmkv.mawja.core.ui.palette.rememberArtworkPalette
import com.eyadmkv.mawja.core.ui.theme.LocalMawjaAccent
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced

/**
 * Now Playing: the wave as the hero. This is the only screen where the wave is large, because it
 * is the only screen that is about the sound rather than about finding something to play.
 *
 * The layout is sized from the room it is given: the artwork and the wave scale with the screen,
 * the spare space is shared evenly between the blocks, and when large text or a short screen leaves
 * no spare space the body scrolls instead of running under the system bar. Play sits in the middle
 * of its row with one control on each side, and share lives in the top bar.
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
    val motionReduced = rememberMotionReduced()
    // Every colour that changes with the artwork animates on the effects spec together, so the
    // screen never shows the new ink on the old background.
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val surface by animateColorAsState(
        targetValue = if (APPLY_ARTWORK_PALETTE) palette.surface else fallbackPalette.surface,
        animationSpec = effects,
        label = "playerSurface",
    )
    val ink by animateColorAsState(
        targetValue = if (APPLY_ARTWORK_PALETTE) palette.onSurface else fallbackPalette.onSurface,
        animationSpec = effects,
        label = "playerInk",
    )
    val accent by animateColorAsState(
        targetValue = if (APPLY_ARTWORK_PALETTE) palette.accent else fallbackPalette.accent,
        animationSpec = effects,
        label = "playerAccent",
    )

    // A derived surface is dark by construction, so the system's dark status bar icons would vanish
    // on it. The screen asks for light icons while it is open and puts the old look back on leave.
    val view = LocalView.current
    DisposableEffect(APPLY_ARTWORK_PALETTE) {
        val window = (view.context as? Activity)?.window
        val controller = window?.insetsController
        if (APPLY_ARTWORK_PALETTE && controller != null) {
            val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            controller.setSystemBarsAppearance(0, light)
            onDispose { controller.setSystemBarsAppearance(light, light) }
        } else {
            onDispose { }
        }
    }

    // On a derived surface the screen's own colours come from the palette, because the theme's ink
    // is meant for a light background and would disappear on a dark one.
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
        // A little lift at the top that settles into the surface, so the artwork has something to
        // sit in front of rather than a flat field.
        val lifted = ArtworkPaletteRule.lighten(surface, 0.06f)
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0f to lifted, 0.6f to surface, 1f to surface)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    MawjaIcon(
                        icon = UiR.drawable.ic_chevron_down,
                        contentDescription = stringResource(R.string.now_playing_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.now_playing_title),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onShare) {
                    MawjaIcon(
                        icon = UiR.drawable.ic_share,
                        contentDescription = stringResource(R.string.now_playing_share),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
            ) {
                val room = maxHeight
                val artSize = minOf(maxWidth - 80.dp, room * 0.36f, 320.dp).coerceAtLeast(120.dp)
                val waveHeight = (room * 0.12f).coerceIn(48.dp, 96.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = room),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The artwork sits in a glow of the screen's own accent that brightens while the
                    // station plays. The glow is drawn behind it and the shared element is the picture
                    // alone, so the picture is what travels in the transition.
                    val glow by animateFloatAsState(
                        targetValue = if (playing && !buffering) 0.30f else 0.12f,
                        animationSpec = if (motionReduced) snap() else tween(durationMillis = 600),
                        label = "artworkGlow",
                    )
                    Box(
                        modifier = Modifier
                            .size(artSize + 72.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(accent.copy(alpha = glow), Color.Transparent),
                                        center = center,
                                        radius = size.minDimension / 2f,
                                    ),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        StationArtwork(
                            logoUrl = station.logoUrl,
                            size = artSize,
                            shape = MaterialTheme.shapes.extraLarge,
                            contentDescription = null,
                            modifier = artworkModifier,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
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
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Box(modifier = Modifier.padding(top = 10.dp)) {
                            LiveChip()
                        }
                    }

                    StationWave(
                        levels = levels,
                        playing = playing && !buffering,
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .height(waveHeight),
                        barWidth = 3.dp,
                        gap = 4.dp,
                    )

                    // Play in the middle with one control either side, so the row is symmetrical and
                    // the main control is under the thumb. While a timer runs the sleep button carries
                    // the time instead of the glyph, so the state is visible without opening anything.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(44.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FavoriteButton(saved = saved, onToggle = onToggleFavorite)
                        PlayPauseButton(
                            playing = playing,
                            buffering = buffering,
                            onClick = onTogglePlay,
                            size = 76.dp,
                        )
                        IconButton(onClick = onSleepTimer) {
                            if (sleepRemaining != null) {
                                Text(
                                    text = sleepRemaining,
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    color = LocalMawjaAccent.current,
                                )
                            } else {
                                MawjaIcon(
                                    icon = UiR.drawable.ic_timer,
                                    contentDescription = stringResource(R.string.now_playing_sleep),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // The device's media volume, the same one the keys move, in a tonal pill so it
                    // reads as its own control rather than a stray line at the bottom of the screen.
                    val volume = rememberMediaVolume()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clip(MaterialTheme.shapes.extraLarge)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MawjaIcon(
                            icon = if (volume.muted) UiR.drawable.ic_volume_off else UiR.drawable.ic_volume_up,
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
    }
}

/**
 * Whether the player surface takes its colour from the artwork. The pipeline is built and tested;
 * it is off until someone can look at the result, because turning it on changes this screen to a
 * dark surface derived from the cover, and that is a visual decision, not a code one.
 */
private const val APPLY_ARTWORK_PALETTE = true
