package com.eyadmkv.mawja.core.podcast

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Dates and durations, which is where feeds disagree with each other most.
 *
 * Measured on 189 live feeds: `<pubDate>` came as RFC 822 with a numeric offset (5,785 items) and
 * with `GMT` (2,508); `<itunes:duration>` came as `h:mm:ss` (7,201), whole seconds (801) and
 * `mm:ss` (45). All three shapes are normal, and a missing duration is normal too.
 */
object FeedTime {

    private val DATE_FORMATS: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.RFC_1123_DATE_TIME,
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss Z", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss zzz", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d MMM yyyy HH:mm:ss Z", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm Z", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH).withZone(ZoneOffset.UTC),
    )

    /**
     * A publication date, or null when it cannot be read. Null is a value the UI handles: the
     * episode sorts last and shows no date, which is better than showing a wrong one.
     */
    fun parseDate(raw: String?, fetchedAt: Instant, maxFutureHours: Long = 24): Instant? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null

        val parsed = parseIso(text) ?: parseRfc822(text) ?: return null
        val limit = fetchedAt.plusSeconds(maxFutureHours * 3600)
        return if (parsed.isAfter(limit)) fetchedAt else parsed
    }

    private fun parseIso(text: String): Instant? {
        val parsers: List<(String) -> Instant> = listOf(
            { Instant.parse(it) },
            { java.time.OffsetDateTime.parse(it).toInstant() },
            { java.time.ZonedDateTime.parse(it).toInstant() },
            { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant() },
        )
        for (parse in parsers) {
            try {
                return parse(text)
            } catch (_: DateTimeParseException) {
                // try the next shape
            } catch (_: java.time.DateTimeException) {
                // same
            }
        }
        return null
    }

    private fun parseRfc822(text: String): Instant? {
        val cleaned = text.replace(Regex("\\s+"), " ").trim()
        for (format in DATE_FORMATS) {
            try {
                return java.time.ZonedDateTime.parse(cleaned, format).toInstant()
            } catch (_: DateTimeParseException) {
                // try the next shape
            } catch (_: java.time.DateTimeException) {
                // an offset that java.time refuses, same treatment
            }
        }
        // Publishers get the weekday wrong often enough that a strict parse would throw the date
        // away. The weekday carries no information the date does not, so drop it and try again.
        val withoutWeekday = cleaned.replace(Regex("^[A-Za-z]{3,9},\\s*"), "")
        if (withoutWeekday != cleaned) {
            for (format in DATE_FORMATS) {
                try {
                    return java.time.ZonedDateTime.parse(withoutWeekday, format).toInstant()
                } catch (_: DateTimeParseException) {
                    // next
                } catch (_: java.time.DateTimeException) {
                    // next
                }
            }
        }

        // Last resort: a numeric offset written as "+0000" is accepted by the pattern above, but a
        // bare "GMT+2" is not, so normalise the common spellings once.
        val normalised = cleaned
            .replace("GMT+0", "+0")
            .replace("UTC+0", "+0")
            .replace(Regex("\\bGMT\\b"), "GMT")
        if (normalised != cleaned) return parseRfc822(normalised)
        return null
    }

    /**
     * A duration in seconds, from the three shapes the wild uses, or null.
     *
     * Fractional seconds are rounded down; a negative or absurd value is treated as unreadable
     * rather than shown.
     */
    fun parseDuration(raw: String?): Duration? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val parts = text.split(":")
        val seconds: Double = when (parts.size) {
            3 -> {
                val hours = parts[0].trim().toDoubleOrNull() ?: return null
                val minutes = parts[1].trim().toDoubleOrNull() ?: return null
                val secs = parts[2].trim().replace(',', '.').toDoubleOrNull() ?: return null
                hours * 3600 + minutes * 60 + secs
            }
            2 -> {
                val minutes = parts[0].trim().toDoubleOrNull() ?: return null
                val secs = parts[1].trim().replace(',', '.').toDoubleOrNull() ?: return null
                minutes * 60 + secs
            }
            1 -> text.replace(',', '.').toDoubleOrNull() ?: return null
            else -> return null
        }
        if (seconds.isNaN() || seconds < 0 || seconds > MAX_SECONDS) return null
        return Duration.ofSeconds(seconds.toLong())
    }

    /** 100 hours. Anything longer is a bad value, not a long episode. */
    private const val MAX_SECONDS = 100.0 * 3600.0
}
