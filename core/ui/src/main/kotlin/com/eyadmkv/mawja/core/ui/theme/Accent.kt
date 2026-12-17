package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The signal orange used by the icon set's accent strokes and by the launcher mark.
 *
 * It is deliberately not a Material colour role: the brand accent stays orange under dynamic
 * colour, while every ivory part of a glyph is tinted from colorScheme (so it follows light,
 * dark and AMOLED). MawjaTheme provides it; nothing hardcodes the hex at a call site.
 */
val MawjaSignalOrange = Color(0xFFF46E13)

/** Ink that sits on the signal accent. Measured 5.78:1 on the light signal (docs/DESIGN_SYSTEM.md). */
val MawjaSignalInk = Color(0xFF1C1B20)

val LocalMawjaAccent: ProvidableCompositionLocal<Color> = staticCompositionLocalOf { MawjaSignalOrange }
