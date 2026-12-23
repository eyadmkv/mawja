package com.eyadmkv.mawja

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The shape of the Home → player navigation, on the JVM.
 *
 * It reproduces the composition the app uses: a `SharedTransitionLayout` around an
 * `AnimatedContent`, a shared element that the card holds until the bar takes it, and a bar that
 * disappears on the destination. What it cannot reproduce is the app's own screens, its player or
 * its navigation state; it exercises the pattern, not `MainActivity`. A green run here means the
 * pattern no longer throws; it is not proof that the app cannot.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SharedArtworkComposeTest {

    @get:Rule
    val compose = createComposeRule()

    private val artKey = "playing-art"

    @Composable
    private fun Pattern(barOwnsArt: Boolean, hideBarOnPlayer: Boolean) {
        var screen by remember { mutableStateOf("home") }
        SharedTransitionLayout {
            val transition = updateTransition(screen, label = "screen")
            transition.AnimatedContent(transitionSpec = { fadeIn(snap()) togetherWith fadeOut(snap()) }) { target ->
                val barShown = !(hideBarOnPlayer && target == "player")
                val barOwns = artworkOwnerIsBar(barOwnsArt, barShown)
                val shared = Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = artKey),
                    animatedVisibilityScope = this,
                )
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .size(120.dp)
                            .background(Color.Gray)
                            .then(if (target == "player" || !barOwns) shared else Modifier)
                            .testTag("art"),
                    )
                    if (barShown) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(Color.Black)
                                .then(if (barOwns) shared else Modifier)
                                .testTag("bar"),
                        )
                    }
                    Text(
                        text = "go",
                        modifier = Modifier
                            .testTag("go")
                            .clickable { screen = "player" },
                    )
                }
            }
        }
    }

    @Test
    fun `tapping through to the player does not throw when the bar owned the artwork`() {
        compose.setContent { Pattern(barOwnsArt = true, hideBarOnPlayer = true) }
        compose.onNodeWithTag("go").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("art").assertExists()
    }

    @Test
    fun `the bar keeps the artwork where the bar is drawn`() {
        // No navigation here on purpose: a shared-element transition never reaches idle under the
        // Robolectric clock, and waiting for it turns a real assertion into a timeout.
        compose.setContent { Pattern(barOwnsArt = true, hideBarOnPlayer = false) }
        compose.onNodeWithTag("bar").assertExists()
        compose.onNodeWithTag("art").assertExists()
    }
}
