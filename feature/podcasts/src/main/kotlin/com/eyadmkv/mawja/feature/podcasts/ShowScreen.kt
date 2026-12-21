package com.eyadmkv.mawja.feature.podcasts



import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.ui.component.MawjaSheet
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.mirroredInRtl
import com.eyadmkv.mawja.core.ui.theme.Containers
import com.eyadmkv.mawja.core.ui.theme.rememberMotionReduced
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.eyadmkv.mawja.core.ui.theme.rememberLargeText
import java.util.Locale

/**
 * A show: its artwork and publisher, one subscribe control, and its episodes newest first.
 *
 * The subscribe button is a shape and a word, not only a colour: متابَع carries a check, and the
 * outline state says متابعة. Episode rows carry the date and the duration the feed published, and a
 * missing duration is simply absent rather than shown as 0:00.
 */
@Composable
fun ShowScreen(
    state: ShowUiState,
    playingEpisodeId: String?,
    onBack: () -> Unit,
    onToggleSubscription: () -> Unit,
    onPlayEpisode: (PodcastEpisode) -> Unit,
    onDownload: (PodcastEpisode) -> Unit,
    onCancelDownload: (PodcastEpisode) -> Unit,
    onRemoveDownload: (PodcastEpisode) -> Unit,
    onDownloadAnyway: (PodcastEpisode) -> Unit,
    onShareEpisode: (PodcastEpisode) -> Unit,
    onDismissBlocked: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    /** The hero artwork as the zoom's other end, supplied by whoever owns the transition. */
    artworkModifier: Modifier = Modifier,
    bottomBarHeight: Dp = 0.dp,
) {
    var sheetEpisode by remember { mutableStateOf<PodcastEpisode?>(null) }
    Column(modifier = modifier.fillMaxSize()) {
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
                    tint = MaterialTheme.colorScheme.onSurface,
                    // the glyph points left, and is mirrored only when the layout reads right to left
                    modifier = Modifier.size(24.dp).then(mirroredInRtl()),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StationArtwork(
                logoUrl = state.show.imageUrl,
                size = 120.dp,
                shape = MaterialTheme.shapes.large,
                contentDescription = null,
                modifier = artworkModifier,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.show.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    // Capped so it can never push the author and the count out of the header.
                    maxLines = if (rememberLargeText()) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
                state.show.author?.takeIf { it.isNotBlank() }?.let { author ->
                    Text(
                        text = author,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                val count = state.episodes.size
                if (count > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.podcasts_episode_count, count, count.toString()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

        // The one movement on this screen: the check answers the tap with a single bounce of
        // itself. Icon-local, so the row never shifts, and with system animations off the check
        // simply appears.
        val motionReduced = rememberMotionReduced()
        val subscribeBounce = remember { Animatable(1f) }
        LaunchedEffect(state.subscribed) {
            if (motionReduced || !state.subscribed) {
                subscribeBounce.snapTo(1f)
            } else {
                subscribeBounce.snapTo(0.55f)
                subscribeBounce.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        }

        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (state.subscribed) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    .clickable(onClick = onToggleSubscription)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.subscribed) {
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(18.dp)
                            .scale(subscribeBounce.value),
                    )
                }
                Text(
                    text = stringResource(
                        if (state.subscribed) R.string.podcasts_subscribed else R.string.podcasts_subscribe,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.subscribed) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.podcasts_episodes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.episodes.isNotEmpty() -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp + bottomBarHeight),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.truncated) {
                        item {
                            Text(
                                text = stringResource(R.string.podcasts_truncated),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                    items(state.episodes, key = { it.id }) { episode ->
                        EpisodeRow(
                            episode = episode,
                            playing = episode.id == playingEpisodeId,
                            download = state.downloads[episode.id] ?: EpisodeDownloadState.NotDownloaded,
                            onClick = { onPlayEpisode(episode) },
                            onDownload = { onDownload(episode) },
                            onCancelDownload = { onCancelDownload(episode) },
                            onRemoveDownload = { onRemoveDownload(episode) },
                            onLongClick = { sheetEpisode = episode },
                        )
                    }
                }

                state.loading -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomBarHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp,
                    )
                }

                state.failure != null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                        .padding(bottom = bottomBarHeight),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(
                            when (state.failure) {
                                ShowFailure.NoFeed -> R.string.podcasts_no_feed
                                ShowFailure.TooLarge -> R.string.podcasts_feed_too_large
                                ShowFailure.Empty -> R.string.podcasts_feed_empty
                                ShowFailure.Unreachable -> R.string.podcasts_unreachable
                                ShowFailure.NotAFeed -> R.string.podcasts_feed_failed
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) {
                        Text(text = stringResource(R.string.podcasts_retry))
                    }
                }
            }
        }
    }

    sheetEpisode?.let { episode ->
        EpisodeSheet(
            episode = episode,
            show = state.show,
            download = state.downloads[episode.id] ?: EpisodeDownloadState.NotDownloaded,
            onPlay = {
                sheetEpisode = null
                onPlayEpisode(episode)
            },
            onDownload = {
                sheetEpisode = null
                onDownload(episode)
            },
            onCancelDownload = {
                sheetEpisode = null
                onCancelDownload(episode)
            },
            onRemoveDownload = {
                sheetEpisode = null
                onRemoveDownload(episode)
            },
            onShare = {
                sheetEpisode = null
                onShareEpisode(episode)
            },
            onDismiss = { sheetEpisode = null },
        )
    }

    state.blockedEpisode?.let { episode ->
        AlertDialog(
            onDismissRequest = onDismissBlocked,
            title = { Text(stringResource(R.string.podcasts_mobile_data_blocked)) },
            text = { Text(stringResource(R.string.podcasts_mobile_data_blocked_body)) },
            confirmButton = {
                TextButton(onClick = { onDownloadAnyway(episode) }) {
                    Text(stringResource(R.string.podcasts_download_anyway))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBlocked) {
                    Text(stringResource(R.string.podcasts_cancel))
                }
            },
        )
    }
}

