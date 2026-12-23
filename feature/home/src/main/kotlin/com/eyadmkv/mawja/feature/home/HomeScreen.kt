package com.eyadmkv.mawja.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.CountrySheet
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.component.StationListItem
import com.eyadmkv.mawja.core.ui.component.StationTile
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

    val density = LocalDensity.current
    // The scroll distance that counts as the card being gone, in dp so it feels the same on every
    // density; it was a fixed 220 pixels, which is half the distance on a denser screen.
    val heroCollapsePx = with(density) { HERO_COLLAPSE.toPx() }
    val collapse by remember(heroCollapsePx) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / heroCollapsePx).coerceIn(0f, 1f)
            }
        }
    }
    // Reported from outside composition: a scroll frame moves the top bar and the card in the draw
    // phase and tells the caller, and nothing here is recomposed for it.
    val latestOnCollapseChange by rememberUpdatedState(onCollapseChange)
    LaunchedEffect(listState) {
        snapshotFlow { collapse }.collect { latestOnCollapseChange(it) }
    }

    // The app bar is the row's own 64dp plus whatever the status bar is on this phone. A fixed 88dp
    // assumed a 24dp status bar, so a taller one (a camera cutout) let the first row slide under it.
    val appBarHeight = 64.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Only the station that is playing draws the wave; every other row gets the same quiet array, so
    // a level update does not recompose the whole visible list.
    val quietLevels = remember(levels.size) { FloatArray(levels.size) }

    // The card is drawn over the list, so the list has to make room for it by itself: the grid's
    // top padding grows by exactly the card's measured height, over the same beat as the card
    // arriving, so nothing is ever covered and nothing jumps.
    var playingCardHeight by remember { mutableStateOf(0.dp) }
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
    // Saving or removing from either layout says so and offers to take it back. Only one message
    // is ever up: a second tap replaces the first rather than queueing behind it.
    val toggleWithUndo: (Station) -> Unit = { station ->
        val nowSaved = station.id !in favorites
        onToggleFavorite(station, nowSaved)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = if (nowSaved) savedMessage else removedMessage,
                actionLabel = undoLabel,
                withDismissAction = true,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onToggleFavorite(station, !nowSaved)
            }
        }
    }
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
                top = appBarHeight + reservedForCard,
                bottom = 8.dp + bottomBarHeight,
            ),
        ) {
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
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    IconButton(onClick = onSettings) {
                        MawjaIcon(
                            icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_settings,
                            contentDescription = stringResource(com.eyadmkv.mawja.core.ui.R.string.settings_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CountryPill(
                        label = Countries.nameOf(
                            state.countryCode,
                            LocalConfiguration.current.locales[0].language,
                        ),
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

            if (state.recent.isNotEmpty()) {
                item(key = "recent-title", span = { GridItemSpan(maxLineSpan) }) { SectionTitle(R.string.home_recent) }
                itemsIndexed(
                    items = state.recent,
                    key = { _, station -> "recent-" + station.id },
                    span = { _, _ -> GridItemSpan(maxLineSpan) },
                ) { index, station ->
                    StationListItem(
                        station = station,
                        saved = station.id in favorites,
                        shape = stationRowShape(index, state.recent.size),
                        subtitle = stationMeta(station).ifEmpty { station.city },
                        onClick = { onPlay(station) },
                        onToggleFavorite = { toggleWithUndo(station) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                item(key = "top-title", span = { GridItemSpan(maxLineSpan) }) { SectionTitle(R.string.home_top) }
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
                        levels = if (playing?.id == station.id) levels else quietLevels,
                        onClick = { onPlay(station) },
                        onToggleFavorite = { toggleWithUndo(station) },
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
                    onToggleFavorite = { toggleWithUndo(station) },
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
                    .padding(top = appBarHeight)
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
            collapse = { collapse },
            playing = isPlaying,
            levels = levels,
            onSearch = onSearch,
            layout = layout,
            onToggleLayout = onToggleLayout,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Above the bars: the tab bar and the player bar are drawn over this screen, and a message
        // at its bottom edge was underneath them where nobody could read it or tap undo.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeight),
        )

        if (countrySheet) {
            CountrySheet(
                title = stringResource(R.string.home_choose_country),
                selected = state.countryCode,
                onSelect = onCountrySelected,
                onDismiss = { countrySheet = false },
            )
        }
    }
}

@Composable
private fun TopBar(
    collapse: () -> Float,
    playing: Boolean,
    levels: FloatArray,
    onSearch: () -> Unit,
    layout: LayoutMode,
    onToggleLayout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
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
                .graphicsLayer { alpha = (1f - collapse() * 1.6f).coerceIn(0f, 1f) }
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
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(16.dp),
    ) {
        // The play control sits beside the name, where the thumb already is, instead of in a row of
        // its own: the card is a row shorter and the main control is one tap from the title.
        Row(verticalAlignment = Alignment.CenterVertically) {
            StationArtwork(
                logoUrl = station.logoUrl,
                size = 92.dp,
                shape = MaterialTheme.shapes.large,
                contentDescription = null,
                modifier = artworkModifier,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = stationMeta(station)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PlayPauseButton(
                playing = playing,
                buffering = buffering,
                onClick = onTogglePlay,
                size = 56.dp,
            )
        }

        StationWave(
            levels = levels,
            playing = playing && !buffering,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(36.dp),
        )
    }
}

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

/** How far the list scrolls before the playing card counts as gone. */
private val HERO_COLLAPSE = 84.dp

/** How long the card takes to arrive, and how long the list takes to make room for it. */
private const val CARD_APPEAR_MS = 220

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
            .clickable(role = Role.Button, onClick = onClick)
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

@Composable
private fun SectionTitle(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { heading() },
    )
}
