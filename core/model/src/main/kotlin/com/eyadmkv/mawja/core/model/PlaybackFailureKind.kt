package com.eyadmkv.mawja.core.model

/**
 * Why something did not play, in the states a listener can tell apart and act on differently.
 *
 * One message for all of them is the bug this replaces: a station that is off air, a stream that
 * cannot be reached and a stream the device will not open are three different facts, and only one
 * of them is worth retrying.
 */
enum class PlaybackFailureKind {
    /** The broadcaster says the station is not broadcasting at the moment. Retrying cannot help. */
    OffAir,

    /** Nothing answered: no connection, a timeout, or a host that is not there. */
    Unreachable,

    /** Something answered and refused, or the stream is not something this device can play. */
    Blocked,

    /** A failure the app cannot name. The generic retry line stands in for this one. */
    Unknown,
}
