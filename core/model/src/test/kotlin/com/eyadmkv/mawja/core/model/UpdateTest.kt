package com.eyadmkv.mawja.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {

    @Test
    fun `a tag with a v is the same version as without one`() {
        assertFalse(Update.isNewer("v0.4.0", "0.4.0"))
        assertTrue(Update.isNewer("v0.4.1", "0.4.0"))
    }

    @Test
    fun `a lower latest is never offered, which is the 0_1_0 regression`() {
        // releases/latest currently resolves to 0.1.0 while the app is 0.4.0.
        assertFalse(Update.isNewer("0.1.0", "0.4.0"))
        assertFalse(Update.shouldPrompt("0.4.0", "0.1.0", lastPromptedOn = null, today = "2026-12-18"))
    }

    @Test
    fun `a newer latest is offered once a day and no more`() {
        assertTrue(Update.shouldPrompt("0.4.0", "0.5.0", lastPromptedOn = null, today = "2026-12-18"))
        assertFalse(Update.shouldPrompt("0.4.0", "0.5.0", lastPromptedOn = "2026-12-18", today = "2026-12-18"))
        assertTrue(Update.shouldPrompt("0.4.0", "0.5.0", lastPromptedOn = "2026-12-17", today = "2026-12-18"))
    }

    @Test
    fun `nonsense versions fail open rather than prompting`() {
        assertFalse(Update.isNewer(null, "0.4.0"))
        assertFalse(Update.isNewer("", "0.4.0"))
        assertFalse(Update.isNewer("nightly", "0.4.0"))
        assertFalse(Update.isNewer("0.5.0", "not a version"))
    }

    @Test
    fun `only an apk asset counts`() {
        assertTrue(Update.isInstallableAsset("mawja-0.4.0-signed.apk"))
        assertTrue(Update.isInstallableAsset("MAWJA.APK"))
        assertFalse(Update.isInstallableAsset("mapping.txt"))
        assertFalse(Update.isInstallableAsset(null))
    }

    @Test
    fun `a shorter version is compared as if padded with zeros`() {
        assertTrue(Update.isNewer("0.5", "0.4.9"))
        assertFalse(Update.isNewer("0.4", "0.4.0"))
    }

    @Test
    fun `the apk this app publishes wins over any other apk in the release`() {
        val picked = Update.apkToInstall(
            listOf(
                Update.Asset("some-other-tool.apk", 9_000_000, "https://example/other"),
                Update.Asset("mawja-1.0.7.apk", 7_228_185, "https://example/mawja"),
            ),
        )

        assertEquals("mawja-1.0.7.apk", picked?.name)
    }

    @Test
    fun `without one of ours the largest apk is the fallback, not the first`() {
        val picked = Update.apkToInstall(
            listOf(
                Update.Asset("small.apk", 10, "https://example/small"),
                Update.Asset("big.apk", 20, "https://example/big"),
                Update.Asset("mapping.txt", 99, "https://example/mapping"),
            ),
        )

        assertEquals("big.apk", picked?.name)
    }

    @Test
    fun `a release with nothing installable offers nothing`() {
        assertNull(Update.apkToInstall(emptyList()))
        assertNull(Update.apkToInstall(listOf(Update.Asset("mapping.txt", 1, "https://example/mapping"))))
        // Named like ours but not an APK at all: the suffix rule still has to hold.
        assertNull(Update.apkToInstall(listOf(Update.Asset("mawja-1.0.7.apk.sha256", 1, "https://example/sum"))))
    }
}
