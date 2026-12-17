package com.eyadmkv.mawja.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * The app theme.
 *
 * - Dynamic colour on Android 12+ unless [dynamicColor] is off (the user's switch lands in M4).
 * - Android 11 falls back to the brand scheme.
 * - [amoled] turns the dark scheme's background and surface true black.
 * - Typography follows the device language: Roboto Flex for Latin, Noto Sans Arabic for Arabic.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MawjaTheme(
    // The design system defines one surface: the light brand scheme. A system dark theme used to
    // produce an undesigned variant (teal accents, near-black planes), so the app is locked to the
    // scheme the mockup was approved in until a dark scheme is designed on purpose (M4).
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val arabic = LocalConfiguration.current.locales[0].language == "ar"

    val baseScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> MawjaDarkScheme
        else -> MawjaLightScheme
    }
    val colorScheme = if (darkTheme && amoled) {
        baseScheme.copy(background = Color.Black, surface = Color.Black)
    } else {
        baseScheme
    }

    CompositionLocalProvider(
        LocalRobotoFlex provides RobotoFlex,
        LocalNotoSansArabic provides NotoSansArabic,
        LocalMawjaAccent provides MawjaSignalOrange,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = mawjaTypography(arabic = arabic),
            shapes = MawjaShapes,
            content = content,
        )
    }
}
