package com.eyadmkv.mawja

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * Walks the app on a device and writes the screenshots the README shows.
 *
 * Not part of CI: it needs an emulator, so it runs from the Screenshots workflow, or by hand:
 *
 *   adb shell am instrument -w -e class com.eyadmkv.mawja.ScreenshotTest \
 *     com.eyadmkv.mawja.test/androidx.test.runner.AndroidJUnitRunner
 *
 * The PNGs land in the app's external files directory under shots/.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val shots = File(
        requireNotNull(instrumentation.targetContext.getExternalFilesDir(null)),
        "shots",
    ).apply { mkdirs() }

    @Test
    fun captureScreens() {
        launch()
        pause(15_000)
        shot("01-home")

        tap("استكشف")
        pause(8_000)
        shot("02-explore")

        tap("بودكاست")
        pause(10_000)
        shot("03-podcasts")

        tap("الرئيسية")
        pause(4_000)

        playFirstStation()
        pause(10_000)
        declineIfShown("ليس الآن")

        openNowPlaying()
        pause(6_000)
        declineIfShown("ليس الآن")
        shot("04-now-playing")

        tap("مؤقت النوم")
        pause(4_000)
        shot("05-sleep-timer")
    }

    private fun launch() {
        device.pressHome()
        pause(1_000)
        instrumentation.uiAutomation
            .executeShellCommand("am start -W -n com.eyadmkv.mawja/.MainActivity")
            .close()
        device.wait(Until.hasObject(By.pkg("com.eyadmkv.mawja")), 30_000)
        declineIfShown("ليس الآن")
    }

    /** The notification rationale is the app's own sheet, and it is not part of a screen. */
    private fun declineIfShown(label: String) {
        val node = device.findObject(By.textContains(label)) ?: return
        node.click()
        pause(1_500)
    }

    /**
     * Taps the first node carrying [label]. The list re-renders while it is being read, which
     * invalidates a node that was just found, so a stale node is looked up again instead of
     * failing the run.
     */
    private fun tap(label: String) {
        repeat(4) {
            try {
                val node = device.findObject(By.textContains(label))
                    ?: device.findObject(By.descContains(label))
                if (node == null) {
                    println("ScreenshotTest: not found: $label")
                    return
                }
                node.click()
                pause(1_500)
                return
            } catch (stale: StaleObjectException) {
                pause(1_000)
            }
        }
        println("ScreenshotTest: gave up on: $label")
    }

    /** Every station card plays on its own, so the first row starts a station. */
    private fun playFirstStation() {
        repeat(3) {
            try {
                val play = device.findObjects(By.descContains("تشغيل")).firstOrNull()
                if (play != null) {
                    play.click()
                } else {
                    device.click(device.displayWidth / 2, (device.displayHeight * 0.40f).toInt())
                }
                pause(1_500)
                return
            } catch (stale: StaleObjectException) {
                pause(1_000)
            }
        }
    }

    /** Home's playing card is the way into the full player. */
    private fun openNowPlaying() {
        repeat(3) {
            try {
                val card = device.findObject(By.descContains("يُشغَّل الآن"))
                if (card != null) {
                    card.click()
                } else {
                    device.click(device.displayWidth / 2, (device.displayHeight * 0.22f).toInt())
                }
                pause(2_000)
                return
            } catch (stale: StaleObjectException) {
                pause(1_000)
            }
        }
    }

    private fun pause(ms: Long) = Thread.sleep(ms)

    private fun shot(name: String) {
        val bitmap: Bitmap = instrumentation.uiAutomation.takeScreenshot()
        FileOutputStream(File(shots, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        println("ScreenshotTest: wrote $name ${bitmap.width}x${bitmap.height}")
    }
}