/** The episode sheet: the same structure as the station sheet, one action per full-height row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeSheet(
    episode: PodcastEpisode,
    show: PodcastShow,
    download: EpisodeDownloadState,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    MawjaSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StationArtwork(
                    logoUrl = episode.imageUrl ?: show.imageUrl,
                    size = 56.dp,
                    shape = MaterialTheme.shapes.medium,
                    contentDescription = null,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = show.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SheetAction(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_play,
                label = stringResource(R.string.podcasts_play_episode),
                onClick = onPlay,
            )
            when (download) {
                is EpisodeDownloadState.Downloading -> SheetAction(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_download,
                    label = stringResource(R.string.podcasts_cancel_download),
                    onClick = onCancelDownload,
                )
                EpisodeDownloadState.Downloaded -> SheetAction(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                    label = stringResource(R.string.podcasts_delete_download),
                    onClick = onRemoveDownload,
                )
                else -> SheetAction(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_download,
                    label = stringResource(R.string.podcasts_download),
                    onClick = onDownload,
                )
            }
            SheetAction(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_share,
                label = stringResource(R.string.podcasts_share),
                onClick = onShare,
            )
        }
    }
}

@Composable
private fun SheetAction(icon: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .height(56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MawjaIcon(
            icon = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun EpisodeRow(
    episode: PodcastEpisode,
    playing: Boolean,
    download: EpisodeDownloadState,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onLongClick: () -> Unit,
) {
    // The subscribe button is the one filled action on this screen, so a row is plain text until it
    // is the row being played, and then it is the thing that lights up.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                if (playing) Containers.selectedFill() else Containers.listFill(),
            )
            .then(if (playing) Modifier.border(Containers.selectedBorder()) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = episodeMeta(episode, LocalConfiguration.current.locales[0])
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (playing) {
            MawjaIcon(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_pause,
                contentDescription = stringResource(R.string.podcasts_play_episode),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DownloadButton(
            state = download,
            onDownload = onDownload,
            onCancel = onCancelDownload,
            onRemove = onRemoveDownload,
        )
    }
}

/**
 * The published date and the duration, when the feed gave one. Latin digits, as the app writes
 * numbers, with the month named in the app's own language rather than a list kept in the code.
 */
private fun episodeMeta(episode: PodcastEpisode, locale: Locale): String = buildList {
    episode.publishedAt?.let { add(formatDate(it, locale)) }
    episode.duration?.let { add(formatDuration(it)) }
}.joinToString(" \u00B7 ")

private fun formatDate(instant: Instant, locale: Locale): String {
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    val month = date.format(DateTimeFormatter.ofPattern("MMMM", locale))
    return "${date.dayOfMonth} $month"
}

private fun formatDuration(duration: Duration): String {
    val total = duration.seconds.coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}
