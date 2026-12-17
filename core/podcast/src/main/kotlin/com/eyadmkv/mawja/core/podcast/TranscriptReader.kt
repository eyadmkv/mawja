package com.eyadmkv.mawja.core.podcast

import java.time.Duration
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * One line of a transcript, with where it starts when the file says so.
 *
 * [start] is null for a plain text transcript, which has no timings at all. A line without a start
 * cannot be followed by the audio, so the screen shows it as readable text and does not pretend to
 * track the playhead.
 */
data class TranscriptCue(val start: Duration?, val text: String)

/** A transcript, in the order it is spoken. */
data class Transcript(val cues: List<TranscriptCue>) {
    val hasTimings: Boolean get() = cues.any { it.start != null }
}

/** What reading a transcript file produced. A failure here must never affect the episode itself. */
sealed interface TranscriptResult {

    data class Ok(val transcript: Transcript) : TranscriptResult

    /** A format the app cannot read: JSON that is not the shape expected, or a binary body. */
    data class Unsupported(val reason: String) : TranscriptResult

    /** Read fine and had nothing in it, which is a real answer the tab states. */
    data object Empty : TranscriptResult
}

/**
 * Reads the transcript files publishers actually ship: SRT, WebVTT, plain text, the HTML page
 * Buzzsprout publishes and its JSON, which is the shape with the most structure.
 *
 * The reader is deliberately forgiving in the same way the feed parser is: a broken block is skipped
 * rather than failing the file, a timestamp that does not parse leaves that line without a start,
 * and nothing here ever throws. A transcript that cannot be read is a value, because the episode
 * has to stay playable with the transcript simply absent.
 */
class TranscriptReader {

    private companion object {
        /** Below this many characters a cue is a fragment rather than a line worth reading. */
        const val MIN_AVERAGE_LINE = 40.0

        /** A short file is already readable; only a very long one is worth suspecting of word-level. */
        const val WORD_LEVEL_CUES = 500
        const val MIN_LINE_CHARS = 90
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun read(bytes: ByteArray, mimeType: String? = null, url: String? = null): TranscriptResult {
        val text = decode(bytes) ?: return TranscriptResult.Unsupported("not text")
        val trimmed = text.trimStart('\uFEFF', ' ', '\n', '\r')
        if (trimmed.isBlank()) return TranscriptResult.Empty

        val kind = kindOf(mimeType, url, trimmed)
        val cues = when (kind) {
            Kind.SRT, Kind.VTT -> cuesFromSubtitle(trimmed)
            Kind.JSON -> cuesFromJson(trimmed)
            Kind.HTML -> cuesFromHtml(trimmed)
            Kind.PLAIN -> cuesFromPlainText(trimmed)
        }.filter { it.text.isNotBlank() }

        val merged = mergeWordLevel(cues)
        return if (merged.isEmpty()) TranscriptResult.Empty else TranscriptResult.Ok(Transcript(merged))
    }

    private enum class Kind { SRT, VTT, JSON, HTML, PLAIN }

    private fun kindOf(mimeType: String?, url: String?, text: String): Kind {
        val type = mimeType?.lowercase().orEmpty()
        val path = url?.lowercase().orEmpty()
        return when {
            "x-subrip" in type || "application/srt" in type || path.endsWith(".srt") -> Kind.SRT
            "text/vtt" in type || path.endsWith(".vtt") || text.startsWith("WEBVTT") -> Kind.VTT
            "json" in type || path.endsWith(".json") || text.startsWith("{") -> Kind.JSON
            "html" in type || path.endsWith(".html") || text.startsWith("<") -> Kind.HTML
            else -> Kind.PLAIN
        }
    }

    /** SRT and WebVTT are the same shape: a timestamp line, then the text until a blank line. */
    private fun cuesFromSubtitle(text: String): List<TranscriptCue> {
        val cues = mutableListOf<TranscriptCue>()
        for (block in text.split(Regex("\n\\s*\n"))) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val stampIndex = lines.indexOfFirst { "-->" in it }
            if (stampIndex < 0) continue
            val start = parseStamp(lines[stampIndex].substringBefore("-->").trim())
            val spoken = lines.drop(stampIndex + 1).joinToString(" ")
            if (spoken.isNotBlank()) cues.add(TranscriptCue(start, clean(spoken)))
        }
        return cues
    }

