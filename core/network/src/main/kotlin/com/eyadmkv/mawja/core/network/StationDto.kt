package com.eyadmkv.mawja.core.network

import com.eyadmkv.mawja.core.model.Station
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One station as Radio Browser returns it (docs/DATA_SOURCES.md). Only the fields we use are
 * mapped; the directory sends dozens more.
 */
@Serializable
data class StationDto(
    @SerialName("stationuuid") val uuid: String,
    @SerialName("name") val name: String,
    @SerialName("url_resolved") val urlResolved: String = "",
    @SerialName("url") val url: String = "",
    @SerialName("countrycode") val countryCode: String = "",
    @SerialName("favicon") val favicon: String = "",
    @SerialName("clickcount") val clickCount: Int = 0,
    @SerialName("codec") val codec: String = "",
    @SerialName("bitrate") val bitrate: Int = 0,
    @SerialName("state") val state: String = "",
    /** Comma-separated tags, which is the closest the directory gets to a description. */
    @SerialName("tags") val tags: String = "",
    @SerialName("homepage") val homepage: String = "",
    /** When the directory last changed this station, used for the "recently added" order. */
    @SerialName("lastchangetime_iso8601") val lastChangeTime: String = "",
)

/**
 * A station we can actually play: the directory sometimes leaves `url_resolved` empty and only
 * fills `url`, and a station with neither is not worth showing.
 */
fun StationDto.toStationOrNull(): Station? {
    val stream = urlResolved.ifBlank { url }.trim()
    if (uuid.isBlank() || name.isBlank() || stream.isBlank()) return null
    return Station(
        id = uuid,
        name = name.trim(),
        streamUrl = stream,
        countryCode = countryCode.ifBlank { null },
        logoUrl = favicon.trim().takeIf { it.startsWith("http") },
        codec = codec.ifBlank { null },
        bitrateKbps = bitrate.takeIf { it > 0 },
        city = state.trim().ifBlank { null },
        description = tags.trim().ifBlank { null },
        homepage = homepage.trim().takeIf { it.startsWith("http") },
    )
}
