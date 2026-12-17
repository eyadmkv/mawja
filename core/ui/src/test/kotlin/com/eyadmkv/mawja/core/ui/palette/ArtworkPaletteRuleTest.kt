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

    @Test
    fun `a strong colour gives a readable player`() {
        val picked = ArtworkPaletteRule.pick(listOf(Color(0xFF1E5AA8)), fallback)
        assertTrue(ArtworkPaletteRule.contrast(picked.surface, picked.onSurface) >= ArtworkPaletteRule.MIN_CONTRAST)
        assertTrue(ArtworkPaletteRule.contrast(picked.accent, picked.surface) >= ArtworkPaletteRule.MIN_CONTRAST)
    }

    @Test
    fun `a washed out colour falls back whole rather than being darkened into mud`() {
        val picked = ArtworkPaletteRule.pick(listOf(Color(0xFFF2EFE6)), fallback)
        assertEquals(fallback, picked)
    }

    @Test
    fun `no candidates at all falls back`() {
        assertEquals(fallback, ArtworkPaletteRule.pick(emptyList(), fallback))
    }

    @Test
    fun `the first colour that clears the floor wins, so order is the preference`() {
        val picked = ArtworkPaletteRule.pick(
            listOf(Color(0xFFF2EFE6), Color(0xFF1E5AA8)),
            fallback,
        )
        assertTrue(picked != fallback)
    }
}
