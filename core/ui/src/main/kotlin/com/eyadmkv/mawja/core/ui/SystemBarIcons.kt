package com.eyadmkv.mawja.core.ui

import android.app.Activity
import android.view.WindowInsetsController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.eyadmkv.mawja.core.ui.palette.ArtworkPaletteRule

/**
 * Whether the system bar icons should be the dark ones on [surface].
 *
 * Whichever icon colour has the better contrast against the surface wins, which is the same rule
 * the rest of the app uses for text. A surface derived from artwork is dark by construction, but the
 * fallback is the theme's, and a pale cover that gave no usable palette at all lands on the light
 * one: assuming dark would leave the clock and the battery invisible on exactly the screens people
 * sit on.
 */
fun surfaceWantsDarkIcons(surface: Color): Boolean =
    ArtworkPaletteRule.contrast(surface, Color.Black) >= ArtworkPaletteRule.contrast(surface, Color.White)

/**
 * Keeps the status and navigation bar icons legible on the surface a screen is actually drawing.
 *
 * Call it with the colour the screen's background resolved to, not with the theme's: the player
 * surfaces change colour with the artwork, and the system bars sit on top of them. Leaving the
 * screen puts the app's own light-background appearance back, which is what every other screen
 * expects.
 */
@Composable
fun SystemBarIconsFollowSurface(surface: Color) {
    val view = LocalView.current
    val darkIcons = surfaceWantsDarkIcons(surface)
    DisposableEffect(darkIcons) {
        val controller = (view.context as? Activity)?.window?.insetsController
        if (controller == null) {
            onDispose { }
        } else {
            val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            if (darkIcons) controller.setSystemBarsAppearance(light, light)
            else controller.setSystemBarsAppearance(0, light)
            onDispose { controller.setSystemBarsAppearance(light, light) }
        }
    }
}
