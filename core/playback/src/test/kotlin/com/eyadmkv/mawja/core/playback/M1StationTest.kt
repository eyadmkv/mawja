package com.eyadmkv.mawja.core.playback

import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The M1 station is hardcoded, so a typo in the URL would only show up as silence on a phone.
 * These assertions catch the cheap mistakes: wrong scheme, no host, an empty name.
 */
class M1StationTest {

    @Test
    fun streamUrlIsAWellFormedHttpsUrl() {
        val uri = URI(M1Station.streamUrl)

        assertEquals("https", uri.scheme)
        assertTrue("host is missing", uri.host.isNullOrBlank().not())
        assertTrue("path is missing", uri.path.isNullOrBlank().not())
    }

    @Test
    fun stationIsIdentifiableAndNamed() {
        assertTrue(M1Station.id.isNotBlank())
        assertTrue(M1Station.name.isNotBlank())
        assertEquals("EG", M1Station.countryCode)
    }
}
