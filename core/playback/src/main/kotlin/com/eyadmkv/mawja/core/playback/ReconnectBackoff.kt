package com.eyadmkv.mawja.core.playback

/** How long to wait before each reconnection attempt, so a dead stream is not hammered. */
object ReconnectBackoff {
    const val MAX_ATTEMPTS = 5
    private const val CAP_MS = 8_000L

    /** The wait before [attempt], counted from 1, or null once the attempts are spent. */
    fun delayMs(attempt: Int): Long? =
        if (attempt in 1..MAX_ATTEMPTS) minOf(1_000L shl (attempt - 1), CAP_MS) else null
}
