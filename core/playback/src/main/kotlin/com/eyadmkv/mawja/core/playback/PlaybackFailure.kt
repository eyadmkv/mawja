package com.eyadmkv.mawja.core.playback

import androidx.media3.common.PlaybackException
import com.eyadmkv.mawja.core.model.PlaybackFailureKind

/**
 * What a player error means, in the three states the app can say out loud.
 *
 * The player reports a code, not a sentence, and the codes that matter here fall into two groups:
 * the ones where nothing answered, and the ones where something answered and refused or could not
 * be decoded. A 404 is in the second group: the host answered, and the stream that was asked for is
 * not there.
 *
 * `ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED` is the one that mattered on the phone: a station whose
 * stream is plain http was refused by the platform before a byte was read, and the app called it
 * "did not respond".
 */
fun playbackFailureKind(errorCode: Int): PlaybackFailureKind = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_TIMEOUT,
    -> PlaybackFailureKind.Unreachable

    PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED,
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
    PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    -> PlaybackFailureKind.Blocked

    else -> PlaybackFailureKind.Unknown
}
