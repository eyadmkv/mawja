package com.eyadmkv.mawja.core.ui.palette

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * Colours taken from a station's artwork, for the player surface only.
 *
 * The rule this file enforces: a colour that cannot carry its own contrast is not used at all, and
 * when that happens the whole palette falls back rather than one role going its own way, because a
 * half-derived player is the muddy one.
 */
data class ArtworkPalette(
    /** The player's background. */
    val surface: Color,
    /** Controls and the playing state on that surface. */
    val accent: Color,
    /** Text and icons on [surface]. */
    val onSurface: Color,
) {
    companion object {
        /** Used when there is no artwork, or when the artwork gives nothing readable. */
        fun fallback(surface: Color, accent: Color, onSurface: Color) =
            ArtworkPalette(surface = surface, accent = accent, onSurface = onSurface)
    }
}

object ArtworkPaletteRule {

    /** WCAG AA for body text, and the floor this app holds itself to for icons and controls. */
    const val MIN_CONTRAST = 4.5

    /** Below this, an artwork colour is a grey with a hint of tint and cannot carry a palette. */
    const val MIN_SATURATION = 0.25f

    /**
     * Picks a palette from [candidates], or returns [fallback] whole when no candidate clears the
     * contrast floor against its own text colour.
     *
     * @param candidates colours sampled from the artwork, in no particular order.
     * @param textOn coloured surface text will be drawn in, in the app's theme.
     */
    fun pick(candidates: List<Color>, fallback: ArtworkPalette): ArtworkPalette {
        for (candidate in candidates) {
            if (saturation(candidate) < MIN_SATURATION) continue
            val surface = darken(candidate, 0.62f)
            if (contrast(surface, Color.White) < MIN_CONTRAST) continue
            val accent = lighten(candidate, 0.35f)
            if (contrast(accent, surface) < MIN_CONTRAST) continue
            return ArtworkPalette(surface = surface, accent = accent, onSurface = Color.White)
        }
        return fallback
    }

    /** WCAG relative luminance. */
    fun luminance(color: Color): Float {
        fun channel(value: Float): Float =
            if (value <= 0.03928f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * channel(color.red) + 0.7152f * channel(color.green) + 0.0722f * channel(color.blue)
    }

    /**
     * How much colour a colour has, 0 to 1. A cover that is nearly grey, beige or white gives a
     * surface that reads as mud once it is darkened, so it is rejected before it gets that far.
     */
    fun saturation(color: Color): Float {
        val max = maxOf(color.red, color.green, color.blue)
        val min = minOf(color.red, color.green, color.blue)
        return if (max <= 0f) 0f else (max - min) / max
    }

    /** WCAG contrast ratio, 1 to 21. */
    fun contrast(a: Color, b: Color): Float {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun darken(color: Color, amount: Float): Color = Color(
        red = color.red * (1f - amount),
        green = color.green * (1f - amount),
        blue = color.blue * (1f - amount),
        alpha = 1f,
    )

    fun lighten(color: Color, amount: Float): Color = Color(
        red = color.red + (1f - color.red) * amount,
        green = color.green + (1f - color.green) * amount,
        blue = color.blue + (1f - color.blue) * amount,
        alpha = 1f,
    )
}
