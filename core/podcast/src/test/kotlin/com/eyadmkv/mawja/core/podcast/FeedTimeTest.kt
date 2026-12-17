package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class FeedTimeTest {

    private val fetchedAt = Instant.parse("2026-12-17T19:00:00Z")

    @Test
    fun `durations in the three shapes the wild uses`() {
        assertEquals(Duration.ofSeconds(3753), FeedTime.parseDuration("1:02:33"))
        assertEquals(Duration.ofSeconds(760), FeedTime.parseDuration("12:40"))
        assertEquals(Duration.ofSeconds(3753), FeedTime.parseDuration("3753"))
        assertEquals(Duration.ofSeconds(3753), FeedTime.parseDuration("3753.9"))
        assertEquals(Duration.ofSeconds(45), FeedTime.parseDuration(" 0:45 "))
    }

    @Test
    fun `a duration that cannot be read is null, never zero`() {
        assertNull(FeedTime.parseDuration(null))
        assertNull(FeedTime.parseDuration(""))
        assertNull(FeedTime.parseDuration("   "))
        assertNull(FeedTime.parseDuration("abc"))
        assertNull(FeedTime.parseDuration("1:2:3:4"))
        assertNull(FeedTime.parseDuration("-30"))
        assertNull("a value that long is a bad field, not a long episode", FeedTime.parseDuration("999999"))
    }

    @Test
    fun `rfc 822 with a numeric offset`() {
        assertEquals(
            Instant.parse("2026-12-01T07:15:00Z"),
            FeedTime.parseDate("Tue, 01 Dec 2026 09:15:00 +0200", fetchedAt),
        )
    }

    @Test
    fun `rfc 822 with GMT`() {
        assertEquals(
            Instant.parse("2026-12-02T21:45:00Z"),
            FeedTime.parseDate("Wed, 02 Dec 2026 21:45:00 GMT", fetchedAt),
        )
    }

    @Test
    fun `a single digit day is accepted`() {
        assertEquals(
            Instant.parse("2026-12-02T21:45:00Z"),
            FeedTime.parseDate("Wed, 2 Dec 2026 21:45:00 GMT", fetchedAt),
        )
    }

    @Test
    fun `iso 8601 is accepted because some feeds cheat`() {
        assertEquals(Instant.parse("2026-12-03T08:00:00Z"), FeedTime.parseDate("2026-12-03T08:00:00Z", fetchedAt))
        assertEquals(Instant.parse("2026-12-03T08:00:00Z"), FeedTime.parseDate("2026-12-03T10:00:00+02:00", fetchedAt))
    }

    @Test
    fun `an unreadable date is null`() {
        assertNull(FeedTime.parseDate(null, fetchedAt))
        assertNull(FeedTime.parseDate("yesterday", fetchedAt))
        assertNull(FeedTime.parseDate("", fetchedAt))
    }

    @Test
    fun `a publisher whose clock runs ahead is clamped to the fetch time`() {
        val ahead = FeedTime.parseDate("Sun, 25 Jan 2027 10:00:00 GMT", fetchedAt)
        assertEquals(fetchedAt, ahead)
    }

    @Test
    fun `a date inside the skew window is kept`() {
        val soon = FeedTime.parseDate("Thu, 17 Dec 2026 23:30:00 GMT", fetchedAt)
        assertEquals(Instant.parse("2026-12-17T23:30:00Z"), soon)
    }
}
