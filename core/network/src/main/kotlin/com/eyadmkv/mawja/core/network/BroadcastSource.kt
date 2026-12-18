package com.eyadmkv.mawja.core.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/** The broadcast could not be resolved to something the app's player can open. */
class BroadcastUnavailable(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * What a resolved broadcast is: the audio to play, and the broadcaster's own picture of it.
 *
 * [artworkUrl] is the live video's current frame. The station's own mark is a 60px avatar, which is
 * right for a notification and wrong for a player screen, so the frame is what the app shows while
 * the broadcast is on air.
 */
data class BroadcastStream(val url: String, val artworkUrl: String?)

/**
 * The National Media Authority's stations, resolved into audio the app's own player can open.
 *
 * The broadcaster carries each station as a Dailymotion live video, and the only way the app could
 * hear one was by hosting the broadcaster's page in a WebView. A WebView has no media session, so
 * the sound died the moment the screen went off. The live video is not really a video: it carries
 * audio-only renditions, and those are plain HLS the app can play itself.
 *
 * Three steps, and only the middle one is awkward:
 *  1. the player's own configuration names the HLS master;
 *  2. the master sits on a CDN that answers a browser and refuses most other clients (see
 *     [fetchMaster]);
 *  3. the master lists one audio-only rendition per bitrate, and the loudest is the one to play.
 *
 * The rendition URL carries a signature that expires, so nothing here is cached: a broadcast is
 * resolved when it is asked for, and resolved again when the player reports the stream gone.
 */
class BroadcastSource(
    private val context: Context,
    private val userAgent: String,
    private val client: OkHttpClient = OkHttpClient(),
) {

    /** The audio-only rendition and its picture, for one of the broadcaster's live videos. */
    suspend fun resolve(videoId: String): BroadcastStream {
        val configuration = httpGet(metadataUrl(videoId)) ?: throw BroadcastUnavailable("player configuration")
        val masterUrl = masterManifestUrl(configuration) ?: throw BroadcastUnavailable("no master manifest")
        val master = fetchMaster(masterUrl) ?: throw BroadcastUnavailable("master manifest refused")
        val rendition = audioRendition(master, masterUrl)
            ?: throw BroadcastUnavailable("no audio-only rendition")
        return BroadcastStream(url = rendition, artworkUrl = broadcastArtworkUrl(configuration))
    }

    private suspend fun httpGet(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Referer", REFERER)
                .header("Accept", "*/*")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                response.body.string()
            }
        }.getOrNull()
    }

    /**
     * The master manifest, from the host that will not talk to most clients.
     *
     * `cdndirector.dailymotion.com` answers 403 (x-error-code E005) to curl, wget, Java's own client
     * and node, and 200 to a browser, for the same URL with the same headers: the refusal is of the
     * client, not of the request, and it moves: python's client was served one evening and refused
     * the next. The segments themselves are not protected at all. A phone's
     * OkHttp is another client again, so the first attempt is OkHttp and the fallback is the WebView
     * the phone already has, which is a browser by construction. Measured December 2026: if the CDN
     * ever stops refusing, the first attempt wins and the fallback never runs.
     */
    private suspend fun fetchMaster(url: String): String? {
        httpGet(url)?.let { return it }
        return BrowserTextFetcher(context).fetch(url)
    }

    companion object {
        private const val REFERER = "https://www.dailymotion.com/"

        /**
         * The player's configuration for one of the broadcaster's videos. `embedder` is the
         * broadcaster's own site, which is what the NMA limited the videos to; without it
         * Dailymotion answers "Content not Available".
         */
        internal fun metadataUrl(videoId: String): String =
            "https://www.dailymotion.com/player/metadata/video/" + videoId +
                "?embedder=https%3A%2F%2Fwww.maspero.eg"
    }
}

