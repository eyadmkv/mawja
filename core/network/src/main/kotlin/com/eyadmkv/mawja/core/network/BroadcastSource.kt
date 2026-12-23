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
class BroadcastUnavailable(
    message: String,
    cause: Throwable? = null,
    /**
     * The broadcaster says this station is not broadcasting at the moment, so the stream is not
     * missing and a retry cannot help. Measured 23 December 2026 on إذاعة صوت العرب.
     */
    val offAir: Boolean = false,
) : Exception(message, cause)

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
 *     [BroadcastResolver]);
 *  3. the master lists one audio-only rendition per bitrate, and the loudest is the one to play.
 *
 * The rendition URL carries a signature that expires, so nothing here is cached: a broadcast is
 * resolved when it is asked for, and resolved again when the player reports the stream gone.
 *
 * Once the master is in hand the rest is plain HLS that any client can fetch: measured 20 December
 * 2026, the rendition playlist, its init segment and its media segments all answer the app's own
 * OkHttp with 200, and only the master is picky about who asks.
 */
class BroadcastSource(
    context: Context,
    private val userAgent: String,
    private val client: OkHttpClient = OkHttpClient(),
) {

    private val resolver = BroadcastResolver(
        configuration = { url -> httpGet(url) },
        master = { url -> httpGet(url) },
        browser = BrowserTextFetcher(context),
    )

    /** The audio-only rendition and its picture, for one of the broadcaster's live videos. */
    suspend fun resolve(videoId: String): BroadcastStream = resolver.resolve(videoId)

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

/**
 * One broadcast, resolved in the order the network allows, and never without a reason.
 *
 * `cdndirector.dailymotion.com` answers 403 (x-error-code E005) to curl, wget, Java's own client
 * and node, and 200 to a browser, for the same URL with the same headers: the refusal is of the
 * client, not of the request. So there are three attempts, cheapest first:
 *
 *  1. the app's own client asks for everything. Measured December 2026 it is refused at the
 *     master, and it stays because it is the cheapest path on the day that changes;
 *  2. the phone's browser asks for both, from inside a page Dailymotion served. The master's
 *     signature is minted for the client that asked for the configuration, so the same browser
 *     makes both requests;
 *  3. the master as a page of its own, for the case where a page's cross-origin request is refused
 *     but a navigation is not.
 *
 * Every attempt that fails leaves its reason behind, and when all of them fail those reasons are
 * what [BroadcastUnavailable] carries. A station that cannot play says why; it does not go quiet.
 */
internal class BroadcastResolver(
    private val configuration: suspend (String) -> String?,
    private val master: suspend (String) -> String?,
    private val browser: BroadcastBrowser,
) {

    suspend fun resolve(videoId: String): BroadcastStream {
        val configurationUrl = BroadcastSource.metadataUrl(videoId)
        val reasons = mutableListOf<String>()

        val playerConfiguration = configuration(configurationUrl)
        if (playerConfiguration == null) reasons += "the player configuration could not be read"
        // A live video that is not broadcasting answers with an error and no qualities at all. That
        // is a station that has nothing to send, not a request that went wrong.
        val offAir = broadcastIsOffAir(playerConfiguration)
        if (offAir) reasons += "the broadcaster says the station is off air"
        val artwork = playerConfiguration?.let { broadcastArtworkUrl(it) }
        val namedMaster = playerConfiguration?.let { masterManifestUrl(it) }
        if (namedMaster == null) reasons += "the player configuration named no master"

        // 1. The app's own client. A refused master leaves an empty body behind, and an empty body
        //    is not a playlist, so this cannot pass for success.
        if (namedMaster != null) {
            val manifest = master(namedMaster)?.let { playlistOrNull(it) }
            if (manifest == null) {
                reasons += "the app's own request for the master was refused"
            } else {
                val rendition = audioRendition(manifest, namedMaster)
                if (rendition != null) return BroadcastStream(rendition, artwork)
                reasons += "the master named no audio-only rendition"
            }
        }

        // 2. The phone's browser, from a page on Dailymotion's own origin.
        val answered = browser.manifest(configurationUrl)
        val answeredManifest = answered.manifest
        if (answeredManifest == null) {
            answered.reason?.let { reasons += it }
        } else {
            val base = answered.masterUrl ?: namedMaster
            val rendition = base?.let { audioRendition(answeredManifest, it) }
            if (rendition != null) return BroadcastStream(rendition, artwork)
            reasons += "the master named no audio-only rendition"
        }

        // 3. The master as the document the browser navigated to.
        val masterUrl = answered.masterUrl ?: namedMaster
        if (masterUrl == null) {
            reasons += "the master's address was never learned"
        } else {
            val page = browser.document(masterUrl)
            val pageManifest = page.manifest
            if (pageManifest == null) {
                page.reason?.let { reasons += it }
            } else {
                val rendition = audioRendition(pageManifest, masterUrl)
                if (rendition != null) return BroadcastStream(rendition, artwork)
                reasons += "the master named no audio-only rendition"
            }
        }

        throw BroadcastUnavailable(reasons.joinToString("; "), offAir = offAir)
    }
}

/**
 * Whether the broadcaster's own answer says the station is off air.
 *
 * A live video that is not broadcasting reports `live_public_status` as anything other than
 * `on_air` - "unprogrammed" when the channel has no stream at the moment - and carries no
 * `qualities` object at all, which is why resolution fails with "named no master". The status is
 * what tells the two apart: a video that is on air and refused for some other reason still says
 * `on_air`.
 */
internal fun broadcastIsOffAir(configuration: String?): Boolean {
    val text = configuration ?: return false
    val root = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return false
    val status = (root["live_public_status"] as? JsonPrimitive)?.content ?: return false
    return status != "on_air"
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
