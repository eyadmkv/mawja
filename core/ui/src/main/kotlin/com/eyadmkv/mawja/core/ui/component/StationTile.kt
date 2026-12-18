package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Station

/**
 * One station as a tile: artwork, name under it, and the star within reach rather than behind a
 * menu. The playing tile is marked the same way the row is marked, by its surface, and carries the
 * wave so the app has one moving thing rather than two.
 */
@Composable
fun StationTile(
    station: Station,
    saved: Boolean,
    playing: Boolean,
    buffering: Boolean = false,
    levels: FloatArray,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(
                if (playing) MaterialTheme.colorScheme.surfaceContainerHighest
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        StationArtwork(
            logoUrl = station.logoUrl,
            size = ARTWORK,
            shape = MaterialTheme.shapes.medium,
            contentDescription = null,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = station.city ?: station.codec
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FavoriteButton(saved = saved, onToggle = onToggleFavorite)
        }
        Box(modifier = Modifier.height(14.dp)) {
            if (playing) {
                StationWave(
                    levels = levels,
                    playing = !buffering,
                    modifier = Modifier
                        .width(84.dp)
                        .height(14.dp),
                    barWidth = 2.dp,
                    gap = 2.dp,
                )
            }
        }
    }
}

private val ARTWORK = 132.dp
