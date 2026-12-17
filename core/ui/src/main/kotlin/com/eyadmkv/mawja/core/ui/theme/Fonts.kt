package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily

/** The bundled Latin family, for the rare composable that needs it directly. */
val LocalRobotoFlex: ProvidableCompositionLocal<FontFamily> = staticCompositionLocalOf { RobotoFlex }

/** The bundled Arabic family. */
val LocalNotoSansArabic: ProvidableCompositionLocal<FontFamily> = staticCompositionLocalOf { NotoSansArabic }
