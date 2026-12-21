package com.eyadmkv.mawja.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * What one page of the phone's browser answered about a broadcast.
 *
 * [manifest] is the master playlist when the page read one. When it did not, [reason] says what
 * happened instead, in the words the page or the request reported. [masterUrl] carries the master's
 * address whenever the page learned it, because a second attempt as a page of its own needs it.
 */
internal data class BrowserAnswer(
    val manifest: String? = null,
    val masterUrl: String? = null,
    val reason: String? = null,
)

/**
 * The requests in this package that only the phone's browser can make.
 *
 * Dailymotion's manifest host refuses the TLS fingerprint of every client that is not a browser,
 * and its cross-origin permission is written for Dailymotion's own origins only. Measured 20
 * December 2026: the same manifest is readable from a page on `www.dailymotion.com`, refused to a
 * page on any other origin, and refused to a page with no origin of its own, such as the data
 * document `loadDataWithBaseURL` builds. So the request has to be made from inside a page
 * Dailymotion itself served, and the answer comes back as a [BrowserAnswer].
 */
internal interface BroadcastBrowser {

    /** The master manifest, asked for from a page on Dailymotion's own origin. */
    suspend fun manifest(metadataUrl: String): BrowserAnswer

    /** [url] as the document the browser navigated to, for the second attempt at a master. */
    suspend fun document(url: String): BrowserAnswer
}

/**
 * The page's answer, read from the JSON its script hands back.
 *
 * Every failure keeps its own reason. A refused request comes back as an empty body, and an empty
 * body read as a playlist is exactly the kind of plausible answer that leaves a station silent, so
 * the status and the shape of the body are both checked here rather than further down.
 */
internal fun readBrowserAnswer(json: String): BrowserAnswer {
    val root = runCatching { Json.parseToJsonElement(json) }.getOrNull() as? JsonObject
        ?: return BrowserAnswer(reason = "the browser gave no readable answer")

    fun text(key: String): String? = (root[key] as? JsonPrimitive)?.content?.takeIf { it.isNotEmpty() }
    fun status(): Int? = text("status")?.toIntOrNull()

    return when (text("step")) {
        "manifest" -> {
            val code = status()
            val manifest = playlistOrNull(text("text"))
            when {
                // The status comes first: a body that happens to look like a playlist behind an
                // error status is the error, not a manifest.
                code != null && code !in 200..299 ->
                    BrowserAnswer(reason = "the manifest host answered HTTP $code", masterUrl = text("master"))
                manifest != null -> BrowserAnswer(manifest = manifest, masterUrl = text("master"))
                else -> BrowserAnswer(
                    reason = "the manifest host answered with something that is not a playlist",
                    masterUrl = text("master"),
                )
            }
        }

        "configuration" -> {
            val code = status()
            if (code != null && code != 200) {
                BrowserAnswer(reason = "the player configuration answered HTTP $code")
            } else {
                BrowserAnswer(reason = "the player configuration named no stream")
            }
        }

        "document" -> {
            val body = text("text")
            when {
                playlistOrNull(body) != null -> BrowserAnswer(manifest = playlistOrNull(body))
                body.isNullOrBlank() ->
                    BrowserAnswer(reason = "the browser played the stream instead of showing it")
                else -> BrowserAnswer(reason = "the browser showed something that is not a playlist")
            }
        }

        "fetch" -> BrowserAnswer(
            reason = "the browser's request failed (" + (text("error") ?: "no reason given") + ")",
            // A request that failed after the configuration was read still knows the master, and
            // the second attempt at a master needs that address.
            masterUrl = text("master"),
        )

        else -> BrowserAnswer(reason = "the browser gave no readable answer")
    }
}

/**
 * The text when it is an HLS playlist, and null for anything else.
 *
 * This is the check that keeps a failure from passing as a success. A refused request leaves an
 * empty body, and a browser that decides to play a manifest leaves a player with no text at all;
 * neither is a manifest, and both would otherwise be read as one.
 */
internal fun playlistOrNull(text: String?): String? {
    val trimmed = text?.trim().orEmpty()
    return trimmed.takeIf { it.startsWith("#EXTM3U") }
}
