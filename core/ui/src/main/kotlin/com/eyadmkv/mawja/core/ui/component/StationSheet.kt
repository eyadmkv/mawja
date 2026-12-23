package com.eyadmkv.mawja.core.ui.component

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.R
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.Containers

/**
 * The sheet a long press opens on any station: play, favourite and share, and nothing else.
 *
 * It lives here rather than inside the screen that first needed it, so a station can be long
 * pressed anywhere without a second copy of the sheet drifting from this one. The screen owns what
 * the three actions do; the sheet only draws them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationSheet(
    station: Station,
    saved: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    /** What share does. Left out, the sheet shares the stream address, as it always has. */
    onShare: (() -> Unit)? = null,
    /**
     * Reports the station as dead. Left out where reporting makes no sense, such as a station the
     * user typed in themselves, and the row is then simply not drawn.
     */
    onReportBroken: (() -> Unit)? = null,
) {
    // Three rows fit without a half-open state, which only left the sheet at an awkward height.
    MawjaSheet(onDismissRequest = onDismiss, skipPartiallyExpanded = true) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            // Which station this is, with its picture, so the actions below have a subject.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StationArtwork(
                    logoUrl = station.logoUrl,
                    size = 56.dp,
                    shape = MaterialTheme.shapes.large,
                    contentDescription = null,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                ) {
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.titleLarge,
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
                    // The station's own tags, in its own words. Absent when the directory has none,
                    // rather than a sentence the app made up.
                    station.description?.takeIf { it.isNotBlank() }?.let { description ->
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
            StationSheetAction(
                icon = R.drawable.ic_play,
                label = stringResource(R.string.action_play),
                onClick = onPlay,
            )
            StationSheetAction(
                icon = R.drawable.ic_favorite,
                label = stringResource(
                    if (saved) R.string.action_remove_favorite else R.string.action_add_favorite,
                ),
                // Saved reads as saved: the glyph takes the accent while the station is a favourite.
                tint = if (saved) MaterialTheme.colorScheme.primary else null,
                onClick = onToggleFavorite,
            )
            val context = LocalContext.current
            StationSheetAction(
                icon = R.drawable.ic_share,
                label = stringResource(R.string.station_share),
                onClick = onShare ?: {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${station.name}\n${station.streamUrl}")
                    }
                    context.startActivity(Intent.createChooser(send, null))
                },
            )
            onReportBroken?.let { report ->
                StationSheetAction(
                    icon = R.drawable.ic_volume_off,
                    label = stringResource(R.string.station_report_broken),
                    onClick = report,
                )
            }
        }
    }
}

/** One row of the sheet. 56dp tall, which is over the 48dp floor and reads as a row, not a link. */
@Composable
private fun StationSheetAction(icon: Int, label: String, onClick: () -> Unit, tint: Color? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .height(56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MawjaIcon(
            icon = icon,
            contentDescription = null,
            tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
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
