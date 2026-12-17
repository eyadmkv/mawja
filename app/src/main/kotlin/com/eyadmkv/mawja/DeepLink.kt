package com.eyadmkv.mawja

import android.content.Intent
import android.net.Uri

/**
 * Links into the app: `mawja://station/<uuid>` for anything that can open a custom scheme, and the
 * same station on the web link for the places that cannot (most chat apps only make http links
 * clickable). Both carry the directory's station id.
 */
object DeepLink {

    const val SCHEME = "mawja"
    const val HOST = "station"

    /**
     * The web link's host. It has to be a domain the app's owner controls, and for the link to open
     * the app rather than a browser, that domain must serve
     * `/.well-known/assetlinks.json` naming this app and the signing certificate. Until he picks
     * one, the custom scheme works and the https link points here.
     */
    const val WEB_HOST = "mawja.app"

    /** The station id in an intent, or null when the intent is not a station link. */
    fun stationId(intent: Intent?): String? = intent?.data?.let(::stationId)

    fun stationId(uri: Uri): String? = when {
        uri.scheme == SCHEME && uri.host == HOST -> uri.lastPathSegment
        uri.scheme == "https" && uri.host == WEB_HOST && uri.pathSegments.firstOrNull() == HOST ->
            uri.pathSegments.getOrNull(1)
        else -> null
    }

    /** The link to share for a station, and the words around it are the caller's. */
    fun linkFor(stationId: String): String = "https://$WEB_HOST/$HOST/$stationId"

    fun customSchemeLink(stationId: String): String = "$SCHEME://$HOST/$stationId"
}
