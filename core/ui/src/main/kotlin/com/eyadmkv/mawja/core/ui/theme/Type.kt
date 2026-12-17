package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.eyadmkv.mawja.core.ui.R

/*
 * Two variable fonts, bundled so type looks the same on every device (docs/DESIGN_SYSTEM.md).
 * OFL licences: licenses/OFL-RobotoFlex.txt and licenses/OFL-NotoSansArabic.txt.
 */
val RobotoFlex = FontFamily(
    Font(R.font.roboto_flex, FontWeight.Normal),
    Font(R.font.roboto_flex, FontWeight.Medium),
    Font(R.font.roboto_flex, FontWeight.SemiBold),
    Font(R.font.roboto_flex, FontWeight.Bold),
)

val NotoSansArabic = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic, FontWeight.Medium),
    Font(R.font.noto_sans_arabic, FontWeight.SemiBold),
    Font(R.font.noto_sans_arabic, FontWeight.Bold),
)

/** Arabic needs 2sp more line height (docs/DESIGN_SYSTEM.md). TextUnit has no plus operator. */
private fun TextUnit.plusArabicLineHeight(): TextUnit =
    if (isSpecified) TextUnit(value + 2f, type) else this

private fun TextStyle.tuned(arabic: Boolean): TextStyle = copy(
    fontFamily = if (arabic) NotoSansArabic else RobotoFlex,
    // Arabic needs 2sp more line height and no tracking (docs/DESIGN_SYSTEM.md).
    lineHeight = if (arabic) lineHeight.plusArabicLineHeight() else lineHeight,
    letterSpacing = if (arabic) 0.sp else letterSpacing,
)

/** The M3 type scale with the bundled family on every style, emphasized variants included. */
internal fun mawjaTypography(arabic: Boolean): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.tuned(arabic),
        displayMedium = base.displayMedium.tuned(arabic),
        displaySmall = base.displaySmall.tuned(arabic),
        headlineLarge = base.headlineLarge.tuned(arabic),
        headlineMedium = base.headlineMedium.tuned(arabic),
        headlineSmall = base.headlineSmall.tuned(arabic),
        titleLarge = base.titleLarge.tuned(arabic),
        titleMedium = base.titleMedium.tuned(arabic),
        titleSmall = base.titleSmall.tuned(arabic),
        bodyLarge = base.bodyLarge.tuned(arabic),
        bodyMedium = base.bodyMedium.tuned(arabic),
        bodySmall = base.bodySmall.tuned(arabic),
        labelLarge = base.labelLarge.tuned(arabic),
        labelMedium = base.labelMedium.tuned(arabic),
        labelSmall = base.labelSmall.tuned(arabic),
        displayLargeEmphasized = base.displayLargeEmphasized.tuned(arabic),
        displayMediumEmphasized = base.displayMediumEmphasized.tuned(arabic),
        displaySmallEmphasized = base.displaySmallEmphasized.tuned(arabic),
        headlineLargeEmphasized = base.headlineLargeEmphasized.tuned(arabic),
        headlineMediumEmphasized = base.headlineMediumEmphasized.tuned(arabic),
        headlineSmallEmphasized = base.headlineSmallEmphasized.tuned(arabic),
        titleLargeEmphasized = base.titleLargeEmphasized.tuned(arabic),
        titleMediumEmphasized = base.titleMediumEmphasized.tuned(arabic),
        titleSmallEmphasized = base.titleSmallEmphasized.tuned(arabic),
        bodyLargeEmphasized = base.bodyLargeEmphasized.tuned(arabic),
        bodyMediumEmphasized = base.bodyMediumEmphasized.tuned(arabic),
        bodySmallEmphasized = base.bodySmallEmphasized.tuned(arabic),
        labelLargeEmphasized = base.labelLargeEmphasized.tuned(arabic),
        labelMediumEmphasized = base.labelMediumEmphasized.tuned(arabic),
        labelSmallEmphasized = base.labelSmallEmphasized.tuned(arabic),
    )
}
