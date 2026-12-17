package com.eyadmkv.mawja.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FlagEmojiTest {

    @Test
    fun buildsTheRegionalIndicatorPairForEgypt() {
        assertEquals("\uD83C\uDDEA\uD83C\uDDEC", flagEmoji("EG"))
    }

    @Test
    fun isCaseInsensitive() {
        assertEquals(flagEmoji("EG"), flagEmoji("eg"))
    }

    @Test
    fun refusesAnythingThatIsNotATwoLetterCode() {
        assertEquals("", flagEmoji(""))
        assertEquals("", flagEmoji("E"))
        assertEquals("", flagEmoji("EGY"))
        assertEquals("", flagEmoji("E1"))
    }
}
