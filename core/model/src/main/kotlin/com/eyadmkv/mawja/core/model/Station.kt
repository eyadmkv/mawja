package com.eyadmkv.mawja.core.model

/**
 * One playable radio station.
 *
 * [id] is the directory's stable identifier (Radio Browser's `stationuuid` once M2 lands);
 * [streamUrl] is what the player opens, and may be plain HTTP because many stations are.
 */
data class Station(
    val id: String,
    val name: String,
    val streamUrl: String,
    val countryCode: String? = null,
    val logoUrl: String? = null,
    /** "MP3", "AAC"… when the directory knows it. Shown as the second line of a row. */
    val codec: String? = null,
    val bitrateKbps: Int? = null,
    /** The directory's `state` field: the city or governorate, when it publishes one. */
    val city: String? = null,
    /**
     * What the station says it is, from the directory's own tags. This is not prose the app wrote:
     * it is the station's own words, joined, and it is null when the directory has none.
     */
    val description: String? = null,
    /** The station's own site, when the directory publishes one, so a listener can read more. */
    val homepage: String? = null,
    /**
     * Typed in by hand rather than fetched from the directory. A custom station is kept out of the
     * country cache, so refreshing a country never deletes it, and it behaves like any other
     * station everywhere else: it plays, it can be favourited, it shows in search.
     */
    val isCustom: Boolean = false,
)
