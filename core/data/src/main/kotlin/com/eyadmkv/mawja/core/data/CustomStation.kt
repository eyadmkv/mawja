package com.eyadmkv.mawja.core.data

import java.net.URI
import java.security.MessageDigest

/** Why a hand-typed station cannot be added, in the terms the form can say out loud. */
enum class CustomStationError {
    /** No name. A station with no name is a row nobody can recognise. */
    BLANK_NAME,

    /** No address. */
    BLANK_URL,

    /** Not http or https. Radio streams are one of those two; anything else is a typo or a scheme we cannot play. */
    NOT_HTTP,

    /** No host: "http://" with nothing after it, or something that does not parse. */
    NO_HOST,

    /** The same address is already in the list. */
    DUPLICATE,
}

/**
 * A station typed in by hand.
 *
 * The rules are here, not in the form, so the form and the store cannot disagree about what is
 * acceptable: the form calls [error] to show a message, and the repository calls the same function
 * before it writes anything.
 */
object CustomStationRule {

    /** The address as it will be stored: trimmed, and with the scheme kept as typed. */
    fun normaliseUrl(raw: String): String = raw.trim()

    fun normaliseName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    /** The id a custom station gets: derived from its address, so the same address is one station. */
    fun idFor(streamUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normaliseUrl(streamUrl).lowercase().toByteArray())
        return "custom:" + digest.take(8).joinToString("") { "%02x".format(it) }
    }

    /** The first thing wrong with this station, or null when it can be added. */
    fun error(name: String, streamUrl: String, existingUrls: Collection<String> = emptyList()): CustomStationError? {
        if (normaliseName(name).isEmpty()) return CustomStationError.BLANK_NAME
        val url = normaliseUrl(streamUrl)
        if (url.isEmpty()) return CustomStationError.BLANK_URL
        // The scheme is read off the string first, so "https://" with nothing after it is reported
        // as a missing host rather than as a scheme problem.
        val scheme = url.substringBefore("://", missingDelimiterValue = "").lowercase()
        if (scheme != "http" && scheme != "https") return CustomStationError.NOT_HTTP
        val parsed = runCatching { URI(url) }.getOrNull() ?: return CustomStationError.NO_HOST
        if (parsed.host.isNullOrBlank()) return CustomStationError.NO_HOST
        if (existingUrls.any { normaliseUrl(it).equals(url, ignoreCase = true) }) return CustomStationError.DUPLICATE
        return null
    }
}
