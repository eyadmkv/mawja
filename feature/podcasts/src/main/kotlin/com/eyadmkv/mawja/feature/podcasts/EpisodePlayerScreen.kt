package com.eyadmkv.mawja.feature.podcasts


import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.mirroredInRtl
import java.util.Locale
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.podcast.Transcript
import com.eyadmkv.mawja.core.ui.component.Odometer
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.SystemBarIconsFollowSurface
import com.eyadmkv.mawja.core.ui.palette.ArtworkPalette
import com.eyadmkv.mawja.core.ui.palette.rememberArtworkPalette
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced
import com.eyadmkv.mawja.core.ui.theme.rememberLargeText
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll

/** What the Transcript tab has to show. Absent and unreadable are different sentences. */
sealed interface TranscriptUi {
    data object Loading : TranscriptUi
    data object Absent : TranscriptUi
    data object Unreadable : TranscriptUi
    data class Ready(val transcript: Transcript) : TranscriptUi
}

/** Which episode of how many, for the arrows that walk the show. */
data class EpisodePosition(val index: Int, val total: Int)

/** Bounds for the Listen tab's artwork, the one element that flexes. */
private val ART_MIN = 96.dp
private val ART_MAX = 360.dp

private enum class PlayerTab { Listen, Details, Transcript }

