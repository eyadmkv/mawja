package com.eyadmkv.mawja.core.ui.component

import com.eyadmkv.mawja.core.model.Station

/**
 * The second line of a station row: what the directory actually told us, and nothing else.
 *
 * One helper for every list, because the same row must not say three different things on three
 * screens. Codec, bitrate and country come first; [withCity] appends the city, which is how Search
 * tells two stations with the same name apart. A station with none of it has an empty line rather
 * than an invented one.
 */
fun stationMeta(station: Station, withCity: Boolean = false): String = buildList {
    station.codec?.let { add(it.uppercase()) }
    station.bitrateKbps?.let { add("$it kbps") }
    station.countryCode?.let { add(it) }
    if (withCity) station.city?.takeIf { it.isNotBlank() }?.let { add(it) }
}.joinToString(" \u00B7 ")
