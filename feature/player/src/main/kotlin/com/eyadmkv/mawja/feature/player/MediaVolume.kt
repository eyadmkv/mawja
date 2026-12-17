package com.eyadmkv.mawja.feature.player

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * The device's media volume, the same one the volume keys move.
 *
 * There is no per-app volume on Android: an in-app slider that wrote the player's own volume would
 * disagree with the keys, and whichever moved last would win. So this reads and writes
 * [AudioManager.STREAM_MUSIC] and follows the keys by watching the volume setting, which is what
 * keeps the slider honest while he uses the hardware buttons.
 */
class MediaVolumeState internal constructor(
    val level: Int,
    val max: Int,
    val set: (Int) -> Unit,
) {
    /** Zero on the media stream is mute; the slider shows it rather than hiding it. */
    val muted: Boolean get() = level == 0
}

@Composable
fun rememberMediaVolume(): MediaVolumeState {
    val context = LocalContext.current
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var level by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    val max = remember(audio) { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }

    DisposableEffect(audio) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: android.net.Uri?) {
                // Only the media stream's own row matters; everything else in the settings table is
                // somebody else's business.
                if (uri == null || uri.lastPathSegment?.contains("volume_music") == true) {
                    level = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                }
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            observer,
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    return remember(level, max) {
        MediaVolumeState(
            level = level,
            max = max,
            set = { target ->
                audio.setStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    target.coerceIn(0, max),
                    0,
                )
                level = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            },
        )
    }
}
