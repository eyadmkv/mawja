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
)
