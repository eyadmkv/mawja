package com.eyadmkv.mawja.feature.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.Intent
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.model.StationOrder
import com.eyadmkv.mawja.core.ui.component.StationListItem
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon

/** One filter value: what the directory is asked for, and what the row and the chip call it. */
private data class FilterOption(val value: String?, @StringRes val label: Int)

private val GENRES = listOf(
    FilterOption(null, R.string.explore_all),
    FilterOption("quran", R.string.genre_quran),
    FilterOption("islamic", R.string.genre_islamic),
    FilterOption("pop", R.string.genre_pop),
    FilterOption("news", R.string.genre_news),
    FilterOption("classical", R.string.genre_classical),
    FilterOption("tarab", R.string.genre_tarab),
    FilterOption("sport", R.string.genre_sport),
    FilterOption("comedy", R.string.genre_comedy),
    FilterOption("talk", R.string.genre_talk),
)

private val LANGUAGES = listOf(
    FilterOption(null, R.string.explore_all),
    FilterOption("arabic", R.string.language_arabic),
    FilterOption("english", R.string.language_english),
    FilterOption("french", R.string.language_french),
)

private enum class Picker { Genre, Language, Country }

/**
 * Explore: what the directory has, narrowed by one filter per dimension and ordered by popularity.
 *
 * The list is the same station row Home uses, so the two screens cannot drift, and a long press
 * opens the station sheet instead of pushing a screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    favorites: Set<String>,
    playingId: String?,
    onPlay: (Station) -> Unit,
    onToggleFavorite: (Station, Boolean) -> Unit,
    onGenre: (String?) -> Unit,
    onLanguage: (String?) -> Unit,
    onCountry: (String?) -> Unit,
    onOrder: (StationOrder) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    /** Room for the bar, so the last station is never trapped underneath it. */
    bottomBarHeight: Dp = 0.dp,
) {
    var picker by remember { mutableStateOf<Picker?>(null) }
    var sheetStation by remember { mutableStateOf<Station?>(null) }
    var sortOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.explore_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 12.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onSearch) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_search,
                    contentDescription = stringResource(R.string.explore_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PickerChip(
                dimension = stringResource(R.string.explore_genre),
                value = genreLabel(state.genre),
                active = state.genre != null,
                onClick = { picker = Picker.Genre },
            )
            PickerChip(
                dimension = stringResource(R.string.explore_language),
                value = languageLabel(state.language),
                active = state.language != null,
                onClick = { picker = Picker.Language },
            )
            PickerChip(
                dimension = stringResource(R.string.explore_country),
                value = countryLabel(state.countryCode),
                active = state.countryCode != null,
                onClick = { picker = Picker.Country },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.explore_stations),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // The list is never blanked while a filter changes, so the waiting is said here.
            if (state.loading && state.stations.isNotEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Box {
                TextButton(onClick = { sortOpen = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        text = orderLabel(state.order),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_down,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                    StationOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = { Text(orderLabel(order)) },
                            onClick = {
                                sortOpen = false
                                onOrder(order)
                            },
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.stations.isNotEmpty() -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp + bottomBarHeight),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.offline) {
                        item { OfflineBanner(onRetry = onRetry) }
                    }
                    items(state.stations, key = { it.id }) { station ->
                        StationListItem(
                            station = station,
                            saved = station.id in favorites,
                            shape = MaterialTheme.shapes.large,
                            subtitle = stationMetaLine(station),
                            onClick = { onPlay(station) },
                            onToggleFavorite = { onToggleFavorite(station, station.id !in favorites) },
                            onLongClick = { sheetStation = station },
                        )
                    }
                }

                state.offline -> Message(
                    title = stringResource(R.string.explore_offline),
                    body = stringResource(R.string.explore_offline_body),
                    action = stringResource(R.string.explore_retry),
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

                state.loaded -> Message(
                    title = stringResource(R.string.explore_empty),
                    body = stringResource(R.string.explore_empty_body),
                    action = if (state.hasFilters) stringResource(R.string.explore_clear) else null,
                    onAction = onClearFilters,
                    bottomBarHeight = bottomBarHeight,
                )
            }
        }
    }

    picker?.let { which ->
        FilterSheet(
            title = when (which) {
                Picker.Genre -> stringResource(R.string.explore_genre)
                Picker.Language -> stringResource(R.string.explore_language)
                Picker.Country -> stringResource(R.string.explore_country)
            },
            options = when (which) {
                Picker.Genre -> GENRES.map { it.value to stringResource(it.label) }
                Picker.Language -> LANGUAGES.map { it.value to stringResource(it.label) }
                Picker.Country -> listOf<Pair<String?, String>>(null to stringResource(R.string.explore_all)) +
                    Countries.all.map { it.code to it.arabicName }
            },
            selected = when (which) {
                Picker.Genre -> state.genre
                Picker.Language -> state.language
                Picker.Country -> state.countryCode
            },
            onPick = { value ->
                picker = null
                when (which) {
                    Picker.Genre -> onGenre(value)
                    Picker.Language -> onLanguage(value)
                    Picker.Country -> onCountry(value)
                }
            },
            onDismiss = { picker = null },
        )
    }

    sheetStation?.let { station ->
        StationSheet(
            station = station,
            saved = station.id in favorites,
            onPlay = {
                sheetStation = null
                onPlay(station)
            },
            onToggleFavorite = {
                sheetStation = null
                onToggleFavorite(station, station.id !in favorites)
            },
            onDismiss = { sheetStation = null },
        )
    }
}

