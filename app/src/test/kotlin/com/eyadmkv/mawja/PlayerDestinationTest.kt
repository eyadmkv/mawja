package com.eyadmkv.mawja

import com.eyadmkv.mawja.core.model.Station
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The destination rule: what is playing decides which player a tap opens, and nothing else does.
 */
class PlayerDestinationTest {

    private val station = Station(
        id = "nma-voice-of-arabs",
        name = "إذاعة صوت العرب",
        streamUrl = "https://www.maspero.eg/stream/9",
    )

    private val episode = Station(
        id = "episode-1",
        name = "حلقة",
        streamUrl = "https://example.net/episode.mp3",
    )

    @Test
    fun `a station playing opens the radio player`() {
        assertEquals(
            PlayerDestination.Radio,
            playerDestination(PlayingItem(station, PlayingKind.Station)),
        )
    }

    @Test
    fun `an episode playing opens the episode player`() {
        assertEquals(
            PlayerDestination.Episode,
            playerDestination(PlayingItem(episode, PlayingKind.Episode)),
        )
    }

    @Test
    fun `nothing playing opens nothing`() {
        assertEquals(PlayerDestination.None, playerDestination(null))
    }

    @Test
    fun `a station played after an episode still opens the radio player`() {
        // The case he hit: play a podcast, then a station. The episode that played before must not
        // decide where the station goes.
        val episodeFirst = PlayingItem(episode, PlayingKind.Episode)
        val stationAfter = PlayingItem(station, PlayingKind.Station)
        assertEquals(PlayerDestination.Episode, playerDestination(episodeFirst))
        assertEquals(PlayerDestination.Radio, playerDestination(stationAfter))
    }
}
