package com.eyadmkv.mawja.core.playback

/**
 * A custom session command, because no Player command means "pause later". The end time travels
 * back in the session extras, so a new Activity can pick the countdown up.
 */
object SleepCommand {
    const val ACTION = "com.eyadmkv.mawja.SLEEP"
    const val ENDS_AT = "endsAt"
    const val FADE_MS = 10_000L
}
