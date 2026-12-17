package com.eyadmkv.mawja.core.podcast

import java.nio.charset.Charset

/**
 * Text handling for feeds: character decoding, HTML to plain text, and entity decoding.
 *
 * The rules here are the contract's: decode entities exactly once, strip tags rather than render
 * them, and never normalise Arabic, because folding belongs in search and not in storage.
 */
object FeedText {

    private val XML_DECL_ENCODING = Regex("""encoding\s*=\s*["']([A-Za-z0-9._-]+)["']""")
    private val SCRIPT_OR_STYLE = Regex("(?is)<(script|style)[^>]*>.*?</\\1\\s*>")
    private val LINE_BREAKS = Regex("(?i)<br\\s*/?>|</p\\s*>|</div\\s*>")
    private val TAGS = Regex("<[^>]*>")
    private val ENTITY = Regex("&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]*);")

    private val NAMED = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
        "nbsp" to " ", "hellip" to "\u2026", "mdash" to "\u2014", "ndash" to "\u2013",
        "lsquo" to "\u2018", "rsquo" to "\u2019", "ldquo" to "\u201c", "rdquo" to "\u201d",
        "laquo" to "\u00ab", "raquo" to "\u00bb", "copy" to "\u00a9", "reg" to "\u00ae",
        "middot" to "\u00b7", "bull" to "\u2022", "times" to "\u00d7",
    )

    /**
     * The body as text.
     *
     * Honours a BOM, then the XML declaration, then UTF-8 strictly, then windows-1256 for the older
     * Arabic hosts, then Latin-1 so a broken file still opens rather than failing the show.
     */
    fun decode(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return runCatching { String(bytes, 3, bytes.size - 3, Charsets.UTF_8) }.getOrNull()
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return runCatching { String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE) }.getOrNull()
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return runCatching { String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE) }.getOrNull()
        }

        val head = String(bytes, 0, minOf(bytes.size, 400), Charsets.ISO_8859_1)
        val declared = XML_DECL_ENCODING.find(head)?.groupValues?.get(1)?.lowercase()

        if (declared != null && declared != "utf-8" && declared != "utf8") {
            charsetFor(declared)?.let { cs -> strictDecode(bytes, cs)?.let { return it } }
        }

        strictDecode(bytes, Charsets.UTF_8)?.let { return it }

        // Not UTF-8 and not declared: Arabic feeds from older hosts are the realistic case.
        strictDecode(bytes, charset("windows-1256"))?.let { return it }
        return strictDecode(bytes, Charsets.ISO_8859_1)
    }

    private fun charsetFor(name: String) = runCatching { charset(name) }.getOrNull()

    /**
     * Decodes strictly. `String(bytes, charset)` replaces malformed input instead of failing, which
     * would turn a windows-1256 body into replacement characters and stop the fallback chain dead.
     */
    private fun strictDecode(bytes: ByteArray, charset: Charset): String? = runCatching {
        charset.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes))
            .toString()
    }.getOrNull()

    /** True when the body is a web page rather than a feed, which is how dead feeds often answer. */
    fun looksLikeHtml(text: String): Boolean {
        val head = text.trimStart().take(200).lowercase()
        return head.startsWith("<!doctype html") || head.startsWith("<html") ||
            head.startsWith("<head") || head.startsWith("<body")
    }

    /** The root element name, lowercased, or null when there is no element at all. */
    fun rootElement(text: String): String? {
        val withoutProlog = text
            .replace(Regex("(?s)^\\s*<\\?xml[^>]*\\?>"), "")
            .replace(Regex("(?s)^\\s*<!--.*?-->"), "")
            .replace(Regex("(?s)^\\s*<!DOCTYPE[^>]*>"), "")
            .trimStart()
        val match = Regex("^<([A-Za-z_][A-Za-z0-9_.:-]*)").find(withoutProlog) ?: return null
        return match.groupValues[1].lowercase()
    }

    /**
     * HTML in, plain text out.
     *
     * Script and style bodies are dropped entirely, block ends become newlines, tags become spaces,
     * entities are decoded once, and blank lines are collapsed. Arabic is left exactly as published.
     */
    fun plainText(raw: String?, maxChars: Int = Int.MAX_VALUE): String? {
        val source = raw?.takeIf { it.isNotBlank() } ?: return null
        var text = SCRIPT_OR_STYLE.replace(source, " ")
        text = LINE_BREAKS.replace(text, "\n")
        text = TAGS.replace(text, " ")
        text = decodeEntitiesOnce(text)
        text = text.replace('\u00a0', ' ').replace("\r\n", "\n").replace('\r', '\n')
        text = text.lines()
            .map { it.trim().replace(Regex("[ \\t]{2,}"), " ") }
            .fold(mutableListOf<String>()) { acc, line ->
                if (line.isNotEmpty() || acc.lastOrNull()?.isNotEmpty() == true) acc.add(line)
                acc
            }
            .joinToString("\n")
            .trim()
        if (text.isEmpty()) return null
        return if (text.length > maxChars) text.take(maxChars).trimEnd() + "\u2026" else text
    }

    /** A title: one line, no markup, capped. */
    fun title(raw: String?, maxChars: Int = 300): String? {
        val text = plainText(raw, maxChars) ?: return null
        return text.replace(Regex("\\s+"), " ").trim().takeIf { it.isNotEmpty() }
    }

    /** Decodes entities in a single pass, so `&amp;lt;` becomes `&lt;` and never `<`. */
    fun decodeEntitiesOnce(text: String): String = ENTITY.replace(text) { match ->
        val body = match.groupValues[1]
        when {
            body.startsWith("#x") || body.startsWith("#X") ->
                body.substring(2).toIntOrNull(16)?.let { codePoint(it) } ?: match.value
            body.startsWith("#") ->
                body.substring(1).toIntOrNull()?.let { codePoint(it) } ?: match.value
            else -> NAMED[body.lowercase()] ?: match.value
        }
    }

    private fun codePoint(value: Int): String? =
        if (value in 1..0x10FFFF) runCatching { String(Character.toChars(value)) }.getOrNull() else null

    /** Makes a possibly relative URL absolute against the feed it came from. */
    fun absoluteUrl(value: String?, base: String): String? {
        val url = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (url.startsWith("http://", true) || url.startsWith("https://", true)) return url
        return runCatching { java.net.URI(base).resolve(url).toString() }.getOrNull()
    }
}
