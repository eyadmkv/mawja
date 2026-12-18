package com.eyadmkv.mawja.core.model

/**
 * The National Media Authority's stations, which no directory carries.
 *
 * The broadcaster publishes each of them as a Dailymotion live video, so a station here is an
 * identity and a page rather than a stream: [Station.streamUrl] is the broadcaster's own page, which
 * is what a share sends and what to open when the app cannot reach the audio. The audio itself is
 * resolved when the station is played (see `BroadcastSource` in :core:network), because the URL that
 * comes back is signed and expires, and nothing may keep a copy of it.
 *
 * Everywhere else these are ordinary stations: they sit in the country's list, they can be saved,
 * they show in the bar and Now Playing is their screen. They carry no codec or bitrate because the
 * station table has no columns for those and no station keeps them: a row that showed them would be
 * the only row in the app that did.
 */
object BroadcastStations {

    /** The country whose list carries them. */
    const val COUNTRY = "EG"

    /** One broadcaster station and the live video behind it. */
    data class Entry(val station: Station, val videoId: String)

    private val entries: List<Entry> = listOf(
        entry(
            id = "nma-general-program",
            name = "إذاعة البرنامج العام",
            videoId = "x8n6dt3",
            page = 10,
            artwork = "https://s1.dmcdn.net/v/V9o9d1h7kWHjtuGlJ/x480",
        ),
        entry(
            id = "nma-culture-and-drama",
            name = "إذاعة البرنامج الثقافى ودراما إف إم",
            videoId = "x8n6eci",
            page = 12,
            artwork = "https://s2.dmcdn.net/v/V9oKY1h7kaXH0S8kV/x480",
        ),
        entry(
            id = "nma-middle-east",
            name = "إذاعة الشرق الاوسط",
            videoId = "x8n6drt",
            page = 16,
            artwork = "https://s2.dmcdn.net/v/V9o8v1h8bkNKgJW4E/x480",
        ),
        entry(
            id = "nma-voice-of-arabs",
            name = "إذاعة صوت العرب",
            videoId = "x8n6dqq",
            page = 9,
            artwork = "https://s2.dmcdn.net/v/V9o8I1h73aIwox1KW/x480",
        ),
    )

    /** The stations themselves, in the order they sit at the top of the country's list. */
    fun stations(): List<Station> = entries.map(Entry::station)

    fun station(id: String): Station? = entries.firstOrNull { it.station.id == id }?.station

    /** The live video to resolve, or null when [id] is an ordinary directory station. */
    fun videoId(id: String?): String? = entries.firstOrNull { it.station.id == id }?.videoId

    fun isBroadcast(id: String?): Boolean = videoId(id) != null

    private fun entry(
        id: String,
        name: String,
        videoId: String,
        page: Int,
        artwork: String,
    ): Entry = Entry(
        station = Station(
            id = id,
            name = name,
            streamUrl = "https://www.maspero.eg/stream/$page",
            countryCode = COUNTRY,
            logoUrl = artwork,
        ),
        videoId = videoId,
    )
}