/**
 * The podcast player: the reference's Now Playing screen with the app's own colour rules.
 *
 * Play is the signal accent, the skips are 15 back and 30 forward, and the surface takes the
 * episode artwork's colour through the same palette path the radio player uses. The transcript is a
 * tab rather than a screen, with the spoken line highlighted, what is past dimmed, and a line that
 * seeks when tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodePlayerScreen(
    show: PodcastShow,
    episode: PodcastEpisode,
    playing: Boolean,
    buffering: Boolean,
    saved: Boolean,
    positionMs: Long,
    durationMs: Long,
    speed: Float,
    transcript: TranscriptUi,
    position: EpisodePosition?,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSpeed: (Float) -> Unit,
    onSleepTimer: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    episodeTitles: List<String> = emptyList(),
    onSelectEpisode: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    bottomBarHeight: Dp = 0.dp,
    download: EpisodeDownloadState = EpisodeDownloadState.NotDownloaded,
    onDownload: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
) {
    val fallback = ArtworkPalette.fallback(
        surface = MaterialTheme.colorScheme.background,
        accent = MaterialTheme.colorScheme.primary,
        onSurface = MaterialTheme.colorScheme.onBackground,
    )
    val palette = rememberArtworkPalette(episode.imageUrl ?: show.imageUrl, fallback)
    // This screen paints the whole window with the artwork's surface, so the system bars sit on it
    // too: on a dark cover the default dark icons would be invisible.
    SystemBarIconsFollowSurface(palette.surface)
    var tab by remember { mutableStateOf(PlayerTab.Listen) }
    // Search over the transcript lives in the top bar, beside share, and only on that tab.
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.surface)
            // After the background, so the artwork's colour still runs under the status bar.
            .statusBarsPadding()
            .padding(bottom = bottomBarHeight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.podcasts_back),
                    tint = palette.onSurface,
                    // the glyph points left, and is mirrored only when the layout reads right to left
                    modifier = Modifier.size(24.dp).then(mirroredInRtl()),
                )
            }
            Text(
                text = show.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (tab == PlayerTab.Transcript) {
                IconButton(onClick = { searching = !searching }) {
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_search,
                        contentDescription = stringResource(R.string.player_transcript_search),
                        tint = palette.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Tabs(selected = tab, palette = palette, onSelect = { tab = it })

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val art = episode.imageUrl ?: show.imageUrl
            if (tab == PlayerTab.Listen) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    // The title is measured first; the artwork takes whatever height is left.
                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // The artwork takes the room it is given, capped by ART_MAX. ART_MIN is a
                        // floor only where the box can hold it: on a short box - landscape, or
                        // large text under a tall chrome - the artwork shrinks with the box rather
                        // than asking for more height than there is and spilling over the row
                        // below it.
                        val room = minOf(maxWidth, maxHeight, ART_MAX)
                        val side = room.coerceIn(minOf(ART_MIN, room), room)
                        EpisodeArt(art, show.title, side)
                    }
                    EpisodeTitle(episode.title, palette, Modifier.padding(horizontal = 24.dp))
                }
            } else {
                Column {
                    Row(
                        modifier = Modifier.height(56.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EpisodeArt(art, show.title, 40.dp)
                        EpisodeTitle(episode.title, palette, Modifier.weight(1f))
                    }
                    if (tab == PlayerTab.Details) {
                        DetailsTab(episode = episode, palette = palette)
                    } else {
                        TranscriptTab(
                            transcript = transcript, positionMs = positionMs, palette = palette,
                            onSeekTo = onSeekTo, searching = searching, query = query,
                            onQueryChange = { query = it },
                        )
                    }
                }
            }
        }

        // The player block sits outside the tabs, so switching tabs never moves a control.
        var sheet by remember { mutableStateOf<String?>(null) }
        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (position != null) {
                StepButton(com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_left, R.string.player_previous_episode, position.index > 1, palette, onPrevious)
                Text(
                    text = localDigits(stringResource(R.string.player_position, position.index.toString(), position.total.toString())),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = palette.onSurface,
                    modifier = Modifier.clickable { sheet = "episodes" }.padding(horizontal = 12.dp),
                )
                StepButton(com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_right, R.string.player_next_episode, position.index < position.total, palette, onNext)
            }
        }
        Scrubber(positionMs = positionMs, durationMs = durationMs, palette = palette, onSeekTo = onSeekTo)
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = { sheet = "speed" }) { Text(formatSpeed(speed), color = palette.onSurface) }
            SkipControl(com.eyadmkv.mawja.core.ui.R.drawable.ic_replay_15, stringResource(R.string.player_back_15), palette) { onSeekBy(-15_000L) }
            PlayControl(playing = playing, buffering = buffering, onClick = onTogglePlay)
            SkipControl(com.eyadmkv.mawja.core.ui.R.drawable.ic_forward_30, stringResource(R.string.player_forward_30), palette) { onSeekBy(30_000L) }
            IconButton(onClick = onSleepTimer) {
                MawjaIcon(com.eyadmkv.mawja.core.ui.R.drawable.ic_timer, stringResource(R.string.player_sleep), tint = palette.onSurface)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = onToggleFavorite) {
                MawjaIcon(
                    com.eyadmkv.mawja.core.ui.R.drawable.ic_star_accent, null,
                    tint = if (saved) MaterialTheme.colorScheme.primary else palette.onSurface,
                    modifier = Modifier.size(20.dp),
                )
                Text(stringResource(R.string.player_save), color = palette.onSurface, modifier = Modifier.padding(start = 4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                DownloadControl(download, palette, onDownload, onCancelDownload)
                Text(
                    stringResource(if (download == EpisodeDownloadState.NotDownloaded) R.string.player_download else R.string.player_download_state),
                    style = MaterialTheme.typography.labelLarge, color = palette.onSurface,
                )
            }
            TextButton(onClick = onShare) {
                MawjaIcon(com.eyadmkv.mawja.core.ui.R.drawable.ic_share, null, tint = palette.onSurface, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.podcasts_share), color = palette.onSurface, modifier = Modifier.padding(start = 4.dp))
            }
        }

        if (sheet != null) {
            ModalBottomSheet(onDismissRequest = { sheet = null }) {
                val choices = if (sheet == "speed") {
                    listOf(0.8f, 1f, 1.25f, 1.5f, 1.75f, 2f).map { formatSpeed(it) to { onSpeed(it) } }
                } else {
                    episodeTitles.mapIndexed { index, title -> title to { onSelectEpisode(index) } }
                }
                LazyColumn {
                    items(choices) { (label, choose) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            modifier = Modifier.clickable {
                                choose()
                                sheet = null
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeArt(url: String?, showTitle: String, size: Dp) {
    val shape = RoundedCornerShape(12.dp)
    if (url != null) {
        StationArtwork(logoUrl = url, size = size, shape = shape, contentDescription = null)
    } else {
        // Letters, not a waveform: a drawn wave reads as information about the audio.
        Box(
            modifier = Modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Text(showTitle.take(2), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun EpisodeTitle(title: String, palette: ArtworkPalette, modifier: Modifier) {
    Text(
        text = title,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = palette.onSurface,
        textAlign = TextAlign.Center,
        maxLines = if (rememberLargeText()) 1 else 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun StepButton(icon: Int, label: Int, enabled: Boolean, palette: ArtworkPalette, onClick: () -> Unit) {
    // The row is 32dp tall and the touch target stays 48dp.
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.requiredSize(48.dp)) {
        MawjaIcon(
            icon, stringResource(label),
            tint = palette.onSurface.copy(alpha = if (enabled) 0.8f else 0.3f),
            modifier = Modifier.size(20.dp).then(mirroredInRtl()),
        )
    }
}

/** Arabic-Indic digits in the Arabic locale, on this screen only. */
@Composable
private fun localDigits(text: String): String =
    if (LocalConfiguration.current.locales[0].language != "ar") text
    else text.map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

