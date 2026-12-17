package com.eyadmkv.mawja.core.network

import com.eyadmkv.mawja.core.podcast.DownloadSource
import com.eyadmkv.mawja.core.podcast.HttpFailure
import com.eyadmkv.mawja.core.podcast.HttpSource
import java.io.File
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * The podcast module's HTTP, through the client the app already trusts.
 *
 * [HttpSource] is blocking on purpose: the podcast module has no coroutines dependency and its
 * tests are plain functions, so the caller owns the dispatcher. A status that is not 2xx becomes an
 * [HttpFailure] carrying the code, which is how Apple's 403 and 429 reach the caller as THROTTLED
 * rather than as an empty result.
 */
class OkHttpPodcastSource(
    private val userAgent: String,
    private val client: OkHttpClient = OkHttpClient(),
) : HttpSource, DownloadSource {

    override fun get(url: String): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw HttpFailure(response.code)
            return response.body.bytes()
        }
    }

    /**
     * Streams to the file it is given, in chunks, and reports progress as it goes. It writes to
     * whatever path it is handed, so the caller passes a `.part` name and renames on success: a
     * download that dies half way then cannot be mistaken for a finished one.
     */
    override fun download(url: String, target: File, onProgress: (written: Long, total: Long) -> Unit) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw HttpFailure(response.code)
            val body = response.body
            val total = body.contentLength()
            target.parentFile?.mkdirs()
            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    var written = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written, total)
                    }
                    output.flush()
                }
            }
        }
    }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024
    }
}