/** The HLS master's URL out of the player's configuration JSON. */
internal fun masterManifestUrl(configuration: String): String? {
    val root = runCatching { Json.parseToJsonElement(configuration) }.getOrNull() as? JsonObject
        ?: return null
    val renditions = (root["qualities"] as? JsonObject)?.get("auto") as? JsonArray ?: return null
    for (element in renditions) {
        val entry = element as? JsonObject ?: continue
        val type = (entry["type"] as? JsonPrimitive)?.content
        val url = (entry["url"] as? JsonPrimitive)?.content
        if (type == HLS_MIME_TYPE && !url.isNullOrBlank()) return url
    }
    return null
}

/** The broadcaster's picture of the broadcast: the live video's largest published frame. */
internal fun broadcastArtworkUrl(configuration: String): String? {
    val root = runCatching { Json.parseToJsonElement(configuration) }.getOrNull() as? JsonObject
        ?: return null
    val thumbnails = root["thumbnails"] as? JsonObject ?: return null
    for (size in ARTWORK_SIZES) {
        val url = (thumbnails[size] as? JsonPrimitive)?.content
        if (!url.isNullOrBlank()) return url
    }
    return null
}

/**
 * The loudest audio-only rendition in a master playlist, made absolute and cleaned.
 *
 * The playlist names its audio renditions in `EXT-X-MEDIA` lines rather than in the `EXT-X-STREAM-INF`
 * variants, so picking a variant would pick the picture as well; a radio app wants the audio group.
 * The `#cell=` fragment Dailymotion appends is a cache hint for its own CDN and is dropped, because
 * a player that keeps it asks for a URL that does not exist.
 */
internal fun audioRendition(master: String, masterUrl: String): String? {
    var best: Pair<Int, String>? = null
    for (raw in master.lineSequence()) {
        val line = raw.trim()
        if (!line.startsWith("#EXT-X-MEDIA:")) continue
        val attributes = playlistAttributes(line.removePrefix("#EXT-X-MEDIA:"))
        if (attributes["TYPE"] != "AUDIO") continue
        val uri = attributes["URI"]?.takeIf { it.isNotBlank() } ?: continue
        val bitrate = BITRATE_IN_NAME.find(uri)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        if (best == null || bitrate > best.first) best = bitrate to uri
    }
    val uri = best?.second ?: return null
    return absoluteUrl(uri, masterUrl)
}

/** A playlist's attribute list, whose values may be quoted and may contain commas. */
private fun playlistAttributes(text: String): Map<String, String> {
    val attributes = mutableMapOf<String, String>()
    val part = StringBuilder()
    var quoted = false
    val parts = mutableListOf<String>()
    for (character in text) {
        when {
            character == '"' -> {
                quoted = !quoted
                part.append(character)
            }
            character == ',' && !quoted -> {
                parts += part.toString()
                part.clear()
            }
            else -> part.append(character)
        }
    }
    if (part.isNotEmpty()) parts += part.toString()
    for (entry in parts) {
        val separator = entry.indexOf('=')
        if (separator <= 0) continue
        val key = entry.substring(0, separator).trim()
        val value = entry.substring(separator + 1).trim().removeSurrounding("\"")
        attributes[key] = value
    }
    return attributes
}

/** A playlist's relative URI, resolved against the playlist that named it. */
internal fun absoluteUrl(uri: String, base: String): String {
    val clean = uri.substringBefore('#')
    if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
    val withoutFragment = base.substringBefore('#')
    val lastSlash = withoutFragment.lastIndexOf('/')
    if (lastSlash <= 0) return clean
    return withoutFragment.substring(0, lastSlash + 1) + clean
}

private const val HLS_MIME_TYPE = "application/x-mpegURL"

/** The frame sizes Dailymotion publishes, best first; a live video may not have them all. */
private val ARTWORK_SIZES = listOf("720", "480", "360", "240", "180", "120", "60")

/** `live-aac-128.m3u8` names its own bitrate; a rendition that does not is simply the fallback. */
private val BITRATE_IN_NAME = Regex("""-(\d+)\.m3u8""")
