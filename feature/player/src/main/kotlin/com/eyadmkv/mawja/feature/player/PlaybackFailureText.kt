package com.eyadmkv.mawja.feature.player

import androidx.annotation.StringRes
import com.eyadmkv.mawja.core.model.PlaybackFailureKind

/**
 * What the app says about a failure, one line per cause.
 *
 * The bar, the radio player's meta line and the broadcaster's dialog all read this, so the same
 * failure is never described two ways in two places. Every string but the last takes the station's
 * name as its argument.
 */
@StringRes
fun playbackFailureMessage(kind: PlaybackFailureKind): Int = when (kind) {
    PlaybackFailureKind.OffAir -> R.string.player_failure_off_air
    PlaybackFailureKind.Unreachable -> R.string.player_failure_unreachable
    PlaybackFailureKind.Blocked -> R.string.player_failure_blocked
    PlaybackFailureKind.Unknown -> R.string.player_failed
}
