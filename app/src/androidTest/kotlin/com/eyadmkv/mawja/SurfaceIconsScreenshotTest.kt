package com.eyadmkv.mawja

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eyadmkv.mawja.core.ui.SystemBarIconsFollowSurface
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * The system bar icons on three surfaces, photographed.
 *
 * The player's background comes from the artwork, so it is not always dark. This draws the three
 * cases that matter, light, mid and dark, through the same helper the player screens use, and
 * captures the screen: the clock in the status bar is the evidence, because it is drawn by the
 * system over the app's surface.
 */
@RunWith(AndroidJUnit4::class)
class SurfaceIconsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val shots = File(
        requireNotNull(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)),
        "shots",
    ).apply { mkdirs() }

    private val surfaces = listOf(
        "light" to Color(0xFFFCF8FF),
        "mid" to Color(0xFF808080),
        "dark" to Color(0xFF1B1420),
    )

    @Test
    fun captureSystemBarIcons() {
        var surface by mutableStateOf(surfaces.first().second)
        var name by mutableStateOf(surfaces.first().first)
        compose.setContent {
            Box(modifier = Modifier.fillMaxSize().background(surface)) {
                SystemBarIconsFollowSurface(surface)
                Text(
                    text = "surface $name",
                    color = if (surface.red + surface.green + surface.blue > 1.5f) Color.Black else Color.White,
                )
            }
        }
        surfaces.forEach { (label, colour) ->
            compose.runOnUiThread {
                name = label
                surface = colour
            }
            compose.waitForIdle()
            Thread.sleep(1_500)
            shot("surface-$label")
        }
    }

    private fun shot(name: String) {
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        FileOutputStream(File(shots, "$name.png")).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        println("SurfaceIconsScreenshotTest: wrote $name.png")
    }
}
