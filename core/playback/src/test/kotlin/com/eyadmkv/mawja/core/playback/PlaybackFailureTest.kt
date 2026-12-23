package com.eyadmkv.mawja.core.playback

import androidx.media3.common.PlaybackException
import com.eyadmkv.mawja.core.model.PlaybackFailureKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The three causes must not share one message: a station that is off air, a stream nothing answered
 * for, and a stream that was refused or cannot be decoded are told apart here, before the app says
 * anything to the listener.
 */
class PlaybackFailureTest {

    @Test
    fun `a connection that never opened is unreachable`() {
        assertEquals(
            PlaybackFailureKind.Unreachable,
            playbackFailureKind(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED),
        )
        assertEquals(
            PlaybackFailureKind.Unreachable,
            playbackFailureKind(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT),
        )
    }

    @Test
    fun `a stream the platform refused is blocked`() {
        // The case on the phone: a station on plain http, refused before a byte was read.
        assertEquals(
            PlaybackFailureKind.Blocked,
            playbackFailureKind(PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED),
        )
        assertEquals(
            PlaybackFailureKind.Blocked,
            playbackFailureKind(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS),
        )
    }

    @Test
    fun `a stream the device cannot decode is blocked`() {
        assertEquals(
            PlaybackFailureKind.Blocked,
            playbackFailureKind(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED),
        )
        assertEquals(
            PlaybackFailureKind.Blocked,
            playbackFailureKind(PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED),
        )
    }

    @Test
    fun `the three causes are three different answers`() {
        val unreachable = playbackFailureKind(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        val blocked = playbackFailureKind(PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED)
        assertNotEquals(unreachable, blocked)
        assertNotEquals(unreachable, PlaybackFailureKind.OffAir)
        assertNotEquals(blocked, PlaybackFailureKind.OffAir)
    }

    @Test
    fun `a code the app cannot name stays unknown rather than being guessed`() {
        assertEquals(PlaybackFailureKind.Unknown, playbackFailureKind(PlaybackException.ERROR_CODE_UNSPECIFIED))
    }
}
