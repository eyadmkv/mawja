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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.collect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.Country
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.CountryFlag
import com.eyadmkv.mawja.core.ui.component.LiveChip
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.component.StationListItem
import com.eyadmkv.mawja.core.ui.component.StationTile
import com.eyadmkv.mawja.core.ui.theme.Containers
import com.eyadmkv.mawja.core.ui.component.StationWave
import com.eyadmkv.mawja.core.ui.component.WaveMark
import com.eyadmkv.mawja.core.ui.component.stationMeta
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.component.stationRowShape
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
    layout: LayoutMode,
    onSearch: () -> Unit,
    onToggleLayout: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
    onOpenBroadcast: () -> Unit,
    onCountrySelected: (String) -> Unit,
    onCollapseChange: (Float) -> Unit,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
    /** Room for the bottom bar, so the last station is never trapped underneath it. */
    bottomBarHeight: Dp = 0.dp,
) {
    var countrySheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyGridState()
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

    // The card is drawn over the list, so the list has to make room for it by itself: the grid's
    // top padding grows by exactly the card's measured height, over the same beat as the card
    // arriving, so nothing is ever covered and nothing jumps.
    var playingCardHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val reservedForCard by animateDpAsState(
        targetValue = if (playing != null) playingCardHeight else 0.dp,
        animationSpec = tween(durationMillis = CARD_APPEAR_MS),
        label = "playing-card-space",
    )

    // How far the list has scrolled past the card's own reserved space, in pixels. The reserved
    // padding is part of the scrolling content, so the card is moved by the same amount: it travels
    // with the space it was given and simply leaves the top of the screen, instead of staying put
    // while the list slides out from under it.
    // Where the list puts its first item when it is at rest, measured rather than assumed.
    //
    // The previous version computed the travel as "content padding minus the first item's offset",
    // which quietly assumed the reported item offset includes the top padding. It does not: at rest
    // the first item reports an offset at or above zero, so the subtraction produced the whole card
    // height and the card was translated off the screen the moment playback started, leaving the
    // space reserved and empty. Measuring the resting offset and travelling by the difference is
    // true whatever the layout reports, and it survives a rotation or a padding change because it is
    // re-measured every time the list is at rest.
    var restFirstOffsetPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(listState) {
        snapshotFlow {
            val atRest = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            atRest to listState.layoutInfo.visibleItemsInfo.firstOrNull()?.offset?.y
        }.collect { (atRest, offset) ->
            if (atRest && offset != null) restFirstOffsetPx = offset
        }
    }
    val cardTravelPx by remember(density) {
        derivedStateOf {
            // A grid item's offset is a point; only the vertical part matters here.
            val firstOffset = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.offset?.y
                ?: return@derivedStateOf 0f
            val cardPx = with(density) { playingCardHeight.toPx() }
            cardTravel(restFirstOffsetPx, firstOffset, cardPx)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (layout == LayoutMode.Grid) 2 else 1),
            state = listState,
            contentPadding = PaddingValues(
                start = 8.dp,
                end = 8.dp,
                top = APP_BAR_HEIGHT + reservedForCard,
                bottom = 8.dp + bottomBarHeight,
            ),
        ) {
            item(key = "broadcast", span = { GridItemSpan(maxLineSpan) }) {
                // One row, clearly marked as someone else's player: it is not a station and tapping
                // it does not start the app's own playback.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(Containers.listFill())
                        .clickable(onClick = onOpenBroadcast)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.broadcast_entry_title),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.broadcast_entry_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_left,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_top_heading),
                        style = MaterialTheme.typography.titleMediumEmphasized,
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
                    CountryPill(
                        label = state.countryLabel,
                        onClick = { countrySheet = true },
                    )
                }
            }

            if (state.isLoading) {
                item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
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
                item(key = "offline", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.home_offline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            itemsIndexed(
                items = state.stations,
                key = { _, station -> station.id },
                span = { _, _ -> GridItemSpan(1) },
            ) { index, station ->
                if (layout == LayoutMode.Grid) {
                    StationTile(
                        station = station,
                        saved = station.id in favorites,
                        playing = playing?.id == station.id && isPlaying,
                        buffering = buffering,
                        levels = levels,
                        onClick = { onPlay(station) },
                        onToggleFavorite = { onToggleFavorite(station, station.id !in favorites) },
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 8.dp),
                    )
                    return@itemsIndexed
                }
                StationListItem(
                    station = station,
                    saved = station.id in favorites,
                    shape = stationRowShape(index, state.stations.size),
                    subtitle = stationMeta(station).ifEmpty { station.city },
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
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                )
            }
        }

        // The playing card lives over the grid rather than inside it.
        //
        // Inside the grid it was an item that only existed once something was playing, so the first
        // tap inserted a row at the top and every station below moved down under the finger. Drawing
        // it over the grid means the list never changes shape when playback starts: the card
        // arrives, and the rows stay exactly where they were. It still fades and lifts away with the
        // scroll, through the same collapse value, and it is dropped entirely once it has faded so
        // it can never sit there swallowing taps.
        if (playing != null) {
            // The drawing window starts at the bottom edge of the bar, so the card slides under the
            // bar and is cut off there. Without the clip its last sliver showed through the bar as
            // a stray button with no card around it.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = APP_BAR_HEIGHT)
                    .clipToBounds(),
            ) {
                PlayingCard(
                    station = playing,
                    playing = isPlaying,
                    buffering = buffering,
                    levels = levels,
                    onTogglePlay = onTogglePlay,
                    onOpen = onOpenNowPlaying,
                    artworkModifier = artworkModifier,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .onSizeChanged { size -> playingCardHeight = with(density) { size.height.toDp() } }
                        .graphicsLayer { translationY = -cardTravelPx },
                )
            }
        }

        TopBar(
            collapse = collapse,
            playing = isPlaying,
            levels = levels,
            onSearch = onSearch,
            layout = layout,
            onToggleLayout = onToggleLayout,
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
    layout: LayoutMode,
    onToggleLayout: () -> Unit,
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
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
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
            IconButton(onClick = onToggleLayout) {
                // The icon shows the mode you would switch to, not the one you are in.
                MawjaIcon(
                    icon = if (layout == LayoutMode.Grid) {
                        com.eyadmkv.mawja.core.ui.R.drawable.ic_view_list
                    } else {
                        com.eyadmkv.mawja.core.ui.R.drawable.ic_view_grid
                    },
                    contentDescription = stringResource(
                        if (layout == LayoutMode.Grid) R.string.home_show_list else R.string.home_show_grid,
                    ),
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
    // The card does not fade as the list moves: it travels up with the space it was given, so the
    // list sliding under it is the only motion on screen.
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
            Column(modifier = Modifier.padding(start = 12.dp)) {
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayPauseButton(
                playing = playing,
                buffering = buffering,
                onClick = onTogglePlay,
                size = 56.dp,
            )
        }
    }
}

/** The list is one container: only the first and last rows get the rounded ends. */
/** How far the card has to travel before it counts as gone. */
/**
 * How far the playing card has travelled, in pixels.
 *
 * The card is drawn over the list, so it has to move exactly as far as the list has scrolled past
 * the space it reserved. That distance is the difference between where the list puts its first item
 * at rest and where it is now, not the content padding: the padding and the item offset do not
 * measure the same thing, and treating one as the other is what once translated the card off the
 * screen at rest. Clamped to the card's own height, because past that the card is gone.
 */
internal fun cardTravel(restFirstOffsetPx: Int, firstOffsetPx: Int, cardHeightPx: Float): Float =
    (restFirstOffsetPx - firstOffsetPx).toFloat().coerceIn(0f, cardHeightPx.coerceAtLeast(0f))

private val HERO_COLLAPSE_PX = 220f

/** How long the card takes to arrive, and how long the list takes to make room for it. */
private const val CARD_APPEAR_MS = 220

// The bar's real height: the 48dp row plus 8dp above and below it, plus the status bar inset the
// row adds itself. A smaller number lets the first card slide under the scrim.
private val APP_BAR_HEIGHT = 88.dp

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
        // Same plane as every other sheet and every list row: Low measures 1.051:1 against the page
        // in light and 1.080:1 in dark, which is the page with a seam around it.
        containerColor = Containers.listFill(),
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
