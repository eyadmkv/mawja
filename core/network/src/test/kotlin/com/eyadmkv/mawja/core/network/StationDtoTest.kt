package com.eyadmkv.mawja.core.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StationDtoTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun parsesADirectoryStationAndDropsUnknownFields() {
        val payload = """
            [{"stationuuid":"abc","name":" Radio 9090 ","url":"http://example/stream",
              "url_resolved":"https://example/stream","countrycode":"EG","favicon":"https://example/icon.png",
              "clickcount":42,"codec":"MP3","bitrate":64,"tags":"music","votes":9}]
        """.trimIndent()

        val station = json.decodeFromString<List<StationDto>>(payload).single().toStationOrNull()

        assertEquals("abc", station?.id)
        assertEquals("Radio 9090", station?.name)
        assertEquals("https://example/stream", station?.streamUrl)
        assertEquals("EG", station?.countryCode)
        assertEquals("https://example/icon.png", station?.logoUrl)
    }

    @Test
    fun fallsBackToUrlWhenResolvedIsBlank() {
        val dto = StationDto(uuid = "x", name = "Station", urlResolved = "", url = "http://a/b")
        assertEquals("http://a/b", dto.toStationOrNull()?.streamUrl)
    }

    @Test
    fun dropsAStationWithNoStreamAtAll() {
        assertNull(StationDto(uuid = "x", name = "Station", urlResolved = "", url = " ").toStationOrNull())
    }

    @Test
    fun dropsAStationWithNoId() {
        assertNull(StationDto(uuid = "", name = "Station", urlResolved = "https://a").toStationOrNull())
    }

    @Test
    fun keepsAPlainHttpLogo() {
        // Plenty of stations publish their artwork over http, and the app already allows cleartext
        // for their streams, so dropping the logo only loses artwork.
        val dto = StationDto(uuid = "x", name = "S", urlResolved = "https://a", favicon = "http://insecure/icon.png")
        assertEquals("http://insecure/icon.png", dto.toStationOrNull()?.logoUrl)
    }

    @Test
    fun ignoresALogoThatIsNotAUrl() {
        val dto = StationDto(uuid = "x", name = "S", urlResolved = "https://a", favicon = "not a url")
        assertNull(dto.toStationOrNull()?.logoUrl)
    }
}
