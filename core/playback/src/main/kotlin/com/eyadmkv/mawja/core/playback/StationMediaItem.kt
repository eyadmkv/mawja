package com.eyadmkv.mawja.core.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.eyadmkv.mawja.core.model.Station

/**
 * A station as the player sees it. The title and artist are what the media notification and the
 * lock screen show, so they are set here rather than left to the stream's ICY tags.
 */
fun Station.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(streamUrl)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(name)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
    )
    .build()
