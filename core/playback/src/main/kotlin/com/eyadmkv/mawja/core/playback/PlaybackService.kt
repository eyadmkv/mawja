package com.eyadmkv.mawja.core.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession

/**
 * The playback service (docs/ARCHITECTURE.md).
 *
 * A [MediaLibraryService] rather than a plain [androidx.media3.session.MediaSessionService] so
 * the directory can be browsed through the same session in M2; the library half is empty for now.
 * The UI never touches the player: it talks to this service through a MediaController.
 */
class PlaybackService : MediaLibraryService() {

    private lateinit var player: ExoPlayer
    private lateinit var session: MediaLibraryService.MediaLibrarySession

    override fun onCreate() {
        super.onCreate()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        session = MediaLibraryService.MediaLibrarySession.Builder(
            this,
            player,
            LibraryCallback(),
        ).build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(NOTIFICATION_CHANNEL_ID)
                .setChannelName(R.string.playback_notification_channel_name)
                .build()
        )
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo,
    ): MediaLibraryService.MediaLibrarySession = session

    /** Swiping the app away stops playback; there is no sleep timer yet (M4). */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        session.release()
        player.release()
        super.onDestroy()
    }

    /** No browsing yet: M2 fills this in with the Radio Browser tree. */
    private class LibraryCallback : MediaLibraryService.MediaLibrarySession.Callback

    private companion object {
        const val NOTIFICATION_CHANNEL_ID = "mawja_playback"
    }
}
