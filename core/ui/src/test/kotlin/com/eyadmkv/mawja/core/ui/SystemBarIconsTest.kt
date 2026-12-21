package com.eyadmkv.mawja.core.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The system bar icons have to be legible on whatever surface the screen actually drew.
 *
 * The player's surface comes from the artwork, so it is not always dark: a white cover gives no
 * usable palette and the light theme surface stays, which is how white icons ended up on a
 * near-white background with the clock invisible.
 */
class SystemBarIconsTest {

    @Test
    fun `a light surface gets the dark icons`() {
        assertTrue(surfaceWantsDarkIcons(Color(0xFFFCF8FF)))
        assertTrue(surfaceWantsDarkIcons(Color.White))
    }

    @Test
    fun `a dark surface gets the light icons`() {
        assertFalse(surfaceWantsDarkIcons(Color(0xFF1B1420)))
        assertFalse(surfaceWantsDarkIcons(Color.Black))
    }

    @Test
    fun `a mid surface gets whichever is more legible, and it is not the assumption`() {
        // Mid grey: black icons are the better contrast, so this must not fall into the dark case
        // just because it is not white.
        assertTrue(surfaceWantsDarkIcons(Color(0xFF808080)))
        // A surface derived from artwork sits well below this and still takes white icons.
        assertFalse(surfaceWantsDarkIcons(Color(0xFF4A3B52)))
    }
}
