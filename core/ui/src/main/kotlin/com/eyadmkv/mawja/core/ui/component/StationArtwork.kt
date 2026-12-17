package com.eyadmkv.mawja.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.eyadmkv.mawja.core.ui.R
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon

/**
 * Station artwork in three tiers (docs/DESIGN_SYSTEM.md): whatever the directory published, the
 * curated mark for the stations that matter, and this designed fallback when there is nothing.
 *
 * The fallback is the Mawja wave mark on a tonal tile, never a letter. A letter tile is what a
 * placeholder looks like, and it is what made the first mockup read as a prototype.
 *
 * Wide logos (wordmarks) are letterboxed on the lowest surface so their own whitespace does not
 * become the tile's background; square artwork fills the tile.
 */
@Composable
fun StationArtwork(
    logoUrl: String?,
    size: Dp,
    shape: Shape = MaterialTheme.shapes.large,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    if (logoUrl.isNullOrBlank()) {
        FallbackMark(size = size, shape = shape, modifier = modifier)
        return
    }

    val painter = rememberAsyncImagePainter(model = logoUrl)
    val state by painter.state.collectAsState()
    when (state) {
        is AsyncImagePainter.State.Success -> {
            val width = painter.intrinsicSize.width
            val height = painter.intrinsicSize.height
            val wordmark = width > 0f && height > 0f && (width / height) >= WORDMARK_RATIO
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        if (wordmark) {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ),
            ) {
                Image(
                    painter = painter,
                    contentDescription = contentDescription,
                    contentScale = if (wordmark) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (wordmark) size * WORDMARK_INSET else 0.dp),
                )
            }
        }

        else -> FallbackMark(size = size, shape = shape, modifier = modifier)
    }
}

/** The third tier: no usable artwork in the directory, so the wave mark stands in. */
@Composable
fun FallbackMark(
    size: Dp,
    shape: Shape = MaterialTheme.shapes.large,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        MawjaIcon(
            icon = R.drawable.ic_wave,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(size * FALLBACK_MARK),
        )
    }
}

/** Anything at least this wide is treated as a wordmark rather than a picture. */
private const val WORDMARK_RATIO = 1.25f

/** Breathing room for a wordmark inside its tile. */
private const val WORDMARK_INSET = 0.08f

private const val FALLBACK_MARK = 0.66f
