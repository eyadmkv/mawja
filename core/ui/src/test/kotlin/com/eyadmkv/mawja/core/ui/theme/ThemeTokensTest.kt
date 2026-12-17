package com.eyadmkv.mawja.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guards the theme against drift from docs/DESIGN_SYSTEM.md: a hand-edited token, or a Material 3
 * upgrade that quietly changes a default, fails here.
 */
class ThemeTokensTest {

    @Test
    fun lightSchemeMatchesDesignTokens() {
        assertEquals(Color(0xFF5E5791), MawjaLightScheme.primary)
        assertEquals(Color(0xFFFFFFFF), MawjaLightScheme.onPrimary)
        assertEquals(Color(0xFFE4DFFF), MawjaLightScheme.primaryContainer)
        assertEquals(Color(0xFFFCF8FF), MawjaLightScheme.background)
        assertEquals(Color(0xFF1C1B20), MawjaLightScheme.onSurface)
        assertEquals(Color(0xFF78767F), MawjaLightScheme.outline)
    }

    @Test
    fun darkSchemeMatchesDesignTokens() {
        assertEquals(Color(0xFFC7BFFF), MawjaDarkScheme.primary)
        assertEquals(Color(0xFF2F295F), MawjaDarkScheme.onPrimary)
        assertEquals(Color(0xFF141318), MawjaDarkScheme.background)
        assertEquals(Color(0xFFE5E1E9), MawjaDarkScheme.onSurface)
        assertEquals(Color(0xFF928F99), MawjaDarkScheme.outline)
    }

    @Test
    fun amoledSchemeTurnsBackgroundAndSurfaceBlack() {
        assertEquals(Color(0xFF000000), MawjaAmoledScheme.background)
        assertEquals(Color(0xFF000000), MawjaAmoledScheme.surface)
        assertEquals(MawjaDarkScheme.primary, MawjaAmoledScheme.primary)
    }

    @Test
    fun shapesMatchDesignTokens() {
        assertEquals(RoundedCornerShape(4.dp), MawjaShapes.extraSmall)
        assertEquals(RoundedCornerShape(8.dp), MawjaShapes.small)
        assertEquals(RoundedCornerShape(12.dp), MawjaShapes.medium)
        assertEquals(RoundedCornerShape(16.dp), MawjaShapes.large)
        assertEquals(RoundedCornerShape(28.dp), MawjaShapes.extraLarge)
    }

    @Test
    fun typographyCarriesTheBundledFamily() {
        val latin = mawjaTypography(arabic = false)
        val arabic = mawjaTypography(arabic = true)

        assertEquals(RobotoFlex, latin.headlineMedium.fontFamily)
        assertEquals(RobotoFlex, latin.headlineMediumEmphasized.fontFamily)
        assertEquals(NotoSansArabic, arabic.headlineMedium.fontFamily)
        assertEquals(NotoSansArabic, arabic.headlineMediumEmphasized.fontFamily)
    }

    @Test
    fun arabicTypographyHasNoLetterSpacing() {
        val arabic = mawjaTypography(arabic = true)
        assertEquals(0f, arabic.bodyMedium.letterSpacing.value)
        assertEquals(0f, arabic.labelLarge.letterSpacing.value)
    }
}
