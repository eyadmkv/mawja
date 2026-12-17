package com.eyadmkv.mawja.core.ui.component

import com.eyadmkv.mawja.core.model.Station

/**
 * The second line of a station row: what the directory actually told us, and nothing else.
 * A station with no codec, bitrate or country simply has a shorter line.
 */
fun stationMeta(station: Station): String = buildList {
    station.codec?.let { add(it.uppercase()) }
    station.bitrateKbps?.let { add("$it kbps") }
    station.countryCode?.let { add(it) }
}.joinToString(" \u00B7 ")
