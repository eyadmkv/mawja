package com.eyadmkv.mawja.feature.podcasts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.podcast.DirectoryResult
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.ui.component.FavoriteButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.Containers

/**
 * The podcasts tab root: what is on the chart, a search field that replaces it once something is
 * typed, and genre chips that narrow it.
 *
 * A show's saved state is the star's shape, filled or outline, never its colour alone. Nothing here
 * plays audio yet: an episode is played from its show page, so the tab has no play control of its
 * own and the signal orange does not appear on this screen.
 */
@Composable
fun PodcastsScreen(
    state: PodcastsUiState,
    countryName: String,
    onQueryChange: (String) -> Unit,
    onGenre: (String?) -> Unit,
    onToggleSubscription: (PodcastShow) -> Unit,
    onOpenShow: (PodcastShow) -> Unit,
    onRetry: () -> Unit,
    onDownloads: () -> Unit,
    modifier: Modifier = Modifier,
    /** The show whose page is open, whose artwork is the element the zoom starts from. */
    sharedArtworkShowId: String? = null,
    sharedArtwork: Modifier = Modifier,
    bottomBarHeight: Dp = 0.dp,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.podcasts_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDownloads) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_download,
                    contentDescription = stringResource(R.string.podcasts_downloads_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TextField(
            value = state.query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.podcasts_search_placeholder)) },
            leadingIcon = {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GenreChip(
                label = stringResource(R.string.podcasts_chart),
                active = state.genre == null && !state.searching,
                onClick = { onGenre(null) },
            )
            PODCAST_GENRES.forEach { genre ->
                GenreChip(
                    label = genreLabel(genre),
                    active = state.genre == genre,
                    onClick = { onGenre(genre) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    state.searching -> stringResource(R.string.podcasts_results)
                    state.genre != null -> genreLabel(state.genre)
                    else -> stringResource(R.string.podcasts_chart_in, countryName)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // A new question keeps the old answer on screen, so the waiting is said here.
            if (state.loading && state.shows.isNotEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.shows.isNotEmpty() -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp + bottomBarHeight),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.failure != null) {
                        item { FailureBanner(reason = state.failure, onRetry = onRetry) }
                    }
                    items(state.shows, key = { it.id }) { show ->
                        ShowRow(
                            show = show,
                            subscribed = show.id in state.subscribed,
                            onClick = { onOpenShow(show) },
                            onToggleSubscription = { onToggleSubscription(show) },
                            artModifier = if (show.id == sharedArtworkShowId) sharedArtwork else Modifier,
                        )
                    }
                }

                state.failure != null -> CenteredMessage(
                    title = when (state.failure) {
                        DirectoryResult.Reason.THROTTLED -> stringResource(R.string.podcasts_throttled)
                        DirectoryResult.Reason.UNAVAILABLE -> stringResource(R.string.podcasts_offline)
                        else -> stringResource(R.string.podcasts_failed)
                    },
                    body = when (state.failure) {
                        DirectoryResult.Reason.THROTTLED -> stringResource(R.string.podcasts_throttled_body)
                        DirectoryResult.Reason.UNAVAILABLE -> stringResource(R.string.podcasts_offline_body)
                        else -> stringResource(R.string.podcasts_failed_body)
                    },
                    action = stringResource(R.string.podcasts_retry),
                    onAction = onRetry,
                    bottomBarHeight = bottomBarHeight,
                )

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

                state.empty -> CenteredMessage(
                    title = stringResource(R.string.podcasts_empty),
                    body = stringResource(R.string.podcasts_empty_body),
                    action = stringResource(R.string.podcasts_clear),
                    onAction = { onGenre(null) },
                    bottomBarHeight = bottomBarHeight,
                )
            }
        }
    }
}

@Composable
private fun genreLabel(genre: String): String = when (genre) {
    "Education" -> stringResource(R.string.genre_education)
    "Comedy" -> stringResource(R.string.genre_comedy)
    "News" -> stringResource(R.string.genre_news)
    "Society & Culture" -> stringResource(R.string.genre_society)
    "Arts" -> stringResource(R.string.genre_arts)
    "Business" -> stringResource(R.string.genre_business)
    else -> genre
}

@Composable
private fun GenreChip(label: String, active: Boolean, onClick: () -> Unit) {
    // 48dp of touch target around a chip that keeps its own size.
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

/** A show row: artwork, title, publisher, the star, and the way in. */
@Composable
private fun ShowRow(
    show: PodcastShow,
    subscribed: Boolean,
    onClick: () -> Unit,
    onToggleSubscription: () -> Unit,
    artModifier: Modifier = Modifier,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Containers.listFill())
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 4.dp)
            .height(70.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationArtwork(
            logoUrl = show.imageUrl,
            size = 56.dp,
            shape = MaterialTheme.shapes.medium,
            contentDescription = null,
            modifier = artModifier,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = show.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            show.author?.takeIf { it.isNotBlank() }?.let { author ->
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FavoriteButton(saved = subscribed, onToggle = onToggleSubscription)
    }
}

@Composable
private fun FailureBanner(reason: DirectoryResult.Reason, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = when (reason) {
                DirectoryResult.Reason.THROTTLED -> stringResource(R.string.podcasts_throttled)
                DirectoryResult.Reason.UNAVAILABLE -> stringResource(R.string.podcasts_offline)
                else -> stringResource(R.string.podcasts_failed)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.podcasts_retry))
        }
    }
}

@Composable
private fun CenteredMessage(
    title: String,
    body: String,
    action: String?,
    onAction: () -> Unit,
    bottomBarHeight: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = bottomBarHeight),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (action != null) {
            TextButton(onClick = onAction, modifier = Modifier.padding(top = 8.dp)) {
                Text(text = action)
            }
        }
    }
}
