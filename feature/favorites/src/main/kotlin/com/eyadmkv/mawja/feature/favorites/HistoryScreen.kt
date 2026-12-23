package com.eyadmkv.mawja.feature.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.mirroredInRtl
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

data class HistoryRow(val id: String, val title: String, val subtitle: String?)

@Composable
fun HistoryScreen(
    rows: List<HistoryRow>,
    onPlay: (String) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    bottomBarHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(MawjaSpacing.xSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.favorites_back),
                    modifier = mirroredInRtl(),
                )
            }
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (rows.isNotEmpty()) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.history_clear)) }
            }
        }
        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.history_empty),
                modifier = Modifier.padding(MawjaSpacing.screen),
            )
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomBarHeight)) {
            items(rows, key = { it.id }) { row ->
                ListItem(
                    headlineContent = { Text(row.title) },
                    supportingContent = row.subtitle?.let { { Text(it) } },
                    modifier = Modifier.clickable { onPlay(row.id) },
                )
            }
        }
    }
}
