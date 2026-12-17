package com.eyadmkv.mawja.feature.favorites

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteReorderTest {

    @Test
    fun `a small wobble keeps the row where it was`() {
        assertEquals(2, dragTarget(index = 2, rowHeights = 0.4f, lastIndex = 5))
        assertEquals(2, dragTarget(index = 2, rowHeights = -0.4f, lastIndex = 5))
    }

    @Test
    fun `a drag of two rows moves it two places`() {
        assertEquals(4, dragTarget(index = 2, rowHeights = 2.4f, lastIndex = 5))
    }

    @Test
    fun `a drag past the ends stops at the ends`() {
        assertEquals(0, dragTarget(index = 2, rowHeights = -9f, lastIndex = 5))
        assertEquals(5, dragTarget(index = 2, rowHeights = 9f, lastIndex = 5))
    }

    @Test
    fun `a list of one row has nowhere to go`() {
        assertEquals(0, dragTarget(index = 0, rowHeights = 3f, lastIndex = 0))
    }
}
