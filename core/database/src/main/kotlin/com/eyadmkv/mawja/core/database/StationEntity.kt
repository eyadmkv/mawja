package com.eyadmkv.mawja.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.eyadmkv.mawja.core.model.Station

/**
 * A station in the local cache. Room is the source of truth for what a screen shows
 * (docs/ARCHITECTURE.md), so the network fills this and the UI reads it.
 *
 * [cachedCountry] is the country query that produced the row, so a refresh of one country can be
 * replaced without touching another's.
 */
@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val countryCode: String?,
    val logoUrl: String?,
    val clickCount: Int,
    val cachedCountry: String?,
    val city: String?,
    /** True for a station the user typed in, which no refresh may delete. */
    val isCustom: Boolean = false,
    val codec: String? = null,
    val bitrate: Int? = null,
    /** The station's own tags, as the directory publishes them; null when it has none. */
    val description: String? = null,
    val homepage: String? = null,
)

fun StationEntity.toStation(): Station = Station(
    id = id,
    name = name,
    streamUrl = streamUrl,
    countryCode = countryCode,
    logoUrl = logoUrl,
    city = city,
    isCustom = isCustom,
    codec = codec,
    bitrateKbps = bitrate,
    description = description,
    homepage = homepage,
)

fun Station.toEntity(cachedCountry: String?): StationEntity = StationEntity(
    id = id,
    name = name,
    streamUrl = streamUrl,
    countryCode = countryCode,
    logoUrl = logoUrl,
    clickCount = 0,
    cachedCountry = cachedCountry,
    city = city,
    isCustom = isCustom,
    codec = codec,
    bitrate = bitrateKbps,
    description = description,
    homepage = homepage,
)
