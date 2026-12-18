package com.eyadmkv.mawja.core.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * One request, made by the phone's browser instead of by the app.
 *
 * Dailymotion's manifest host refuses the TLS fingerprint of most non-browser clients (see
 * [NmaBroadcastSource.fetchMaster]) and serves the same request to a browser. A WebView is the
 * browser the phone already has, so this loads a page the app wrote itself, on Dailymotion's own
 * origin so the request is the same one a browser makes, and reads the answer back through a
 * one-method bridge. Only that page's script can reach the bridge: nothing from the network is
 * loaded into it.
 */
internal class BrowserTextFetcher(private val context: Context) {

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetch(url: String, timeoutMs: Long = TIMEOUT_MS): String? =
        withContext(Dispatchers.Main) {
            val web = runCatching { WebView(context) }.getOrNull() ?: return@withContext null
            runCatching {
                web.settings.javaScriptEnabled = true
                suspendCancellableCoroutine { continuation ->
                    val handler = Handler(Looper.getMainLooper())
                    var finished = false
                    val finish: (String?) -> Unit = { text ->
                        handler.post {
                            if (!finished) {
                                finished = true
                                handler.removeCallbacksAndMessages(null)
                                if (continuation.isActive) continuation.resume(text)
                                runCatching { web.destroy() }
                            }
                        }
                    }
                    web.addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onText(text: String) = finish(text)

                            @JavascriptInterface
                            fun onFailure() = finish(null)
                        },
                        BRIDGE_NAME,
                    )
                    web.loadDataWithBaseURL(BASE_URL, page(url), "text/html", "utf-8", null)
                    handler.postDelayed({ finish(null) }, timeoutMs)
                    continuation.invokeOnCancellation { finish(null) }
                }
            }.getOrNull()
        }

    /** The page: nothing but the one request, and its answer handed to the bridge. */
    private fun page(url: String): String = """
        <!doctype html>
        <html><body><script>
        fetch(${javascriptString(url)}, { credentials: 'include' })
          .then(function (response) { return response.text(); })
          .then(function (text) { $BRIDGE_NAME.onText(text); })
          .catch(function () { $BRIDGE_NAME.onFailure(); });
        </script></body></html>
    """.trimIndent()

    private fun javascriptString(text: String): String =
        "'" + text.replace("\\", "\\\\").replace("'", "\\'") + "'"

    private companion object {
        const val BRIDGE_NAME = "MawjaManifest"

        /**
         * The origin the request is made from: Dailymotion's own, which is where the manifest's
         * cross-origin permission was measured.
         */
        const val BASE_URL = "https://www.dailymotion.com/"

        const val TIMEOUT_MS = 15_000L
    }
}
