package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedTextTest {

    @Test
    fun `entities are decoded exactly once`() {
        assertEquals("a & b", FeedText.decodeEntitiesOnce("a &amp; b"))
        assertEquals("&lt;b&gt;", FeedText.decodeEntitiesOnce("&amp;lt;b&amp;gt;"))
        assertEquals("'quote'", FeedText.decodeEntitiesOnce("&#39;quote&#39;"))
        assertEquals("س", FeedText.decodeEntitiesOnce("&#1587;"))
        assertEquals("س", FeedText.decodeEntitiesOnce("&#x633;"))
        assertEquals("no entities here", FeedText.decodeEntitiesOnce("no entities here"))
        assertEquals("&unknown;", FeedText.decodeEntitiesOnce("&unknown;"))
    }

    @Test
    fun `html becomes plain text`() {
        val text = FeedText.plainText("<p>الأول</p><p>الثاني&nbsp;جدا</p>")
        assertEquals("الأول\nالثاني جدا", text)
    }

    @Test
    fun `script and style bodies are dropped entirely`() {
        val text = FeedText.plainText("<p>قبل</p><script>alert('x')</script><style>p{color:red}</style><p>بعد</p>")
        assertFalse(text!!.contains("alert"))
        assertFalse(text.contains("color"))
        assertTrue(text.contains("قبل"))
        assertTrue(text.contains("بعد"))
    }

    @Test
    fun `arabic is preserved exactly, diacritics and all`() {
        val original = "لماذا تخلّى علماء الإسلام عن عروبتهم"
        assertEquals(original, FeedText.plainText("<p>$original</p>"))
        assertEquals(original, FeedText.title(original))
    }

    @Test
    fun `a long description is capped with an ellipsis`() {
        val text = FeedText.plainText("ا".repeat(500), maxChars = 100)!!
        assertEquals(101, text.length)
        assertTrue(text.endsWith("…"))
    }

    @Test
    fun `a blank description is null, not an empty string`() {
        assertNull(FeedText.plainText(""))
        assertNull(FeedText.plainText("   "))
        assertNull(FeedText.plainText("<p></p>"))
        assertNull(FeedText.plainText(null))
    }

    @Test
    fun `titles collapse whitespace onto one line`() {
        assertEquals("حلقة واحدة", FeedText.title("  حلقة\n  واحدة  "))
    }

    @Test
    fun `relative urls resolve against the feed`() {
        assertEquals(
            "https://example.test/audio/1.mp3",
            FeedText.absoluteUrl("/audio/1.mp3", "https://example.test/feed.rss"),
        )
        assertEquals(
            "https://cdn.test/x.mp3",
            FeedText.absoluteUrl("https://cdn.test/x.mp3", "https://example.test/feed.rss"),
        )
        assertNull(FeedText.absoluteUrl(null, "https://example.test/feed.rss"))
    }

    @Test
    fun `a bom is honoured and dropped`() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "فنجان".toByteArray()
        assertEquals("فنجان", FeedText.decode(bytes))
    }

    @Test
    fun `undeclared arabic bytes fall back to windows-1256`() {
        val bytes = "<title>فنجان</title>".toByteArray(charset("windows-1256"))
        assertEquals("<title>فنجان</title>", FeedText.decode(bytes))
    }

    @Test
    fun `an html body is recognised`() {
        assertTrue(FeedText.looksLikeHtml("<!DOCTYPE html><html><body>x</body></html>"))
        assertTrue(FeedText.looksLikeHtml("  <html>"))
        assertFalse(FeedText.looksLikeHtml("<?xml version=\"1.0\"?><rss><channel/></rss>"))
        assertFalse(FeedText.looksLikeHtml("<rss version=\"2.0\">"))
    }

    @Test
    fun `the root element is read past the prolog`() {
        assertEquals("rss", FeedText.rootElement("<?xml version=\"1.0\"?>\n<!-- a note -->\n<rss version=\"2.0\">"))
        assertEquals("feed", FeedText.rootElement("<feed xmlns=\"http://www.w3.org/2005/Atom\">"))
        assertNull(FeedText.rootElement("not xml at all"))
    }
}
