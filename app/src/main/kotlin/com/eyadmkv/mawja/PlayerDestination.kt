package com.eyadmkv.mawja

import com.eyadmkv.mawja.core.model.PlaybackFailureKind
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.network.BroadcastUnavailable

/**
 * What is playing: a station or a podcast episode.
 *
 * The two have different players, and the kind travels with the item rather than being read later
 * from whatever screen or session happens to be around. Playing an episode leaves the episode
 * session behind, and a station played after it must not inherit that session's player.
 */
enum class PlayingKind { Station, Episode }

/** The one thing playing, and what it is. */
data class PlayingItem(val station: Station, val kind: PlayingKind)

/** Which player a tap opens. */
enum class PlayerDestination { None, Radio, Episode }

/**
 * The player for what is playing, derived from the item and nothing else.
 *
 * The mini player's tap, the Now Playing route and every failure surface read this one function, so
 * none of them can disagree with the session or with each other. It is deliberately not a question
 * about the screen: which screen the user is on says nothing about what is playing.
 */
fun playerDestination(item: PlayingItem?): PlayerDestination = when (item?.kind) {
    PlayingKind.Station -> PlayerDestination.Radio
    PlayingKind.Episode -> PlayerDestination.Episode
    null -> PlayerDestination.None
}

/**
 * A station that could not be played, and why.
 *
 * Off air is not a failure to retry: the stream is not there to reach, and the dialog says so
 * instead of asking the listener to try a station that has nothing to send.
 */
data class BroadcastFailure(
    val station: Station,
    val kind: PlaybackFailureKind = PlaybackFailureKind.Unreachable,
)

/**
 * The cause behind a broadcaster's station that would not resolve.
 *
 * The resolver either finds the broadcaster saying it is off air, or it reads the configuration and
 * cannot get a playable rendition out of it - which is a stream that was refused or is not
 * something the player can open. Anything else never reached the broadcaster at all.
 */
fun broadcastFailureKind(failure: Throwable?): PlaybackFailureKind = when {
    failure is BroadcastUnavailable && failure.offAir -> PlaybackFailureKind.OffAir
    failure is BroadcastUnavailable -> PlaybackFailureKind.Blocked
    else -> PlaybackFailureKind.Unreachable
}
