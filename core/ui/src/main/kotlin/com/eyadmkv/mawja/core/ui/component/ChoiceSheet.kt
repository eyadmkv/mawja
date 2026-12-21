package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.ui.R
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.Containers
import kotlinx.coroutines.launch

/**
 * A bottom sheet that asks the user to pick one of a few things, shared so the pickers in Home and
 * Settings are one component instead of copies that drift apart.
 *
 * What it gets right that the copies did not: the list scrolls, so a long one is never cut off at
 * the sheet's edge; the sheet slides away after a choice instead of vanishing; and each row is a
 * radio button to TalkBack, with the chosen one announced as selected.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceSheet(
    options: List<T>,
    optionKey: (T) -> Any,
    isSelected: (T) -> Boolean,
    onChoose: (T) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    /** The row's own content. Give the text `Modifier.weight(1f)` so the check mark lands at the end. */
    optionContent: @Composable RowScope.(T) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    MawjaSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        skipPartiallyExpanded = true,
        // The sheet slides away after a choice rather than vanishing with the composable.
        sheetState = sheetState,
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
                    .semantics { heading() },
            )
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().selectableGroup()) {
            items(options, key = optionKey) { option ->
                val selected = isSelected(option)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                onChoose(option)
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    if (!sheetState.isVisible) onDismiss()
                                }
                            },
                        )
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    optionContent(option)
                    if (selected) {
                        MawjaIcon(
                            icon = R.drawable.ic_check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

/** The market picker: every country the app knows, the current one marked. */
@Composable
fun CountrySheet(
    title: String,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(
        options = Countries.all,
        optionKey = { it.code },
        isSelected = { it.code == selected },
        onChoose = { onSelect(it.code) },
        onDismiss = onDismiss,
        title = title,
    ) { country ->
        // The flag leads on the right in RTL; the name runs away from it.
        CountryFlag(
            countryCode = country.code,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = country.name(LocalConfiguration.current.locales[0].language),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
