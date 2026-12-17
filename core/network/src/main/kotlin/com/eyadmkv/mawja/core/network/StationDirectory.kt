package com.eyadmkv.mawja.core.network

import com.eyadmkv.mawja.core.model.StationOrder

/**
 * What the app needs from the station directory, as an interface so the repository can be tested
 * without a server and so M6's custom-URL stations can join the same source later.
 */
interface StationDirectory {
    suspend fun stationsInCountry(countryCode: String, limit: Int = 100): List<StationDto>
    suspend fun search(query: String, limit: Int = 50, countryCode: String? = null): List<StationDto>

    /**
     * Everything Explore asks for: a filter per dimension, and the order it is shown in. Every
     * argument is optional, so the screen can start from the widest question and narrow it.
     */
    suspend fun discover(
        tag: String? = null,
        language: String? = null,
        countryCode: String? = null,
        order: StationOrder = StationOrder.Popular,
        limit: Int = 100,
    ): List<StationDto>
    suspend fun stationByUuid(uuid: String): List<StationDto>

    suspend fun reportPlay(stationUuid: String)
}
