package com.eyadmkv.mawja.core.ui.palette

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkPaletteRuleTest {

    private val fallback = ArtworkPalette.fallback(
        surface = Color(0xFF141218),
        accent = Color(0xFF5E5791),
        onSurface = Color(0xFFE6E0E9),
    )

    @Test
    fun `black on white is the maximum contrast`() {
        assertEquals(21f, ArtworkPaletteRule.contrast(Color.Black, Color.White), 0.2f)
    }

    private fun sampled(vararg colours: Pair<Long, Float>) = colours.map {
        ArtworkPaletteRule.SampledColour(Color(it.first), it.second)
    }

    @Test
    fun `a strong colour gives a readable player`() {
        val picked = ArtworkPaletteRule.pick(sampled(0xFF1E5AA8 to 0.7f), fallback)
        assertTrue(ArtworkPaletteRule.contrast(picked.surface, picked.onSurface) >= ArtworkPaletteRule.MIN_CONTRAST)
        assertTrue(ArtworkPaletteRule.contrast(picked.accent, picked.surface) >= ArtworkPaletteRule.MIN_CONTRAST)
    }

    @Test
    fun `a washed out colour falls back whole rather than being darkened into mud`() {
        val picked = ArtworkPaletteRule.pick(sampled(0xFFF2EFE6 to 0.9f), fallback)
        assertEquals(fallback, picked)
    }

    @Test
    fun `no candidates at all falls back`() {
        assertEquals(fallback, ArtworkPaletteRule.pick(emptyList(), fallback))
    }

    @Test
    fun `a small logo mark on a white cover does not colour the player`() {
        // The Radio Paradise case: two greys dominate, a small orange mark covers a tenth.
        val picked = ArtworkPaletteRule.pick(
            sampled(0xFFE0E0E0 to 0.55f, 0xFF808080 to 0.2f, 0xFFE0A020 to 0.1f),
            fallback,
        )
        assertEquals(fallback, picked)
    }

    @Test
    fun `a cover that lands on the signal gives way instead of crowding the play button`() {
        val picked = ArtworkPaletteRule.pick(sampled(0xFFE07000 to 0.8f), fallback)
        assertEquals(fallback, picked)
    }

    @Test
    fun `the accent comes from a different colour than the surface when one is available`() {
        val picked = ArtworkPaletteRule.pick(
            sampled(0xFF1E5AA8 to 0.6f, 0xFFE0C000 to 0.25f),
            fallback,
        )
        assertTrue(picked != fallback)
        // The surface is the blue, the accent the yellow: not the same hue lightened.
        assertTrue(ArtworkPaletteRule.hueDistance(picked.surface, picked.accent) > 20f)
    }

    @Test
    fun `the first colour that clears the floor wins, so order is the preference`() {
        val picked = ArtworkPaletteRule.pick(
            sampled(0xFFF2EFE6 to 0.5f, 0xFF1E5AA8 to 0.4f),
            fallback,
        )
        assertTrue(picked != fallback)
    }
}
