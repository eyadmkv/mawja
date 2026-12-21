package com.eyadmkv.mawja.feature.search

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.StationListItem
import com.eyadmkv.mawja.core.ui.component.stationMeta
import com.eyadmkv.mawja.core.ui.component.stationRowShape
import com.eyadmkv.mawja.core.ui.component.StationTile
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.mirroredInRtl

/**
 * Search: the same rows as the stream, so a result looks like the thing you were already looking at.
 * Results land 300 ms after typing stops (the ViewModel's debounce), not once per keystroke.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    favorites: Set<String>,
    layout: LayoutMode,
    playingId: String?,
    levels: FloatArray,
    onQueryChange: (String) -> Unit,
    onPlay: (Station) -> Unit,
    onToggleFavorite: (Station, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Room for the floating player bar, so the last result is reachable. */
    bottomBarHeight: Dp = 0.dp,
) {
    val showCity = remember(state.results) {
        val names = state.results.map { it.name }
        val duplicateNames = names.size != names.distinct().size
        val cities = state.results.mapNotNull { it.city }.distinct()
        duplicateNames || cities.size > 1
    }

    // Search opens with the keyboard up and the cursor in the field: nobody comes here to do
    // anything else first. A query that is already there (coming back) is left alone.
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        if (state.query.isEmpty()) focusRequester.requestFocus()
    }
    // Only the playing station draws the wave; the rest get a quiet array, so a level update does
    // not recompose every visible tile.
    val quietLevels = remember(levels.size) { FloatArray(levels.size) }
    val dim by animateFloatAsState(if (state.isSearching) 0.45f else 1f, label = "search-dim")

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.search_back),
                    // the glyph points left, and is mirrored only when the layout reads right to left
                    modifier = mirroredInRtl(),
                )
            }
            TextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
                    .focusRequester(focusRequester),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            MawjaIcon(
                                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_close,
                                contentDescription = stringResource(R.string.search_clear),
                            )
                        }
                    } else if (state.isSearching) {
                        // Progress lives in the field that was typed into, not in a corner.
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // Search is the keyboard's own button: pressing it puts the keyboard away so the
                // results are all that is on screen.
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }

        if (state.query.isNotBlank() && !state.isSearching && state.results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.search_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        LazyVerticalGrid(
            // While a new search is in flight the old results stay, dimmed, so they read as stale
            // rather than as the answer to what was just typed.
            modifier = Modifier.graphicsLayer { alpha = dim },
            columns = GridCells.Fixed(if (layout == LayoutMode.Grid) 2 else 1),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp + bottomBarHeight),
        ) {
            itemsIndexed(
                items = state.results,
                key = { _, station -> station.id },
                span = { _, _ -> GridItemSpan(1) },
            ) { index, station ->
                if (layout == LayoutMode.Grid) {
                    StationTile(
                        station = station,
                        saved = station.id in favorites,
                        playing = playingId == station.id,
                        levels = if (playingId == station.id) levels else quietLevels,
                        onClick = { onPlay(station) },
                        onToggleFavorite = { onToggleFavorite(station, station.id !in favorites) },
                        modifier = Modifier
                            .animateItem()
                            .padding(4.dp),
                    )
                    return@itemsIndexed
                }
                StationListItem(
                    station = station,
                    saved = station.id in favorites,
                    shape = stationRowShape(index, state.results.size),
                    subtitle = stationMeta(station, withCity = showCity).ifEmpty { null },
                    onClick = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station, station.id !in favorites) },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 8.dp),
                )
            }
        }
    }
}
