package com.eyadmkv.mawja.feature.home

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/**
 * A live broadcast that belongs to someone else.
 *
 * البرنامج العام is not carried by any directory and has no stream the app can play, but the
 * broadcaster's own page plays it in a Dailymotion player. So this screen hosts their player rather
 * than pretending the station is one of ours: nothing here goes through the app's player, the media
 * session, the notification or the widget, and the screen says so in Arabic instead of letting
 * someone discover it when the phone locks.
 *
 * The player URL is the one their own site uses. The plain `/embed/video/` address answers Forbidden,
 * so it is not an alternative.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BroadcastScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The page is the broadcaster's; a reload is the only recovery the app can offer.
    var reloadKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    val view = LocalView.current

    // WebView audio is not a MediaSession, so Android will happily let the screen sleep and suspend
    // the app mid-sentence. Keeping the screen awake while this screen is open is the smallest
    // honest thing that stops it happening silently; the notice below says so out loud.
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MawjaSpacing.xSmall, end = MawjaSpacing.large, top = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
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

        if (loading || failed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MawjaSpacing.screen, vertical = MawjaSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (failed) R.string.broadcast_failed else R.string.broadcast_loading,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { reloadKey++ }) {
                    Text(stringResource(R.string.broadcast_reload))
                }
            }
        } else {
            Text(
                text = stringResource(R.string.broadcast_keep_open),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = MawjaSpacing.screen, vertical = MawjaSpacing.small),
            )
        }
    }
}

/** The player the broadcaster's own page uses. The bare `/embed/video/` address answers Forbidden. */
internal const val BROADCAST_PLAYER_URL = "https://geo.dailymotion.com/player/xi5eg.html?video=x8n6dt3"
