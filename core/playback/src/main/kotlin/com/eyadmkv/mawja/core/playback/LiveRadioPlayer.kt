package com.eyadmkv.mawja.core.playback

import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player

/**
 * Presents the player as what a radio stream actually is: live, with no duration and nothing to
 * seek.
 *
 * Media3 builds the media notification, the lock screen controls and every controller's
 * available commands out of these answers, so this wrapper is where the 00:00 scrubber goes away
 * and the "live" state comes from. It is a wrapper rather than a set of UI tweaks because the
 * scrubber is drawn from the player's own state; hiding it in the notification would leave the
 * lock screen and any future controller still offering a seek that cannot work.
 *
 * When podcasts arrive (M7) they are not live, and this wrapper will need to answer per item
 * rather than per player.
 */
internal class LiveRadioPlayer(player: Player) : ForwardingPlayer(player) {

    override fun isCurrentMediaItemLive(): Boolean = currentMediaItem != null

    override fun isCurrentMediaItemDynamic(): Boolean = currentMediaItem != null

    override fun isCurrentMediaItemSeekable(): Boolean = false

    override fun getDuration(): Long = C.TIME_UNSET

    override fun getAvailableCommands(): Player.Commands =
        super.getAvailableCommands()
            .buildUpon()
            .removeAll(
                Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_SEEK_BACK,
                Player.COMMAND_SEEK_FORWARD,
                Player.COMMAND_SET_SPEED_AND_PITCH,
            )
            .build()
}
