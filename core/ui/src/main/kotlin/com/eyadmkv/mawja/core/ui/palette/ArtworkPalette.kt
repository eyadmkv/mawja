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
     * How much of the artwork a colour has to cover before it can drive the palette. Without this a
     * small logo mark on a white cover colours the whole player, which is what happened on the
     * first render: a white cover came out olive-brown.
     */
    const val MIN_SHARE = 0.10f

    /** The signal accent, which the derived surface must not crowd. */
    val SIGNAL = Color(0xFFF46E13)

    /** Closer than this to the signal, in degrees, and the derived palette gives way. */
    const val MIN_HUE_DISTANCE = 20f

    /**
     * Picks a palette from [candidates], or returns [fallback] whole when nothing qualifies.
     *
     * A candidate has to earn its place three times over: it must cover a real share of the artwork,
     * it must have enough colour to survive being darkened, and its accent must clear the contrast
     * floor against its own surface. The accent comes from a *different* colour than the surface
     * where one is available, so the wave and the controls separate from the background instead of
     * being a lighter version of it.
     *
     * @param candidates colours sampled from the artwork with their share of the sampled pixels,
     * biggest first.
     */
    fun pick(candidates: List<SampledColour>, fallback: ArtworkPalette): ArtworkPalette {
        val dominant = candidates.firstOrNull { it.share >= MIN_SHARE && saturation(it.colour) >= MIN_SATURATION }
            ?: return fallback
        val surface = darken(dominant.colour, 0.62f)
        if (contrast(surface, Color.White) < MIN_CONTRAST) return fallback
        // The signal is the one colour in the app that has to stay itself, so a cover that lands on
        // it gives way rather than washing the play button out.
        if (hueDistance(surface, SIGNAL) < MIN_HUE_DISTANCE) return fallback

        // A second colour carries the accent, but only if it is a colour: a white logo on a red
        // cover must not turn the wave white.
        val accent = candidates
            .asSequence()
            .filter { it !== dominant && saturation(it.colour) >= MIN_SATURATION }
            .map { lighten(it.colour, 0.35f) }
            .firstOrNull { contrast(it, surface) >= MIN_CONTRAST }
            ?: lighten(dominant.colour, 0.35f)
        if (contrast(accent, surface) < MIN_CONTRAST) return fallback
        return ArtworkPalette(surface = surface, accent = accent, onSurface = Color.White)
    }

    /** A colour as the loader found it, with the share of sampled pixels it covered. */
    data class SampledColour(val colour: Color, val share: Float)

    /** How far apart two colours sit on the colour wheel, in degrees, 0 to 180. */
    fun hueDistance(a: Color, b: Color): Float {
        val ha = hue(a)
        val hb = hue(b)
        val raw = kotlin.math.abs(ha - hb)
        return if (raw > 180f) 360f - raw else raw
    }

    private fun hue(color: Color): Float {
        val max = maxOf(color.red, color.green, color.blue)
        val min = minOf(color.red, color.green, color.blue)
        val delta = max - min
        if (delta == 0f) return 0f
        val hue = when (max) {
            color.red -> 60f * (((color.green - color.blue) / delta) % 6f)
            color.green -> 60f * (((color.blue - color.red) / delta) + 2f)
            else -> 60f * (((color.red - color.green) / delta) + 4f)
        }
        return (hue + 360f) % 360f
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
