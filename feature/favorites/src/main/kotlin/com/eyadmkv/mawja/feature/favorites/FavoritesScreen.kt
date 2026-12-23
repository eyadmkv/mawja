package com.eyadmkv.mawja.feature.favorites

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.semantics.heading
import com.eyadmkv.mawja.core.ui.component.stationMeta
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.ui.component.FavoriteButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.mirroredInRtl
import com.eyadmkv.mawja.core.ui.theme.Containers
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/**
 * The saved stations, in the order the user put them there.
 *
 * Reordering has two paths on purpose: press and hold then drag, and TalkBack's "move up" /
 * "move down" actions, so nothing about the order needs a gesture.
 */
@Composable
fun FavoritesScreen(
    stations: List<Station>,
    playingId: String?,
    onPlay: (Station) -> Unit,
    onMove: (String, Int) -> Unit,
    onRemove: (Station) -> Unit,
    onBack: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
    /** False when this is a tab root: a tab does not have a way back, the system gesture leaves. */
    showBack: Boolean = true,
    /** Room for the bottom bar. */
    bottomBarHeight: Dp = 0.dp,
) {
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    // One step of the drag is a row and the gap under it, not the row alone: counting only the row
    // made a long drag land further up the list than the finger had gone.
    val pitchPx = with(LocalDensity.current) { (ROW_HEIGHT + MawjaSpacing.xSmall).toPx() }
    val haptics = LocalHapticFeedback.current
    val rowShape = MaterialTheme.shapes.large
    val dragElevationPx = with(LocalDensity.current) { 8.dp.toPx() }
    // Where the dragged row would land if it were let go now. It changes only as the finger crosses
    // a row, so the rows around it move aside once per crossing and not once per pixel.
    val dragIndex = draggingId?.let { id -> stations.indexOfFirst { it.id == id } } ?: -1
    val dropIndex by remember(stations, pitchPx) {
        derivedStateOf {
            if (dragIndex < 0) -1 else dragTarget(dragIndex, dragOffset / pitchPx, stations.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MawjaSpacing.xSmall, end = MawjaSpacing.large, top = MawjaSpacing.small, bottom = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBack) IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.favorites_back),
                    // the glyph points left, and is mirrored only when the layout reads right to left
                    modifier = mirroredInRtl(),
                )
            }
            Text(
                text = stringResource(R.string.favorites_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(start = MawjaSpacing.xSmall)
                    .weight(1f)
                    .semantics { heading() },
            )
            androidx.compose.material3.TextButton(onClick = onHistory) {
                Text(stringResource(R.string.history_title))
            }
        }

        if (stations.isEmpty()) {
            // An empty list says so in the middle of the screen, with the glyph that means "saved",
            // instead of one grey line tucked under the title.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = MawjaSpacing.screen)
                    .padding(bottom = bottomBarHeight),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = stringResource(R.string.favorites_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = MawjaSpacing.medium),
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = MawjaSpacing.screen,
                    end = MawjaSpacing.screen,
                    bottom = MawjaSpacing.xxLarge * 3 + bottomBarHeight,
                ),
                verticalArrangement = Arrangement.spacedBy(MawjaSpacing.xSmall),
            ) {
                itemsIndexed(stations, key = { _, station -> station.id }) { index, station ->
                    val dragging = station.id == draggingId
                    // The rows between the dragged one and its landing place step aside by one slot.
                    val aside = when {
                        dragIndex < 0 || dragging -> 0
                        dragIndex < dropIndex && index in (dragIndex + 1)..dropIndex -> -1
                        dragIndex > dropIndex && index in dropIndex until dragIndex -> 1
                        else -> 0
                    }
                    // On the drop the list reorders in the same frame, so the offset must not glide
                    // back from where it was; while dragging it moves with a spring.
                    val asidePx by animateFloatAsState(
                        targetValue = aside * pitchPx,
                        animationSpec = if (draggingId == null) snap() else spring(),
                        label = "favorite-aside",
                    )
                    FavoriteRow(
                        station = station,
                        playing = station.id == playingId,
                        onPlay = { onPlay(station) },
                        onRemove = { onRemove(station) },
                        moveUpLabel = stringResource(R.string.favorites_move_up),
                        moveDownLabel = stringResource(R.string.favorites_move_down),
                        onMoveUp = { if (index > 0) onMove(station.id, index - 1) },
                        onMoveDown = { if (index < stations.lastIndex) onMove(station.id, index + 1) },
                        canMoveUp = index > 0,
                        canMoveDown = index < stations.lastIndex,
                        modifier = Modifier
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (dragging) dragOffset else asidePx
                                val grow = if (dragging) 1.02f else 1f
                                scaleX = grow
                                scaleY = grow
                                // Lifted off the list while it is held.
                                shadowElevation = if (dragging) dragElevationPx else 0f
                                shape = rowShape
                                clip = false
                            }
                            .pointerInput(station.id, stations.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingId = station.id
                                        dragOffset = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                    },
                                    onDragEnd = {
                                        val target = dragTarget(index, dragOffset / pitchPx, stations.lastIndex)
                                        if (target != index) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMove(station.id, target)
                                        }
                                        draggingId = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = 0f
                                    },
                                )
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    station: Station,
    playing: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    moveUpLabel: String,
    moveDownLabel: String,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                if (playing) Containers.selectedFill() else Containers.listFill(),
            )
            .then(if (playing) Modifier.border(Containers.selectedBorder()) else Modifier)
            .clickable(onClick = onPlay)
            .semantics {
                customActions = listOfNotNull(
                    if (canMoveUp) CustomAccessibilityAction(moveUpLabel) { onMoveUp(); true } else null,
                    if (canMoveDown) CustomAccessibilityAction(moveDownLabel) { onMoveDown(); true } else null,
                )
            }
            .padding(start = MawjaSpacing.small, end = MawjaSpacing.xSmall)
            .height(ROW_HEIGHT),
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
                .padding(start = MawjaSpacing.medium),
        ) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // The same line every other station row writes, so a station reads the same here.
            val subtitle = stationMeta(station).ifEmpty { station.city.orEmpty() }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FavoriteButton(saved = true, onToggle = onRemove)
        DragHandle()
    }
}

/** Three lines of two dots: the grab area, drawn rather than a glyph the icon set does not have. */
@Composable
private fun DragHandle() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val step = size.height / 5f
            val radius = size.width / 12f
            for (row in 0..2) {
                for (column in 0..1) {
                    drawCircle(
                        color = color,
                        radius = radius,
                        center = Offset(
                            x = if (column == 0) size.width * 0.32f else size.width * 0.68f,
                            y = step + row * step * 2f,
                        ),
                    )
                }
            }
        }
    }
}

private val ROW_HEIGHT = 70.dp
