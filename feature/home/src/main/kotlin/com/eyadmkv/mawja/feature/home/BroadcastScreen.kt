package com.eyadmkv.mawja.feature.home

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.eyadmkv.mawja.core.ui.component.LiveChip
import com.eyadmkv.mawja.core.ui.component.PlayPauseButton
import com.eyadmkv.mawja.core.ui.component.StationArtwork
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.LocalMawjaAccent
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/** Where the broadcast stands: not asked for yet, being resolved, ready, or out of the app's reach. */
enum class BroadcastPhase {
    Idle,
    Resolving,
    Ready,

    /** The app's own player could not reach the stream, so the broadcaster's own page plays it. */
    Unavailable,
}

/**
 * إذاعة البرنامج العام, the National Media Authority's general programme.
 *
 * The broadcast used to be nothing but the broadcaster's Dailymotion page in a WebView, which is
 * why it needed the screen on: a WebView has no media session, so Android was free to suspend it the
 * moment the display went off. The station is now resolved into an audio-only HLS rendition and
 * played by the app's own player (see `NmaBroadcastSource`), so this screen is the same surface as
 * Now Playing: a play control, the wave's colours, the sleep timer, and a notification and lock
 * screen that keep working with the phone in a pocket.
 *
 * The broadcaster's page is still here as the last resort. When the app's player cannot reach the
 * stream the screen says so in Arabic and hands over to that page, which keeps the screen on and
 * says why, rather than pretending the broadcast is playing in the background.
 */
@Composable
fun BroadcastScreen(
    phase: BroadcastPhase,
    playing: Boolean,
    buffering: Boolean,
    artworkUrl: String?,
    sleepRemaining: String?,
    onPlayPause: () -> Unit,
    onSleepTimer: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MawjaSpacing.xSmall, end = MawjaSpacing.large, top = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.broadcast_back),
                    modifier = Modifier.graphicsLayer { scaleX = -1f },
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.broadcast_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.broadcast_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(
            text = stringResource(R.string.broadcast_owner_notice),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = MawjaSpacing.screen, vertical = MawjaSpacing.small),
        )

        if (phase == BroadcastPhase.Unavailable) {
            Text(
                text = stringResource(R.string.broadcast_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = MawjaSpacing.screen, vertical = MawjaSpacing.small),
            )
            BroadcasterPlayer(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else {
            AppPlayer(
                phase = phase,
                playing = playing,
                buffering = buffering,
                artworkUrl = artworkUrl,
                sleepRemaining = sleepRemaining,
                onPlayPause = onPlayPause,
                onSleepTimer = onSleepTimer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The app's own player: the station's mark, what it is, and the one control that makes sound. */
@Composable
private fun AppPlayer(
    phase: BroadcastPhase,
    playing: Boolean,
    buffering: Boolean,
    artworkUrl: String?,
    sleepRemaining: String?,
    onPlayPause: () -> Unit,
    onSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MawjaSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StationArtwork(
                    logoUrl = artworkUrl,
                    size = 216.dp,
                    shape = MaterialTheme.shapes.extraLarge,
                )
                Text(
                    text = stringResource(R.string.broadcast_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = MawjaSpacing.xLarge),
                )
                Box(modifier = Modifier.padding(top = MawjaSpacing.small)) {
                    LiveChip()
                }
                Text(
                    text = stringResource(
                        if (phase == BroadcastPhase.Resolving) {
                            R.string.broadcast_connecting
                        } else {
                            R.string.broadcast_hint
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = MawjaSpacing.medium),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MawjaSpacing.xLarge),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The second door to the sleep sheet, as on Now Playing: while a timer runs the button
            // carries the time instead of the glyph, in the signal's own colour.
            IconButton(onClick = onSleepTimer) {
                if (sleepRemaining != null) {
                    Text(
                        text = sleepRemaining,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = LocalMawjaAccent.current,
                    )
                } else {
                    MawjaIcon(
                        icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_timer,
                        contentDescription = stringResource(R.string.broadcast_sleep),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            PlayPauseButton(
                playing = playing,
                buffering = buffering,
                onClick = onPlayPause,
                // A tap while the stream is being resolved would only start a second one.
                enabled = phase != BroadcastPhase.Resolving,
                size = 76.dp,
            )
            // The play control stays centred: the sleep button sits on one side and this holds the
            // same width on the other, rather than a second action the broadcast does not have.
            Box(modifier = Modifier.size(48.dp))
        }
    }
}

/**
 * The broadcaster's own page, for the times the app's player cannot reach the stream.
 *
 * WebView audio is not a media session, so Android will let the screen sleep and suspend the app
 * mid-sentence. Keeping the screen awake while this is on screen is the smallest honest thing that
 * stops it happening silently, and the notice under it says so out loud.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BroadcasterPlayer(modifier: Modifier = Modifier) {
    // The page is the broadcaster's; a reload is the only recovery the app can offer.
    var reloadKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    val view = LocalView.current

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(modifier = modifier) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // The player's own play button is a tap, so this changes nothing for a person
                    // and stops the page from being blocked when it starts audio by itself.
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                        }

                        @Deprecated("Kept for the API levels below 23 that minSdk does not reach anyway")
                        override fun onReceivedError(
                            view: WebView?,
                            errorCode: Int,
                            description: String?,
                            failingUrl: String?,
                        ) {
                            failed = true
                            loading = false
                        }
                    }
                    loadUrl(BROADCAST_PLAYER_URL)
                }
            },
            update = { webView ->
                if (reloadKey > 0) {
                    failed = false
                    loading = true
                    webView.loadUrl(BROADCAST_PLAYER_URL)
                }
            },
            onRelease = { webView ->
                webView.loadUrl("about:blank")
                webView.destroy()
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MawjaSpacing.screen, vertical = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    when {
                        failed -> R.string.broadcast_failed
                        loading -> R.string.broadcast_loading
                        else -> R.string.broadcast_fallback_notice
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { reloadKey++ }) {
                Text(stringResource(R.string.broadcast_reload))
            }
        }
    }
}

/** The player the broadcaster's own page uses. The bare `/embed/video/` address answers Forbidden. */
internal const val BROADCAST_PLAYER_URL = "https://geo.dailymotion.com/player/xi5eg.html?video=x8n6dt3"
