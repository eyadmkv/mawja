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

val LocalMawjaAccent: ProvidableCompositionLocal<Color> = staticCompositionLocalOf { MawjaSignalOrange }
