package com.eyadmkv.mawja.widget

import java.util.concurrent.FutureTask
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eyadmkv.mawja.core.playback.PlaybackService
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * What the widget shows, read from the playback service rather than kept anywhere.
 *
 * The widget owns no state of its own: it connects a [MediaController] to the same
 * [PlaybackService] the app talks to, reads what is playing, and lets go. That is what makes it
 * survive a reboot and a process death — there is no copy to go stale, because the service is the
 * only thing that knows.
 */
data class NowPlaying(
    val title: String,
    val station: String?,
    val artworkUri: String?,
    val playing: Boolean,
) {
    companion object {
        val Nothing = NowPlaying(title = "", station = null, artworkUri = null, playing = false)

        fun of(metadata: MediaMetadata, playing: Boolean): NowPlaying = NowPlaying(
            title = metadata.title?.toString().orEmpty(),
            station = (metadata.artist ?: metadata.albumTitle)?.toString(),
            artworkUri = metadata.artworkUri?.toString(),
            playing = playing,
        )
    }

    val hasSomething: Boolean get() = title.isNotBlank()
}

/**
 * A controller for the playback session, or null if the service does not answer in time.
 *
 * Blocking on purpose: this only ever runs off the main thread, from a widget update that has a
 * couple of seconds to draw something, and a widget that never appears is worse than one that
 * appears without artwork.
 */
fun connectController(context: Context, timeoutMs: Long = 2_500L): MediaController? {
    val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
    val future = MediaController.Builder(context.applicationContext, token).buildAsync()
    return try {
        future.get(timeoutMs, TimeUnit.MILLISECONDS)
    } catch (error: Exception) {
        MediaController.releaseFuture(future)
        null
    }
}

/** The current state, or [NowPlaying.Nothing] when nothing has been played yet. */
fun MediaController.nowPlaying(): NowPlaying {
    val metadata = mediaMetadata
    val playing = isPlaying || playbackState == Player.STATE_BUFFERING
    return if (metadata.title.isNullOrBlank()) NowPlaying.Nothing else NowPlaying.of(metadata, playing)
}

/**
 * The artwork as a bitmap, or null when there is none or it cannot be had in time.
 *
 * A widget cannot wait: the system gives an update a few seconds and then draws whatever it has.
 * So the fetch is short, and a failure is simply the app's own mark, never a blank space that
 * shifts the text beside it.
 */
fun loadArtwork(uri: String?, maxSizePx: Int): Bitmap? {
    if (uri.isNullOrBlank()) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).inputStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSizePx * 2) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        open(uri).inputStream.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
}

private fun open(uri: String): HttpURLConnection = (URL(uri).openConnection() as HttpURLConnection).apply {
    connectTimeout = TimeUnit.SECONDS.toMillis(4).toInt()
    readTimeout = TimeUnit.SECONDS.toMillis(4).toInt()
    instanceFollowRedirects = true
}

/** A MediaController only accepts calls on its application thread, which is the main one here. */
fun <T> onMain(context: Context, block: () -> T): T {
    val task = FutureTask(block)
    context.mainExecutor.execute(task)
    return task.get()
}
