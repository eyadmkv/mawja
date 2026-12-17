package com.eyadmkv.mawja.core.ui.palette

import android.content.Context
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult

/**
 * Reads a station's artwork once and keeps the result, so scrolling through stations does not
 * re-read the same picture. Extraction runs off the main thread; the cache is keyed by the URL.
 */
class ArtworkPaletteLoader(private val context: Context) {

    private val cache = LruCache<String, ArtworkPalette>(CACHE_ENTRIES)

    suspend fun paletteFor(logoUrl: String?, fallback: ArtworkPalette): ArtworkPalette {
        if (logoUrl.isNullOrBlank()) return fallback
        cache.get(logoUrl)?.let { return it }
        val colours = sample(logoUrl)
        val palette = ArtworkPaletteRule.pick(colours, fallback)
        cache.put(logoUrl, palette)
        return palette
    }

    /** The most common colours in the picture, biggest first, at thumbnail size. */
    private suspend fun sample(logoUrl: String): List<ArtworkPaletteRule.SampledColour> {
        val request = ImageRequest.Builder(context)
            .data(logoUrl)
            .size(SAMPLE_SIZE)
            .build()
        val result = context.imageLoader.execute(request)
        if (result !is SuccessResult) return emptyList()
        val bitmap = (result.image as? coil3.BitmapImage)?.bitmap ?: return emptyList()
        val counts = HashMap<Int, Int>()
        for (y in 0 until bitmap.height step STEP) {
            for (x in 0 until bitmap.width step STEP) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) < 200) continue
                // Quantised so near-identical shades count together instead of splitting the vote.
                val red = (android.graphics.Color.red(pixel) / QUANT) * QUANT
                val green = (android.graphics.Color.green(pixel) / QUANT) * QUANT
                val blue = (android.graphics.Color.blue(pixel) / QUANT) * QUANT
                val key = (red shl 16) or (green shl 8) or blue
                counts[key] = (counts[key] ?: 0) + 1
            }
        }
        val total = counts.values.sum().coerceAtLeast(1)
        return counts.entries
            .sortedByDescending { it.value }
            .take(TOP_COLOURS)
            .map {
                ArtworkPaletteRule.SampledColour(
                    colour = Color(it.key or (0xFF shl 24)),
                    share = it.value.toFloat() / total,
                )
            }
    }

    private companion object {
        const val CACHE_ENTRIES = 32
        const val SAMPLE_SIZE = 48
        const val STEP = 3
        const val QUANT = 32
        const val TOP_COLOURS = 5
    }
}

/** The palette for one artwork, remembered per URL, and the theme's own colours until it arrives. */
@Composable
fun rememberArtworkPalette(logoUrl: String?, fallback: ArtworkPalette): ArtworkPalette {
    val context = LocalContext.current
    val loader = remember(context) { ArtworkPaletteLoader(context.applicationContext) }
    var palette by remember(logoUrl) { mutableStateOf(fallback) }
    // Keyed by the URL only: the fallback is a fresh object on every recomposition, and keying on it
    // would re-run the extraction on each one.
    LaunchedEffect(logoUrl) {
        palette = loader.paletteFor(logoUrl, fallback)
    }
    return palette
}
