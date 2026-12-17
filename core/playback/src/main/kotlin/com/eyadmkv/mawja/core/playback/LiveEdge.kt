package com.eyadmkv.mawja.core.playback

/**
 * The rule for staying at the live edge.
 *
 * A live FM stream has no server-side timeshift, so the only way to hear the broadcast as it is
 * now is to open a fresh connection. Pausing, buffering or a dropped connection leaves playback
 * behind the broadcast, and that offset never shrinks on its own: ExoPlayer would happily carry
 * on from the buffered position. Past [TOLERANCE_MS] behind, we reconnect instead.
 *
 * Kept as a pure function so the rule is testable without a player.
 */
internal object LiveEdge {

    /** How far behind the live edge playback may fall before it is treated as stale. */
    const val TOLERANCE_MS = 3_000L

    /**
     * @param nowMs current elapsed time
     * @param leftLiveEdgeAtMs when playback last stopped being live, or null if it never left
     */
    fun isStale(nowMs: Long, leftLiveEdgeAtMs: Long?): Boolean =
        leftLiveEdgeAtMs != null && nowMs - leftLiveEdgeAtMs > TOLERANCE_MS
}
