package com.eyadmkv.mawja.feature.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.StationListItem
import com.eyadmkv.mawja.core.ui.component.StationTile
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon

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
) {
    val showCity = remember(state.results) {
        val names = state.results.map { it.name }
        val duplicateNames = names.size != names.distinct().size
        val cities = state.results.mapNotNull { it.city }.distinct()
        duplicateNames || cities.size > 1
    }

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
                    // the glyph points left; RTL needs it pointing right
                    modifier = Modifier.graphicsLayer { scaleX = -1f },
                )
            }
            TextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        }

        when {
            state.isSearching -> Unit

            state.query.isNotBlank() && !state.isSearching && state.results.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 32.dp),
                ) {
                    Text(
                        text = stringResource(R.string.search_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyVerticalGrid(
            // Switching modes is a layout change, so it moves rather than swapping.
            modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.defaultEffectsSpec()),
            columns = GridCells.Fixed(if (layout == LayoutMode.Grid) 2 else 1),
            contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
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
                        levels = levels,
                        onClick = { onPlay(station) },
                        onToggleFavorite = { onToggleFavorite(station, station.id !in favorites) },
                        modifier = Modifier.padding(4.dp),
                    )
                    return@itemsIndexed
                }
                StationListItem(
                    station = station,
                    saved = station.id in favorites,
                    shape = rowShape(index, state.results.size),
                    subtitle = if (showCity) station.city else null,
                    onClick = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station, station.id !in favorites) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

private fun rowShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 16.dp else 0.dp
    val bottom = if (index == count - 1) 16.dp else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
