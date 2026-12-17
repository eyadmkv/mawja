package com.eyadmkv.mawja.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rule, without a phone: the setting wins, and a metered connection blocks only when the setting
 * is off.
 */
class DownloadPolicyTest {

    @Test
    fun wifiAlwaysAllows() {
        assertTrue(DownloadPolicy.allows(overMobileData = false, metered = false))
        assertTrue(DownloadPolicy.allows(overMobileData = true, metered = false))
    }

    @Test
    fun meteredBlocksUnlessTheUserAllowedIt() {
        assertFalse(DownloadPolicy.allows(overMobileData = false, metered = true))
        assertTrue(DownloadPolicy.allows(overMobileData = true, metered = true))
    }
}
