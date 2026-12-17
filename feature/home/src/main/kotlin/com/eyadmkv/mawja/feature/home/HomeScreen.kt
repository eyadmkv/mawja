package com.eyadmkv.mawja.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.Country
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.CountryFlag
import com.eyadmkv.mawja.core.ui.component.LiveChip
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.component.StationListItem
import com.eyadmkv.mawja.core.ui.component.StationWave
import com.eyadmkv.mawja.core.ui.component.WaveMark
import com.eyadmkv.mawja.core.ui.component.stationMeta
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import kotlinx.coroutines.launch

/**
 * Home is one surface, not three screens that swap.
 *
 * The playing station is a card at the top of the same stream the stations are in. Scrolling takes
 * it away and leaves the persistent bar carrying the same wave, so there is exactly one player
 * control on screen at any moment and the wave has one home.
 *
 * The scrim behind the status bar is not decoration: without it the rows collide with the clock
 * once the list slides up.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    favorites: Set<String>,
    playing: Station?,
    isPlaying: Boolean,
    buffering: Boolean,
    levels: FloatArray,
    onPlay: (Station) -> Unit,
    onToggleFavorite: (Station, Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onSearch: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
    onCountrySelected: (String) -> Unit,
    onCollapseChange: (Float) -> Unit,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    var countrySheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val savedMessage = stringResource(R.string.home_saved_to_favorites)
    val removedMessage = stringResource(R.string.home_removed_from_favorites)
    val undoLabel = stringResource(R.string.action_undo)

    val collapse by remember {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / HERO_COLLAPSE_PX).coerceIn(0f, 1f)
            }
        }
    }
    LaunchedEffect(collapse) { onCollapseChange(collapse) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = APP_BAR_HEIGHT, bottom = 8.dp),
        ) {
            if (playing != null) {
                item(key = "playing") {
                    PlayingCard(
                        station = playing,
                        playing = isPlaying,
                        buffering = buffering,
                        levels = levels,
                        onTogglePlay = onTogglePlay,
                        onOpen = onOpenNowPlaying,
                        artworkModifier = artworkModifier,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 18.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_top_heading),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onSettings) {
                        MawjaIcon(
                            icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_settings,
                            contentDescription = stringResource(com.eyadmkv.mawja.core.ui.R.string.settings_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onFavorites) {
                        MawjaIcon(
                            icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_favorite,
                            contentDescription = stringResource(com.eyadmkv.mawja.core.ui.R.string.favorites_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CountryPill(
                        label = state.countryLabel,
                        onClick = { countrySheet = true },
                    )
                }
            }

            if (state.isLoading) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (state.offline) {
                item(key = "offline") {
                    Text(
                        text = stringResource(R.string.home_offline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            itemsIndexed(state.stations, key = { _, station -> station.id }) { index, station ->
                StationListItem(
                    station = station,
                    saved = station.id in favorites,
                    shape = rowShape(index, state.stations.size),
                    onClick = { onPlay(station) },
                    onToggleFavorite = {
                        val nowSaved = station.id !in favorites
                        onToggleFavorite(station, nowSaved)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = if (nowSaved) savedMessage else removedMessage,
                                actionLabel = undoLabel,
                                withDismissAction = true,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                onToggleFavorite(station, !nowSaved)
                            }
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        TopBar(
            collapse = collapse,
            playing = isPlaying,
            levels = levels,
            onSearch = onSearch,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (countrySheet) {
            CountrySheet(
                selected = state.countryCode,
                onSelect = { code ->
                    countrySheet = false
                    onCountrySelected(code)
                },
                onDismiss = { countrySheet = false },
            )
        }
    }
}

@Composable
private fun TopBar(
    collapse: Float,
    playing: Boolean,
    levels: FloatArray,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    val appBarAlpha = (1f - collapse * 1.6f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to background,
                    0.6f to background.copy(alpha = 0.92f),
                    1f to Color.Transparent,
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .graphicsLayer { alpha = appBarAlpha }
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WaveMark(
                    levels = levels,
                    playing = playing,
                    modifier = Modifier
                        .height(26.dp)
                        .width(76.dp),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
            IconButton(onClick = onSearch) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_search,
                    contentDescription = stringResource(R.string.home_search),
                )
            }
        }
    }
}

@Composable
private fun PlayingCard(
    station: Station,
    playing: Boolean,
    buffering: Boolean,
    levels: FloatArray,
    onTogglePlay: () -> Unit,
    onOpen: () -> Unit,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onOpen)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StationArtwork(
                logoUrl = station.logoUrl,
                size = 92.dp,
                shape = MaterialTheme.shapes.large,
                contentDescription = null,
                modifier = artworkModifier,
            )
            Column(modifier = Modifier.padding(start = 14.dp)) {
                LiveChip()
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
                val meta = stationMeta(station)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        StationWave(
            levels = levels,
            playing = playing && !buffering,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(36.dp),
        )

        Row(
            modifier = Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayPauseButton(
                playing = playing,
                buffering = buffering,
                onClick = onTogglePlay,
                size = 56.dp,
            )
            Text(
                text = stringResource(R.string.home_now_playing),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

/** The list is one container: only the first and last rows get the rounded ends. */
private fun rowShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 16.dp else 0.dp
    val bottom = if (index == count - 1) 16.dp else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** How far the card has to travel before it counts as gone. */
private val HERO_COLLAPSE_PX = 220f

private val APP_BAR_HEIGHT = 56.dp

/**
 * A flag is only drawn when the device's emoji font actually has the glyph, so a phone with a
 * cut-down emoji set shows the country name alone rather than an empty box.
 */
/**
 * The market switcher. The section header is the control, so there is no extra chrome: tapping
 * "الأكثر استماعًا في مصر" opens this list, and the current market is marked.
 */
/**
 * The market control. It looks like a control on purpose: the heading alone was tappable before
 * and nothing said so, which is how a switcher goes unfound. The pill is the only target, 48dp
 * tall, and the chevron is a down chevron, which has no left or right to mirror in RTL.
 */
@Composable
private fun CountryPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        MawjaIcon(
            icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_down,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 6.dp)
                .size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountrySheet(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Text(
            text = stringResource(R.string.home_choose_country),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        )
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(Countries.all, key = { it.code }) { country: Country ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { onSelect(country.code) }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // The flag leads on the right in RTL; the name runs away from it.
                    CountryFlag(
                        countryCode = country.code,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text(
                        text = country.arabicName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (country.code == selected) {
                        MawjaIcon(
                            icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
