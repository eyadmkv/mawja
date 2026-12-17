package com.eyadmkv.mawja.core.network

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** The Radio Browser endpoints from docs/DATA_SOURCES.md. */
interface RadioBrowserApi {

    @GET("json/stations/bycountrycodeexact/{countryCode}")
    suspend fun stationsByCountry(
        @Path("countryCode") countryCode: String,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 100,
    ): List<StationDto>

    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("name") name: String? = null,
        @Query("tag") tag: String? = null,
        @Query("language") language: String? = null,
        @Query("countrycode") countryCode: String? = null,
        @Query("order") order: String? = null,
        @Query("reverse") reverse: Boolean? = null,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 50,
    ): List<StationDto>

    @GET("json/stations/byuuid")
    suspend fun stationByUuid(@Query("uuids") uuid: String): List<StationDto>

    /** Radio Browser asks to be told when a station starts playing. */
    @GET("json/url/{stationUuid}")
    suspend fun reportPlay(@Path("stationUuid") stationUuid: String)
}
