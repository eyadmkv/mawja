package com.eyadmkv.mawja.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.data.CustomStationError
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/**
 * The stations typed in by hand: the list, and the form that adds one.
 *
 * The form validates with the same rule the store uses, and it says which field is wrong rather
 * than greying out its button, because a disabled button with no reason is the thing this screen
 * exists to avoid. The list is where a hand-typed station can be removed again, with one
 * confirmation, because removing it also removes it from the favourites that point at it.
 */
@Composable
fun CustomStationsScreen(
    state: CustomStationsUiState,
    onNameChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onAdd: () -> Unit,
    onAskDelete: (Station) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MawjaSpacing.xSmall, end = MawjaSpacing.large, top = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.settings_back),
                    modifier = Modifier.graphicsLayer { scaleX = -1f },
                )
            }
            Text(
                text = stringResource(R.string.custom_stations_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = MawjaSpacing.xSmall),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MawjaSpacing.screen)
                .padding(bottom = MawjaSpacing.xxLarge * 2),
            verticalArrangement = Arrangement.spacedBy(MawjaSpacing.medium),
        ) {
            Text(
                text = stringResource(R.string.custom_stations_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.custom_stations_name)) },
                singleLine = true,
                isError = state.error == CustomStationError.BLANK_NAME,
                supportingText = if (state.error == CustomStationError.BLANK_NAME) {
                    { Text(stringResource(R.string.custom_stations_error_name)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.url,
                onValueChange = onUrlChange,
                label = { Text(stringResource(R.string.custom_stations_url)) },
                singleLine = true,
                isError = state.error in URL_ERRORS,
                supportingText = when (state.error) {
                    CustomStationError.BLANK_URL -> {
                        { Text(stringResource(R.string.custom_stations_error_url)) }
                    }
                    CustomStationError.NOT_HTTP, CustomStationError.NO_HOST -> {
                        { Text(stringResource(R.string.custom_stations_error_address)) }
                    }
                    CustomStationError.DUPLICATE -> {
                        { Text(stringResource(R.string.custom_stations_error_duplicate)) }
                    }
                    else -> null
                },
                // The address is a left-to-right run inside an Arabic screen, so the field is told
                // what it holds rather than being left to the paragraph direction.
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = onAdd,
                enabled = !state.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.custom_stations_add))
            }

            if (state.added) {
                Text(
                    text = stringResource(R.string.custom_stations_added),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Text(
                text = stringResource(R.string.custom_stations_list_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = MawjaSpacing.small),
            )

            if (state.stations.isEmpty()) {
                Text(
                    text = stringResource(R.string.custom_stations_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.stations.forEach { station ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = station.streamUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Start,
                            )
                        }
                        IconButton(onClick = { onAskDelete(station) }) {
                            MawjaIcon(
                                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_delete,
                                contentDescription = stringResource(R.string.custom_stations_remove),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingDelete?.let { station ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.custom_stations_remove)) },
            text = { Text(stringResource(R.string.custom_stations_remove_body, station.name)) },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(stringResource(R.string.custom_stations_remove_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}

private val URL_ERRORS = setOf(
    CustomStationError.BLANK_URL,
    CustomStationError.NOT_HTTP,
    CustomStationError.NO_HOST,
    CustomStationError.DUPLICATE,
)
