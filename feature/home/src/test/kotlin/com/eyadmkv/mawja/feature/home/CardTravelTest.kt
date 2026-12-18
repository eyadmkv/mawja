package com.eyadmkv.mawja.feature.home

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The card travels with the space it reserved. These are the four states that matter, including the
 * one that shipped broken: at rest the travel must be zero even when the list reports a first item
 * offset of zero, which is what translated the card off the screen in 1.0.3.
 */
class CardTravelTest {

    @Test
    fun `at rest the card has not travelled`() {
        // The list reports the same offset it reports when at rest, so nothing has scrolled.
        assertEquals(0f, cardTravel(restFirstOffsetPx = 0, firstOffsetPx = 0, cardHeightPx = 336f), 0.01f)
        assertEquals(0f, cardTravel(restFirstOffsetPx = 264, firstOffsetPx = 264, cardHeightPx = 336f), 0.01f)
    }

    @Test
    fun `the regression - a zero rest offset must not translate the whole card away`() {
        // 1.0.3 computed padding minus offset here, which gave the card's full height at rest.
        assertEquals(0f, cardTravel(restFirstOffsetPx = 0, firstOffsetPx = 0, cardHeightPx = 336f), 0.01f)
    }

    @Test
    fun `part way through a scroll the card follows the list one to one`() {
        assertEquals(40f, cardTravel(restFirstOffsetPx = 264, firstOffsetPx = 224, cardHeightPx = 336f), 0.01f)
        assertEquals(120f, cardTravel(restFirstOffsetPx = 0, firstOffsetPx = -120, cardHeightPx = 336f), 0.01f)
    }

    @Test
    fun `past its own height the card is gone and stays gone`() {
        assertEquals(336f, cardTravel(restFirstOffsetPx = 264, firstOffsetPx = -2000, cardHeightPx = 336f), 0.01f)
    }

    @Test
    fun `a card that has not been measured yet does not move`() {
        assertEquals(0f, cardTravel(restFirstOffsetPx = 264, firstOffsetPx = 264, cardHeightPx = 0f), 0.01f)
    }
}
