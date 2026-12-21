package com.eyadmkv.mawja

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import com.eyadmkv.mawja.core.ui.theme.MawjaTheme
import com.eyadmkv.mawja.feature.podcasts.EpisodePlayerScreen
import com.eyadmkv.mawja.feature.podcasts.TranscriptUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * The one row where a glyph has to point the way the language reads.
 *
 * Back 15 and forward 30 are drawn with a curl and an arrowhead, and the app mirrors them in an
 * Arabic layout. A screenshot of the running app cannot be relied on for this: the row only exists
 * on the episode player, which needs a live podcast to reach. So the screen is composed here with a
 * made-up episode, once in Arabic reading right to left and once in English reading left to right,
 * and both images are written next to the walkthrough's.
 */
@RunWith(AndroidJUnit4::class)
class TransportRowScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val shots = File(
        requireNotNull(instrumentation.targetContext.getExternalFilesDir(null)),
        "shots",
    ).apply { mkdirs() }

    @Test
    fun arabicTransportRow() {
        capture(language = "ar", direction = LayoutDirection.Rtl, name = "transport-ar")
    }

    @Test
    fun englishTransportRow() {
        capture(language = "en", direction = LayoutDirection.Ltr, name = "transport-en")
    }

    private fun capture(language: String, direction: LayoutDirection, name: String) {
        val base = instrumentation.targetContext
        val configuration = Configuration(base.resources.configuration).apply {
            setLocales(LocaleList.forLanguageTags(language))
        }
        val localized = base.createConfigurationContext(configuration)
        val show = PodcastShow(id = "show-1", title = "فنجان", author = "ثمانية")
        val episode = PodcastEpisode(
            id = "ep-1",
            showId = show.id,
            title = "الحلقة الأولى",
            audioUrl = "https://example.test/episode.mp3",
        )
        compose.setContent {
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides configuration,
                LocalLayoutDirection provides direction,
            ) {
                MawjaTheme {
                    EpisodePlayerScreen(
                        show = show,
                        episode = episode,
                        playing = false,
                        buffering = false,
                        saved = false,
                        positionMs = 0L,
                        durationMs = 2_400_000L,
                        speed = 1f,
                        transcript = TranscriptUi.Absent,
                        position = null,
                        onBack = {},
                        onTogglePlay = {},
                        onSeekTo = {},
                        onSeekBy = {},
                        onSpeed = {},
                        onSleepTimer = {},
                        onToggleFavorite = {},
                        onShare = {},
                        onPrevious = {},
                        onNext = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        Thread.sleep(2_000)
        val bitmap: Bitmap = instrumentation.uiAutomation.takeScreenshot()
        FileOutputStream(File(shots, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        println("TransportRowScreenshotTest: wrote $name ${bitmap.width}x${bitmap.height}")
    }
}
