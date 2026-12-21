package com.eyadmkv.mawja.feature.podcasts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.eyadmkv.mawja.core.ui.mirroredInRtl
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.data.DownloadedEpisode
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.Containers
import androidx.compose.foundation.layout.heightIn
import com.eyadmkv.mawja.core.ui.theme.rememberLargeText

/**
 * What is on the phone: every downloaded episode, what it takes, and a way to delete it.
 *
 * Sizes come from the files when this list is built, so they are what the phone is actually holding
 * rather than what the download said at the time.
 */
@Composable
fun DownloadsScreen(
    state: DownloadsUiState,
    onPlay: (DownloadedEpisode) -> Unit,
    onDelete: (DownloadedEpisode) -> Unit,
    onRestore: (DownloadedEpisode) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarHeight: Dp = 0.dp,
) {
    val largeText = rememberLargeText()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.podcasts_download_deleted)
    val undoLabel = stringResource(R.string.podcasts_undo)

    Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.podcasts_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    // the glyph points left, and is mirrored only when the layout reads right to left
                    modifier = Modifier
                        .size(24.dp)
                        .then(mirroredInRtl()),
                )
            }
            Text(
                text = stringResource(R.string.podcasts_downloads_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (state.episodes.isNotEmpty()) {
                Text(
                    text = formatBytes(state.totalBytes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.episodes.isEmpty() && !state.loading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
                    .padding(bottom = bottomBarHeight),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.podcasts_downloads_empty),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.podcasts_downloads_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp + bottomBarHeight),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.episodes, key = { it.episodeId }) { episode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(Containers.listFill())
                            .clickable { onPlay(episode) }
                            .heightIn(min = 70.dp)
                            .padding(vertical = if (largeText) 8.dp else 0.dp)
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = episode.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = if (largeText) 2 else 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = episode.showTitle + " · " + formatBytes(episode.file()?.length() ?: 0L),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            IconButton(onClick = {
                                onDelete(episode)
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = deletedMessage,
                                        actionLabel = undoLabel,
                                        withDismissAction = true,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) onRestore(episode)
                                }
                            }) {
                                MawjaIcon(
                                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_delete,
                                    contentDescription = stringResource(R.string.podcasts_delete_download),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeight + 8.dp),
        )
    }
}

/**
 * Sizes as a person reads them: megabytes with one decimal, kilobytes below that.
 *
 * The number and its unit are isolated as a left-to-right run. Without that, an RTL paragraph
 * moves the unit to the wrong side of the digits and "3.4 MB" reads as "MB 3.4".
 */
internal fun formatBytes(bytes: Long): String = "\u2066" + formatBytesLtr(bytes) + "\u2069"

internal fun formatBytesLtr(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> "%.1f GB".format(bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> "%.1f MB".format(bytes / 1_000_000.0)
    bytes >= 1_000L -> "%d KB".format(bytes / 1_000L)
    else -> "$bytes B"
}