/**
 * The episode's download, beside share.
 *
 * Same four states as the row control, tinted from the artwork palette because the player's surface
 * is the artwork's colour and the theme's greys would disappear into it. A downloaded episode is a
 * state here, not a delete: the downloads screen owns deleting, where it can offer an undo.
 */
@Composable
private fun DownloadControl(
    state: EpisodeDownloadState,
    palette: ArtworkPalette,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    val cancelLabel = stringResource(R.string.podcasts_cancel)
    when (state) {
        is EpisodeDownloadState.Downloading -> Box(
            // A ring with nothing to read: it is said to be the cancel button, because that is what
            // pressing it does.
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = cancelLabel }
                .clickable(role = Role.Button, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = palette.accent,
                trackColor = palette.onSurface.copy(alpha = 0.24f),
            )
        }

        EpisodeDownloadState.Downloaded -> Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            MawjaIcon(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                contentDescription = stringResource(R.string.podcasts_downloaded),
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }

        EpisodeDownloadState.NotDownloaded, EpisodeDownloadState.Failed -> IconButton(onClick = onDownload) {
            MawjaIcon(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_download,
                contentDescription = stringResource(
                    if (state is EpisodeDownloadState.Failed) R.string.podcasts_download_retry else R.string.podcasts_download,
                ),
                tint = palette.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun Tabs(selected: PlayerTab, palette: ArtworkPalette, onSelect: (PlayerTab) -> Unit) {
    val labels = listOf(
        PlayerTab.Listen to stringResource(R.string.player_tab_listen),
        PlayerTab.Details to stringResource(R.string.player_tab_details),
        PlayerTab.Transcript to stringResource(R.string.player_tab_transcript),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        labels.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(value) })
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Scrubber(
    positionMs: Long,
    durationMs: Long,
    palette: ArtworkPalette,
    onSeekTo: (Long) -> Unit,
) {
    val known = durationMs > 0L
    var dragging by remember { mutableStateOf(false) }
    var dragged by remember { mutableStateOf(0f) }
    val fraction = when {
        dragging -> dragged
        known -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }
    Column(modifier = Modifier.padding(horizontal = 24.dp).height(48.dp)) {
        Slider(
            modifier = Modifier.height(32.dp),
            value = fraction,
            onValueChange = {
                dragging = true
                dragged = it
            },
            onValueChangeFinished = {
                dragging = false
                if (known) onSeekTo((dragged * durationMs).toLong())
            },
            enabled = known,
        )
        // The two times share the line and neither may wrap: at large text a time that wraps is a
        // time that grows into the track above it. Each keeps its own half and stays one line.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = localDigits(formatTime(if (dragging && known) (dragged * durationMs).toLong() else positionMs)),
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurface.copy(alpha = 0.75f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = if (known) localDigits("-" + formatTime((durationMs - positionMs).coerceAtLeast(0L))) else "--:--",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurface.copy(alpha = 0.75f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun SkipControl(icon: Int, label: String, palette: ArtworkPalette, onClick: () -> Unit) {
    // A hand-drawn glyph gets no ripple of its own, so the press shows as a tonal disc behind it.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (pressed) palette.onSurface.copy(alpha = 0.12f) else Color.Transparent,
            )
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MawjaIcon(
            icon = icon,
            contentDescription = label,
            tint = palette.onSurface.copy(alpha = if (pressed) 1f else 0.8f),
            // The curl and the arrowhead point the way the text reads: right in an RTL layout,
            // left in an LTR one. The number beside it is text and never flips.
            modifier = Modifier.size(30.dp).then(mirroredInRtl()),
        )
    }
}

@Composable
private fun PlayControl(playing: Boolean, buffering: Boolean, onClick: () -> Unit) {
    // The one signal object on the screen, and a rounded square while it is playing. It is named
    // whether it shows the glyph or the spinner, so buffering does not leave it nameless.
    val label = stringResource(if (playing) R.string.player_pause else R.string.player_play)
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(if (playing) MaterialTheme.shapes.large else CircleShape)
            .background(SignalColor)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (buffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            MawjaIcon(
                icon = if (playing) {
                    com.eyadmkv.mawja.core.ui.R.drawable.ic_pause
                } else {
                    com.eyadmkv.mawja.core.ui.R.drawable.ic_play
                },
                contentDescription = null,
                tint = Color(0xFF1C1B20),
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

/** The design system's one orange, in the light and dark values it publishes. */
private val SignalColor: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        Color(0xFFF46E13)
    } else {
        Color(0xFFFF8A3D)
    }

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

@Composable
private fun RowScope.GroupItem(
    icon: Int? = null,
    label: String? = null,
    palette: ArtworkPalette,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            MawjaIcon(
                icon = icon,
                contentDescription = null,
                tint = tint ?: palette.onSurface.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp),
            )
        } else if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tint ?: palette.onSurface.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun DetailsTab(episode: PodcastEpisode, palette: ArtworkPalette) {
    val notes = episode.description?.takeIf { it.isNotBlank() }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        item {
            Text(
                text = stringResource(R.string.player_details),
                style = MaterialTheme.typography.titleMedium,
                color = palette.onSurface,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        item {
            Text(
                text = notes ?: stringResource(R.string.player_no_notes),
                style = MaterialTheme.typography.bodyLarge,
                color = if (notes != null) palette.onSurface.copy(alpha = 0.9f)
                else palette.onSurface.copy(alpha = 0.65f),
                modifier = Modifier.padding(bottom = 24.dp),
            )
        }
    }
}

/**
 * The transcript: the publisher's own file, with the line being spoken highlighted and what is past
 * dimmed. Tapping a line seeks to it, which only works where the file carries timings; a transcript
 * without them says so rather than offering a control that would do nothing.
 */
@Composable
private fun TranscriptTab(
    transcript: TranscriptUi,
    positionMs: Long,
    palette: ArtworkPalette,
    onSeekTo: (Long) -> Unit,
    searching: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    when (transcript) {
        TranscriptUi.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        TranscriptUi.Absent -> TranscriptMessage(
            title = stringResource(R.string.player_no_transcript),
            body = stringResource(R.string.player_no_transcript_body),
            palette = palette,
        )

        TranscriptUi.Unreadable -> TranscriptMessage(
            title = stringResource(R.string.player_transcript_unreadable),
            body = stringResource(R.string.player_transcript_unreadable_body),
            palette = palette,
        )

        is TranscriptUi.Ready -> {
            val all = transcript.transcript.cues
            // Searching filters the lines without losing the playhead's place in them.
            val cues = remember(all, query) {
                if (query.isBlank()) all else all.filter { it.text.contains(query.trim(), ignoreCase = true) }
            }
            val active = remember(all, positionMs) { activeCue(all, positionMs) }
            val state: LazyListState = rememberLazyListState()
            // The list follows the spoken line, but not while the user is searching (the index is
            // then into the filtered list) and not out from under a finger that is scrolling it.
            // One line of what came before stays in view, so the line is read in its context.
            LaunchedEffect(active, searching) {
                if (!searching && active >= 0 && !state.isScrollInProgress) {
                    state.animateScrollToItem((active - 1).coerceAtLeast(0))
                }
            }
            Column(modifier = Modifier.fillMaxSize()) {
            if (searching) {
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.player_transcript_search_placeholder)) },
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            LazyColumn(state = state, modifier = Modifier.weight(1f)) {
                itemsIndexed(cues) { index, cue ->
                    val spoken = !searching && index == active
                    val past = !searching && active >= 0 && index < active
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                if (spoken) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else Color.Transparent,
                            )
                            .clickable(enabled = cue.start != null) {
                                cue.start?.let { onSeekTo(it.toMillis()) }
                            }
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = cue.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = when {
                                spoken -> palette.onSurface
                                past -> palette.onSurface.copy(alpha = 0.55f)
                                else -> palette.onSurface.copy(alpha = 0.85f)
                            },
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun TranscriptMessage(title: String, body: String, palette: ArtworkPalette) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurface.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** The cue the playhead is inside: the last one whose start is at or before it. */
private fun activeCue(cues: List<com.eyadmkv.mawja.core.podcast.TranscriptCue>, positionMs: Long): Int {
    var active = -1
    for (index in cues.indices) {
        val start = cues[index].start ?: continue
        if (start.toMillis() <= positionMs) active = index else break
    }
    return active
}

/** Minutes and seconds, or hours when there are any. Latin digits, as the app writes every number. */
internal fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    // Latin digits whatever the phone's language: a bare format() takes the locale's own.
    return if (hours > 0) {
        "%d:%02d:%02d".format(Locale.US, hours, minutes, seconds)
    } else {
        "%d:%02d".format(Locale.US, minutes, seconds)
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "%.0f×".format(Locale.US, speed) else "%.2f×".format(Locale.US, speed)