@Composable
private fun genreLabel(value: String?): String {
    val option = GENRES.firstOrNull { it.value == value } ?: GENRES.first()
    return stringResource(option.label)
}

@Composable
private fun languageLabel(value: String?): String {
    val option = LANGUAGES.firstOrNull { it.value == value } ?: LANGUAGES.first()
    return stringResource(option.label)
}

@Composable
private fun countryLabel(code: String?): String {
    val country = Countries.all.firstOrNull { it.code == code }
    return country?.arabicName ?: stringResource(R.string.explore_all)
}

@Composable
private fun orderLabel(order: StationOrder): String = stringResource(
    when (order) {
        StationOrder.Popular -> R.string.explore_sort_popular
        StationOrder.Voted -> R.string.explore_sort_voted
        StationOrder.Name -> R.string.explore_sort_name
    },
)

/** The second line of a row: what the directory said, and nothing invented. */
private fun stationMetaLine(station: Station): String = buildList {
    station.codec?.let { add(it.uppercase()) }
    station.bitrateKbps?.let { add("$it kbps") }
    station.countryCode?.let { add(it) }
}.joinToString(" \u00B7 ")

@Composable
private fun PickerChip(dimension: String, value: String, active: Boolean, onClick: () -> Unit) {
    // The chip still draws at its own size; the touch target is the 48dp the platform asks for.
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .combinedClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$dimension: $value",
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            MawjaIcon(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_down,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * The offline banner sits above the list rather than replacing it: what was already found stays
 * readable, and the failure is stated as a failure with a way to try again.
 */
@Composable
private fun OfflineBanner(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.explore_offline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.explore_retry))
        }
    }
}

@Composable
private fun Message(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(
    title: String,
    options: List<Pair<String?, String>>,
    selected: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val shown = options.filter { query.isBlank() || it.second.contains(query.trim(), ignoreCase = true) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
            items(shown, key = { it.first ?: "all" }) { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = { onPick(value) })
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (value == selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** The sheet a long press opens: play, favourite and share, and nothing else. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationSheet(
    station: Station,
    saved: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                text = stationMetaLine(station),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            SheetAction(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_play,
                label = stringResource(R.string.station_play),
                onClick = onPlay,
            )
            SheetAction(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_favorite,
                label = stringResource(
                    if (saved) R.string.station_remove_favorite else R.string.station_add_favorite,
                ),
                onClick = onToggleFavorite,
            )
            val context = LocalContext.current
            SheetAction(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_share,
                label = stringResource(com.eyadmkv.mawja.core.ui.R.string.station_share),
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${station.name}\n${station.streamUrl}")
                    }
                    context.startActivity(Intent.createChooser(send, null))
                },
            )
        }
    }
}

@Composable
private fun SheetAction(icon: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick)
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
