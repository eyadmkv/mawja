package com.eyadmkv.mawja.core.network

import com.eyadmkv.mawja.core.podcast.HttpFailure
import com.eyadmkv.mawja.core.podcast.HttpSource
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
) : HttpSource {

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
}
