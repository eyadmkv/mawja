package com.eyadmkv.mawja

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rule that decides which node holds the shared artwork.
 *
 * This is the regression guard for the layout-time crash: the bar may own the artwork only on a
 * page that draws the bar. It is a pure function precisely so this can be asserted without a
 * device, a transition or a player.
 */
class ArtworkOwnerTest {

    @Test
    fun `the bar owns the artwork only where the bar is drawn`() {
        assertTrue(artworkOwnerIsBar(barOwnsArt = true, barShown = true))
    }

    @Test
    fun `a page that hides the bar never gives it the artwork`() {
        assertFalse(
            "the bar would hold a shared element on a page that has removed it",
            artworkOwnerIsBar(barOwnsArt = true, barShown = false),
        )
    }

    @Test
    fun `the card keeps the artwork while the bar is drawn but has not taken it`() {
        assertFalse(artworkOwnerIsBar(barOwnsArt = false, barShown = true))
    }
}
