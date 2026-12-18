package com.eyadmkv.mawja.core.ui.palette

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The palette is decoration. When reading artwork fails, for any reason, the screen keeps the
 * theme's own colours instead of crashing - the release crash on a HARDWARE bitmap is exactly
 * this path, where getPixel throws and nothing caught it.
 */
class ArtworkPaletteFallbackTest {

    private val fallback = ArtworkPalette.fallback(
        surface = androidx.compose.ui.graphics.Color(0xFF101010),
        accent = androidx.compose.ui.graphics.Color(0xFFF46E13),
        onSurface = androidx.compose.ui.graphics.Color(0xFFEEEEEE),
    )

    @Test
    fun `a failing lookup returns the fallback`() = runBlocking {
        val result = paletteOrFallback("https://example.test/art.png", fallback) {
            throw IllegalStateException("unable to getPixel(), pixel access is not supported on Config#HARDWARE bitmaps")
        }
        assertEquals(fallback, result)
    }

    @Test
    fun `a blank url never reaches the lookup`() = runBlocking {
        var called = false
        val result = paletteOrFallback("  ", fallback) {
            called = true
            fallback
        }
        assertEquals(fallback, result)
        assertEquals(false, called)
    }
}
