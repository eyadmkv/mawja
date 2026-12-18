package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.ui.res.stringResource
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.theme.rememberLargeText

/**
 * The shape of a row in a station list: square where rows meet, 16dp at the two ends, so the list
 * reads as one container rather than as a stack of cards. Home, Search and Explore all use it,
 * because the same row must not be drawn two ways in one app.
 */
fun stationRowShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 16.dp else 0.dp
    val bottom = if (index == count - 1) 16.dp else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * One station in the stream: 56dp artwork, name, what the directory knows, and the star.
 *
 * The playing station is not marked here. It is the card at the top of the same surface, so a
 * second highlight in the list would be a second answer to the same question.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StationListItem(
    station: Station,
    saved: Boolean,
    shape: Shape,
    subtitle: String? = null,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    /** A long press opens the station sheet where a screen has one; Home and Search pass nothing. */
    onLongClick: (() -> Unit)? = null,
) {
    // A minimum rather than a fixed height: at normal scale the content is 56dp and the row is the
    // 70dp it was approved at, and at large text the row grows instead of cutting the name.
    val largeText = rememberLargeText()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 8.dp, end = 4.dp)
            .heightIn(min = 70.dp)
            .padding(vertical = if (largeText) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationArtwork(
            logoUrl = station.logoUrl,
            size = 56.dp,
            shape = MaterialTheme.shapes.medium,
            contentDescription = null,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                // One line at the scale he approved; two once the text is large, because a name cut
                // to "…goum FM" is not a name.
                maxLines = if (largeText) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FavoriteButton(saved = saved, onToggle = onToggleFavorite)
        MoreButton(station = station)
    }
}

/**
 * The row's overflow. It holds what does not deserve its own control: sharing the station.
 * The star stays the only favourite control, so the menu is not a second path to the same thing.
 */
@Composable
private fun MoreButton(station: Station) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val shareLabel = stringResource(com.eyadmkv.mawja.core.ui.R.string.station_share)

    Box {
        IconButton(onClick = { open = true }) {
            MawjaIcon(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_more_vert,
                contentDescription = stringResource(com.eyadmkv.mawja.core.ui.R.string.station_more),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(shareLabel) },
                onClick = {
                    open = false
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
