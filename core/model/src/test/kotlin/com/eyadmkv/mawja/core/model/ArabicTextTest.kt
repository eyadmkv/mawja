package com.eyadmkv.mawja.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicTextTest {

    @Test
    fun foldsTheAlefVariantsTogether() {
        assertEquals(ArabicText.normalize("أحمد"), ArabicText.normalize("احمد"))
        assertEquals(ArabicText.normalize("إذاعة"), ArabicText.normalize("اذاعة"))
        assertEquals(ArabicText.normalize("آية"), ArabicText.normalize("ايه"))
    }

    @Test
    fun foldsAlefMaksuraAndTaaMarbuta() {
        assertEquals(ArabicText.normalize("مصطفى"), ArabicText.normalize("مصطفي"))
        assertEquals(ArabicText.normalize("إذاعة"), ArabicText.normalize("اذاعه"))
    }

    @Test
    fun dropsDiacriticsAndTatweel() {
        assertEquals("القران", ArabicText.normalize("الْقُرْآن"))
        assertEquals("نجوم", ArabicText.normalize("نجـوم"))
    }

    @Test
    fun turnsArabicIndicDigitsIntoWesternOnes() {
        assertEquals("9090", ArabicText.normalize("٩٠٩٠"))
    }

    @Test
    fun matchesAcrossTheVariants() {
        assertTrue(ArabicText.matches("إذاعة القرآن الكريم", "اذاعة القران"))
        assertTrue(ArabicText.matches("راديو 9090", "9090"))
        assertFalse(ArabicText.matches("نجوم إف إم", "نايل"))
    }
}
