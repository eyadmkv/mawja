package com.eyadmkv.mawja.core.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * The requests that only a browser can make, made by the phone's own browser.
 *
 * Dailymotion's manifest host answers a browser and refuses everything else (see
 * [BroadcastSource]), and it only lets Dailymotion's own pages read the answer. So each request
 * runs as a script inside a page Dailymotion served: [PAGE] for the configuration and the master it
 * names, and the master's own address for the second attempt.
 *
 * The page is a real document on Dailymotion's origin, not markup the app writes itself. That
 * distinction is the whole point: a document loaded with `loadDataWithBaseURL` has no origin of its
 * own, and its request is refused by the same cross-origin rule that lets Dailymotion's pages
 * through. A page that Dailymotion actually served carries the origin, so the answer comes back.
 *
 * Nothing here can wait forever. Each request has a deadline, a page that fails to load is its own
 * answer, and a body that is not a playlist is a refusal rather than a manifest, so the caller
 * always gets a reason it can show and never a request that hangs.
 */
internal class BrowserTextFetcher(private val context: Context) : BroadcastBrowser {

    override suspend fun manifest(metadataUrl: String): BrowserAnswer =
        ask(PAGE, configurationScript(metadataUrl), SCRIPT_TIMEOUT_MS)

    override suspend fun document(url: String): BrowserAnswer =
        ask(url, documentScript, DOCUMENT_TIMEOUT_MS)

    /** One page, one script, one answer, or a reason and a deadline that closed it. */
    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ask(url: String, script: String, timeoutMs: Long): BrowserAnswer =
        withContext(Dispatchers.Main) {
            val web = runCatching { WebView(context) }.getOrNull()
                ?: return@withContext BrowserAnswer(reason = "the phone has no browser to ask")
            val seconds = timeoutMs / 1000
            suspendCancellableCoroutine { continuation ->
                val handler = Handler(Looper.getMainLooper())
                var answered = false

                // The bridge answers on its own thread and the page answers on the main one, so
                // every answer is posted and the first one wins.
                val answer: (BrowserAnswer) -> Unit = { value ->
                    handler.post {
                        if (!answered) {
                            answered = true
                            handler.removeCallbacksAndMessages(null)
                            runCatching { web.destroy() }
                            if (continuation.isActive) continuation.resume(value)
                        }
                    }
                }

                web.settings.javaScriptEnabled = true
                web.addJavascriptInterface(AnswerBridge(answer), BRIDGE)
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, pageUrl: String) {
                        view.evaluateJavascript(script, null)
                    }

                    override fun onReceivedHttpError(
                        view: WebView,
                        request: WebResourceRequest,
                        response: WebResourceResponse,
                    ) {
                        if (request.isForMainFrame && response.statusCode >= 400) {
                            answer(
                                BrowserAnswer(
                                    reason = "the browser's page answered HTTP " + response.statusCode,
                                ),
                            )
                        }
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: WebResourceError,
                    ) {
                        if (request.isForMainFrame) {
                            answer(
                                BrowserAnswer(
                                    reason = "the browser could not open its page (" + error.description + ")",
                                ),
                            )
                        }
                    }
                }

                handler.postDelayed(
                    { answer(BrowserAnswer(reason = "the browser did not answer within $seconds s")) },
                    timeoutMs,
                )
                continuation.invokeOnCancellation {
                    handler.removeCallbacksAndMessages(null)
                    runCatching { web.destroy() }
                }
                runCatching { web.loadUrl(url) }.onFailure { failure ->
                    answer(BrowserAnswer(reason = "the browser could not open its page (" + failure.message + ")"))
                }
            }
        }

    /**
     * The configuration first, then the master it names, both asked for by the same browser.
     *
     * Asking for the configuration here rather than in the app is deliberate: the master's address
     * carries a signature minted for the client that asked, and one minted anywhere else comes back
     * refused. The same browser makes both requests, so the signature belongs to it.
     */
    private fun configurationScript(metadataUrl: String): String = """
        (function () {
          function report(answer) { $BRIDGE.onAnswer(JSON.stringify(answer)); }
          var master = null;
          fetch(${javascriptString(metadataUrl)}, { credentials: 'omit' })
            .then(function (configuration) {
              if (!configuration.ok) {
                report({ step: 'configuration', status: configuration.status });
                return;
              }
              return configuration.json().then(function (json) {
                var list = (json.qualities && json.qualities.auto) || [];
                for (var i = 0; i < list.length; i++) {
                  if (list[i] && list[i].type === 'application/x-mpegURL' && list[i].url) {
                    master = list[i].url;
                    break;
                  }
                }
                if (!master) {
                  report({ step: 'configuration', status: configuration.status });
                  return;
                }
                return fetch(master, { credentials: 'omit' }).then(function (manifest) {
                  return manifest.text().then(function (text) {
                    report({ step: 'manifest', status: manifest.status, master: master, text: text });
                  });
                });
              });
            })
            .catch(function (error) {
              report({ step: 'fetch', error: String(error), master: master });
            });
        })();
    """.trimIndent()

    /**
     * The page's own text, for the attempt where the master is the document the browser opened.
     *
     * Chromium turns a playlist into a media player rather than showing it as text, so this often
     * answers with nothing at all; that is reported as its own reason and not mistaken for a
     * manifest.
     */
    private val documentScript: String = """
        (function () {
          var text = (document.documentElement && document.documentElement.textContent) || '';
          $BRIDGE.onAnswer(JSON.stringify({ step: 'document', text: text }));
        })();
    """.trimIndent()

    private fun javascriptString(text: String): String =
        "'" + text.replace("\\", "\\\\").replace("'", "\\'") + "'"

    /** The page's only way back into the app: one method, and it only ever carries an answer. */
    private class AnswerBridge(private val answer: (BrowserAnswer) -> Unit) {

        @JavascriptInterface
        fun onAnswer(json: String) = answer(readBrowserAnswer(json))
    }

    private companion object {
        const val BRIDGE = "MawjaManifest"

        /**
         * A real document on Dailymotion's origin, and a small one: the script only needs a page
         * from the right origin to run in, and this is the page that is always there.
         */
        const val PAGE = "https://www.dailymotion.com/robots.txt"

        /** Two requests: the configuration, then the master it names. */
        const val SCRIPT_TIMEOUT_MS = 12_000L

        /** One navigation, already resolved by the time it runs. */
        const val DOCUMENT_TIMEOUT_MS = 8_000L
    }
}
