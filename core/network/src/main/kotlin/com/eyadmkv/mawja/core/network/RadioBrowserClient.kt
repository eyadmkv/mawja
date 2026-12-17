package com.eyadmkv.mawja.core.network

import com.eyadmkv.mawja.core.model.StationOrder
import java.io.IOException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Talks to Radio Browser: rotates servers on failure, identifies the app as the directory asks,
 * and reports a play when a stream starts.
 */
class RadioBrowserClient(
    userAgent: String,
    private val servers: RadioBrowserServers = RadioBrowserServers(),
    private val api: RadioBrowserApi = buildApi(servers, userAgent),
) : StationDirectory {

    override suspend fun stationsInCountry(countryCode: String, limit: Int): List<StationDto> =
        withRotation { api.stationsByCountry(countryCode = countryCode, limit = limit) }

    override suspend fun search(query: String, limit: Int, countryCode: String?): List<StationDto> =
        withRotation {
            api.searchStations(
                name = query.ifBlank { null },
                countryCode = countryCode,
                limit = limit,
            )
        }

    override suspend fun discover(
        tag: String?,
        language: String?,
        countryCode: String?,
        order: StationOrder,
        limit: Int,
    ): List<StationDto> = withRotation {
        api.searchStations(
            tag = tag?.ifBlank { null },
            language = language?.ifBlank { null },
            countryCode = countryCode?.ifBlank { null },
            order = order.apiValue,
            reverse = order.descending,
            limit = limit,
        )
    }

    /** Best effort: the directory being unreachable must never stop playback. */
    override suspend fun stationByUuid(uuid: String): List<StationDto> =
        withRotation { api.stationByUuid(uuid) }

    override suspend fun reportPlay(stationUuid: String) {
        runCatching { api.reportPlay(stationUuid) }
    }

    /**
     * One retry against the next mirror. A single rotate is enough: if the second mirror fails
     * too, the caller shows the offline state rather than hammering the directory.
     */
    private suspend fun <T> withRotation(call: suspend () -> T): T =
        try {
            call()
        } catch (first: IOException) {
            servers.rotate()
            try {
                call()
            } catch (second: IOException) {
                throw second
            }
        }

    companion object {

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        private fun buildApi(servers: RadioBrowserServers, userAgent: String): RadioBrowserApi {
            val client = OkHttpClient.Builder()
                .addInterceptor(ServerRotationInterceptor(servers))
                .addInterceptor(UserAgentInterceptor(userAgent))
                .build()

            return Retrofit.Builder()
                .baseUrl(RadioBrowserServers.FALLBACK_SERVER + "/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(RadioBrowserApi::class.java)
        }
    }
}

/** Points every request at whichever mirror is current. */
internal class ServerRotationInterceptor(
    private val servers: RadioBrowserServers,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val mirror = servers.current().toHttpUrl()
        val url = chain.request().url.newBuilder()
            .scheme(mirror.scheme)
            .host(mirror.host)
            .port(mirror.port)
            .build()
        return chain.proceed(chain.request().newBuilder().url(url).build())
    }
}

/** The directory asks clients to identify themselves. */
internal class UserAgentInterceptor(private val userAgent: String) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain.request().newBuilder()
                .header("User-Agent", userAgent)
                .build()
        )
}
