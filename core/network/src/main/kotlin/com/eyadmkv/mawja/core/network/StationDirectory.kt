package com.eyadmkv.mawja.core.network

/**
 * What the app needs from the station directory, as an interface so the repository can be tested
 * without a server and so M6's custom-URL stations can join the same source later.
 */
interface StationDirectory {
    suspend fun stationsInCountry(countryCode: String, limit: Int = 100): List<StationDto>
    suspend fun search(query: String, limit: Int = 50, countryCode: String? = null): List<StationDto>
    suspend fun stationByUuid(uuid: String): List<StationDto>

    suspend fun reportPlay(stationUuid: String)
}