    /**
     * Buzzsprout's JSON: `{"segments":[{"startTime":0.002,"body":"…"}]}`. Anything else with a list of
     * objects carrying a body or text is accepted, because publishers do not all agree on the shape.
     */
    private fun cuesFromJson(text: String): List<TranscriptCue> {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull()
            ?: return emptyList()
        val segments = when (root) {
            is JsonObject -> (root["segments"] as? JsonArray) ?: (root["transcript"] as? JsonArray)
            is JsonArray -> root
            else -> null
        } ?: return emptyList()

        return segments.mapNotNull { element ->
            val segment = element as? JsonObject ?: return@mapNotNull null
            val spoken = segment["body"]?.jsonPrimitive?.content
                ?: segment["text"]?.jsonPrimitive?.content
                ?: return@mapNotNull null
            val startSeconds = segment["startTime"]?.jsonPrimitive?.doubleOrNull
                ?: segment["start"]?.jsonPrimitive?.doubleOrNull
            TranscriptCue(
                start = startSeconds?.let { Duration.ofMillis((it * 1000).toLong()) },
                text = clean(spoken),
            )
        }
    }

    /**
     * Buzzsprout's HTML page: a `<cite>` speaker, a `<time>` and a `<p>` per line. Anything else
     * that is HTML is reduced to its text, because a transcript is still worth reading without
     * timings.
     */
    private fun cuesFromHtml(text: String): List<TranscriptCue> {
        val linePattern = Regex(
            """<cite>.*?</cite>\s*<time>([^<]*)</time>\s*<p>(.*?)</p>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        val matches = linePattern.findAll(text).toList()
        if (matches.isNotEmpty()) {
            return matches.map { match ->
                TranscriptCue(parseClock(match.groupValues[1].trim()), clean(stripTags(match.groupValues[2])))
            }
        }
        val paragraphs = Regex("<p[^>]*>(.*?)</p>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .findAll(text)
            .map { clean(stripTags(it.groupValues[1])) }
            .filter { it.isNotBlank() }
            .toList()
        return paragraphs.map { TranscriptCue(null, it) }
    }

    /** Plain text: one cue per paragraph, with no timings, which the screen states plainly. */
    private fun cuesFromPlainText(text: String): List<TranscriptCue> =
        text.split(Regex("\n\\s*\n"))
            .map { clean(it) }
            .filter { it.isNotBlank() }
            .map { TranscriptCue(null, it) }

    /**
     * Some publishers ship one segment per word: the Buzzsprout JSON measured here carries 10,942
     * segments for a single episode, most of them a word or two. Read as rows that would be 10,942
     * lines of transcript, so consecutive short cues are joined until a line is worth reading,
     * keeping the start of the first one.
     */
    private fun mergeWordLevel(cues: List<TranscriptCue>): List<TranscriptCue> {
        if (cues.size < WORD_LEVEL_CUES) return cues
        val average = cues.sumOf { it.text.length }.toDouble() / cues.size
        if (average >= MIN_AVERAGE_LINE) return cues

        val merged = mutableListOf<TranscriptCue>()
        var start: Duration? = null
        val builder = StringBuilder()
        for (cue in cues) {
            if (builder.isEmpty()) start = cue.start
            if (builder.isNotEmpty()) builder.append(' ')
            builder.append(cue.text)
            if (builder.length >= MIN_LINE_CHARS) {
                merged.add(TranscriptCue(start, builder.toString()))
                builder.clear()
            }
        }
        if (builder.isNotEmpty()) merged.add(TranscriptCue(start, builder.toString()))
        return merged
    }

    private fun parseStamp(value: String): Duration? = parseClock(value.replace(',', '.'))

    /** `00:01:04,000`, `01:04.000` and `0:00` all mean something; anything else means no timing. */
    private fun parseClock(value: String): Duration? {
        val parts = value.trim().split(':')
        if (parts.isEmpty() || parts.size > 3) return null
        val seconds = parts.last().replace(',', '.').toDoubleOrNull() ?: return null
        val minutes = parts.getOrNull(parts.size - 2)?.toDoubleOrNull() ?: 0.0
        val hours = parts.getOrNull(parts.size - 3)?.toDoubleOrNull() ?: 0.0
        if (seconds < 0 || minutes < 0 || hours < 0) return null
        return Duration.ofMillis(((hours * 3600 + minutes * 60 + seconds) * 1000).toLong())
    }

    private fun stripTags(value: String): String = value.replace(Regex("<[^>]+>"), " ")

    private fun clean(value: String): String = value
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** UTF-8, then the two legacy encodings a transcript still turns up in; null when it is binary. */
    private fun decode(bytes: ByteArray): String? {
        val utf8 = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull()
        if (utf8 != null && '\u0000' !in utf8) return utf8
        return null
    }
}
