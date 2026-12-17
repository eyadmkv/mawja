package com.eyadmkv.mawja.core.podcast

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reader against files publishers actually shipped, kept in test resources: an Arabic SRT from
 * Spotify, Buzzsprout's HTML page and its JSON, a small WebVTT, and a plain text transcript.
 */
class TranscriptReaderTest {

    private val reader = TranscriptReader()

    private fun resource(name: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream("/transcripts/$name")) { name }.readBytes()

    private fun ok(result: TranscriptResult): Transcript {
        assertTrue("expected Ok but was $result", result is TranscriptResult.Ok)
        return (result as TranscriptResult.Ok).transcript
    }

    @Test
    fun readsTheArabicSrtWithItsTimings() {
        val transcript = ok(reader.read(resource("arabic.srt"), "application/x-subrip"))

        assertTrue(transcript.hasTimings)
        assertTrue("cues: ${transcript.cues.size}", transcript.cues.size > 500)
        assertEquals(Duration.ofMillis(3_040), transcript.cues.first().start)
        assertTrue(transcript.cues.first().text.startsWith("مملكة سيفار"))
    }

    @Test
    fun readsWebVttWithDotTimestamps() {
        val transcript = ok(reader.read(resource("simple.vtt"), "text/vtt"))

        assertEquals(2, transcript.cues.size)
        assertEquals(Duration.ofMillis(1_000), transcript.cues.first().start)
        assertEquals("اليوم نتكلم عن التاريخ.", transcript.cues[1].text)
    }

    @Test
    fun readsBuzzsproutsJsonSegmentsAndJoinsTheWordLevelOnes() {
        val transcript = ok(reader.read(resource("buzzsprout.json"), "application/json"))

        // The file has 10,942 segments, most of them a word or two, so they are joined into lines
        // that can be read and followed rather than rendered as 10,942 rows.
        assertTrue(transcript.hasTimings)
        assertTrue("cues: ${transcript.cues.size}", transcript.cues.size in 1..2_000)
        assertTrue(transcript.cues.first().text.length >= 90)
        assertTrue(transcript.cues.first().start != null)
    }

    @Test
    fun readsBuzzsproutsHtmlPage() {
        val transcript = ok(reader.read(resource("buzzsprout.html"), "text/html"))

        assertTrue(transcript.cues.size > 10)
        assertTrue(transcript.cues.first().text.isNotBlank())
        assertFalse("the markup should be gone", transcript.cues.first().text.contains("<"))
    }

    @Test
    fun plainTextKeepsItsTextAndSaysItHasNoTimings() {
        val transcript = ok(reader.read(resource("plain.txt"), "text/plain"))

        assertEquals(3, transcript.cues.size)
        assertFalse(transcript.hasTimings)
        assertNull(transcript.cues.first().start)
    }

    @Test
    fun aFileWithNothingInItIsEmptyRatherThanBroken() {
        assertEquals(TranscriptResult.Empty, reader.read("   \n\n".toByteArray(), "text/plain"))
    }

    @Test
    fun aJsonFileOfTheWrongShapeIsUnsupportedRatherThanACrash() {
        val result = reader.read("""{"hello":"world"}""".toByteArray(), "application/json")

        assertEquals(TranscriptResult.Empty, result)
    }

    @Test
    fun aBrokenBlockIsSkippedAndTheRestIsKept() {
        val broken = """
            1
            00:00:01,000 --> 00:00:02,000
            أول سطر

            2
            ليس وقتًا هنا
            سطر بلا وقت

            3
            00:00:05,000 --> 00:00:06,000
            آخر سطر
        """.trimIndent().toByteArray()

        val transcript = ok(reader.read(broken, "application/x-subrip"))

        // A block with no timestamp is not a cue in SRT or VTT, so it is skipped rather than guessed
        // at, and the two real cues either side of it are kept.
        assertEquals(2, transcript.cues.size)
        assertEquals("أول سطر", transcript.cues[0].text)
        assertEquals("آخر سطر", transcript.cues[1].text)
        assertEquals(Duration.ofMillis(5_000), transcript.cues[1].start)
    }
}
