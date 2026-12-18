package com.eyadmkv.mawja.core.playback

import com.eyadmkv.mawja.core.model.Station

/**
 * إذاعة البرنامج العام as a station the app's own player can hold.
 *
 * It is not in any directory and its stream URL is resolved when someone asks to listen (see
 * `NmaBroadcastSource` in :core:network), so this is the identity rather than the address: the id
 * the player and the bar recognise it by, and the artwork the notification and the lock screen draw.
 *
 * It is deliberately not a favourite and not a recent. The URL it was resolved to expires, so a
 * saved copy would fail the next day; the way back to the broadcast is the screen, which resolves a
 * fresh one.
 */
object NmaBroadcast {

    const val STATION_ID = "nma-general-program"

    /** The broadcaster's own mark, the one its Dailymotion account publishes. */
    const val LOGO_URL = "https://s1.dmcdn.net/u/8k5KD1h8_1iehjgKE/x240"

    /** The station for a rendition that has just been resolved. */
    fun station(streamUrl: String, name: String, artworkUrl: String? = null): Station = Station(
        id = STATION_ID,
        name = name,
        streamUrl = streamUrl,
        countryCode = "EG",
        logoUrl = artworkUrl ?: LOGO_URL,
        codec = "AAC",
        bitrateKbps = 128,
    )
}
