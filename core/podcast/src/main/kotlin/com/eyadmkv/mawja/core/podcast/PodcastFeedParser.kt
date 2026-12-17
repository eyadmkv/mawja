package com.eyadmkv.mawja.core.podcast

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.SAXParseException
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.security.MessageDigest
import java.time.Instant
import java.util.Locale
import javax.xml.parsers.SAXParserFactory

/**
 * Reads a podcast feed and never throws.
 *
 * SAX rather than a DOM or a pull parser: it is the same API on the JVM and on Android, so the
 * parser is covered by plain unit tests, and it streams, so a 13 MB feed does not become a tree.
 * Every rule here comes from `docs/podcasts/FEED_PARSER_CONTRACT.md`; the numbers quoted in the
 * comments come from the probe of 189 live feeds recorded in `docs/podcasts/DATA_AND_FEEDS.md`.
 */
class PodcastFeedParser(private val limits: FeedLimits = FeedLimits()) {

    fun parse(
        bytes: ByteArray,
        source: FeedSource,
        fetchedAt: Instant = Instant.now(),
        etag: String? = null,
        lastModified: String? = null,
    ): FeedResult {
        if (bytes.size > limits.maxBytes) return FeedResult.FeedTooLarge(bytes.size, limits.maxBytes)

        val text = FeedText.decode(bytes) ?: return FeedResult.NotAFeed("empty body")
        if (FeedText.looksLikeHtml(text)) return FeedResult.NotAFeed("html body")

        val root = FeedText.rootElement(text) ?: return FeedResult.NotAFeed("no root element")
        if (root !in FEED_ROOTS) return FeedResult.NotAFeed("root element is $root")

        val handler = FeedHandler(source, limits, fetchedAt)
        var failure: String? = null
        try {
            val factory = SAXParserFactory.newInstance().apply {
                isNamespaceAware = false
                isValidating = false
            }
            // External entities are never needed by a feed and are the one way a small file becomes
            // a large one. Not every Android parser knows these features, so a refusal is fine.
            runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            val parser = factory.newSAXParser()
            parser.parse(InputSource(StringReader(text)), handler)
        } catch (e: SAXParseException) {
            failure = e.message ?: "malformed xml at line ${e.lineNumber}"
        } catch (e: SAXException) {
            failure = e.message ?: "malformed xml"
        } catch (e: Exception) {
            failure = e.message ?: e.javaClass.simpleName
        }

        return handler.result(failure, etag, lastModified)
    }

    private companion object {
        val FEED_ROOTS = setOf("rss", "feed", "rdf:rdf", "rdf")
    }
}

private class ChannelFields {
    var title: String? = null
    var itunesTitle: String? = null
    var description: String? = null
    var summary: String? = null
    var author: String? = null
    var itunesAuthor: String? = null
    var ownerName: String? = null
    var language: String? = null
    var explicit: String? = null
    var type: String? = null
    var imageHref: String? = null
    var imageUrl: String? = null
}

private class ItemFields {
    var title: String? = null
    var itunesTitle: String? = null
    var guid: String? = null
    var link: String? = null
    var description: String? = null
    var summary: String? = null
    var contentEncoded: String? = null
    var pubDate: String? = null
    var dcDate: String? = null
    var duration: String? = null
    var episodeNumber: String? = null
    var seasonNumber: String? = null
    var imageHref: String? = null
    var enclosureUrl: String? = null
    var enclosureType: String? = null
    var enclosureLength: String? = null
    var mediaUrl: String? = null
    var mediaType: String? = null
    var mediaDuration: String? = null
    val transcripts = mutableListOf<TranscriptRef>()

    /** Parsed once when the item is accepted, so the cap's comparison never re-parses a date. */
    var publishedEpochMs: Long = Long.MIN_VALUE
}

private class FeedHandler(
    private val source: FeedSource,
    private val limits: FeedLimits,
    private val fetchedAt: Instant,
) : DefaultHandler() {

    private val channel = ChannelFields()
    private val items = ArrayList<ItemFields>()
    private var current: ItemFields? = null
    private var inImage = false
    private var capture: String? = null
    private val buffer = StringBuilder()
    private var droppedItems = 0

    override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes) {
        val name = qName.lowercase(Locale.ROOT)
        val item = current

        when (name) {
            "item", "entry" -> {
                val fresh = ItemFields()
                current = fresh
                capture = null
                return
            }
            "image" -> inImage = true
            "enclosure" -> {
                val url = attributes.value("url")
                if (item != null) {
                    item.enclosureUrl = url ?: item.enclosureUrl
                    item.enclosureType = attributes.value("type") ?: item.enclosureType
                    item.enclosureLength = attributes.value("length") ?: item.enclosureLength
                }
                return
            }
            "podcast:transcript" -> {
                // An empty element carrying its file in attributes, like enclosure. A transcript
                // that cannot be read later never costs the episode anything, so a missing url is
                // skipped here rather than treated as a broken item.
                val url = attributes.value("url")
                if (item != null && !url.isNullOrBlank()) {
                    item.transcripts.add(
                        TranscriptRef(
                            url = FeedText.absoluteUrl(url, source.feedUrl) ?: url,
                            mimeType = attributes.value("type")?.trim()?.takeIf { it.isNotEmpty() },
                            language = attributes.value("language")?.trim()?.takeIf { it.isNotEmpty() },
                        ),
                    )
                }
                return
            }
            "itunes:image" -> {
                val href = attributes.value("href")
                if (item != null) item.imageHref = href ?: item.imageHref else channel.imageHref = href ?: channel.imageHref
                return
            }
            "media:content", "media:thumbnail" -> {
                val url = attributes.value("url")
                val type = attributes.value("type")
                if (item != null) {
                    if (name == "media:thumbnail") {
                        item.imageHref = url ?: item.imageHref
                    } else {
                        item.mediaUrl = url ?: item.mediaUrl
                        item.mediaType = type ?: item.mediaType
                        item.mediaDuration = attributes.value("duration") ?: item.mediaDuration
                    }
                }
                return
            }
            "link" -> {
                val href = attributes.value("href")
                val rel = attributes.value("rel")
                if (href != null && item != null && rel.equals("enclosure", ignoreCase = true)) {
                    item.enclosureUrl = href
                    item.enclosureType = attributes.value("type") ?: item.enclosureType
                    item.enclosureLength = attributes.value("length") ?: item.enclosureLength
                    return
                }
            }
        }

        if (name in TEXT_ELEMENTS) {
            capture = name
            buffer.setLength(0)
        }
    }

    override fun characters(ch: CharArray, start: Int, length: Int) {
        if (capture == null) return
        // A publisher can ship a 20 KB show note; nothing here needs more than a few KB of it, and
        // the cap is what keeps a thousand items from becoming a hundred megabytes.
        val room = MAX_ELEMENT_CHARS - buffer.length
        if (room <= 0) return
        buffer.append(ch, start, minOf(length, room))
    }

    override fun endElement(uri: String?, localName: String?, qName: String) {
        val name = qName.lowercase(Locale.ROOT)
        if (name == "image") inImage = false

        if (capture == name) {
            val value = buffer.toString()
            capture = null
            buffer.setLength(0)
            store(name, value)
            return
        }

        if (name == "item" || name == "entry") {
            current?.let { accept(it) }
            current = null
            capture = null
            buffer.setLength(0)
        }
    }

    private fun store(name: String, value: String) {
        val item = current
        if (item == null) {
            when (name) {
                "title" -> channel.title = value
                "itunes:title" -> channel.itunesTitle = value
                "description" -> channel.description = value
                "itunes:summary" -> channel.summary = value
                "author" -> channel.author = value
                "itunes:author" -> channel.itunesAuthor = value
                "itunes:name" -> if (channel.ownerName == null) channel.ownerName = value
                "language" -> channel.language = value
                "itunes:explicit" -> channel.explicit = value
                "itunes:type" -> channel.type = value
                "url" -> if (inImage) channel.imageUrl = value
            }
            return
        }

        when (name) {
            "title" -> item.title = value
            "itunes:title" -> item.itunesTitle = value
            "guid" -> item.guid = value
            "id" -> if (item.guid == null) item.guid = value
            "link" -> item.link = value
            "description" -> item.description = value
            "itunes:summary" -> item.summary = value
            "content:encoded" -> item.contentEncoded = value
            "pubdate" -> item.pubDate = value
            "published", "updated", "dc:date" -> if (item.pubDate == null) item.pubDate = value else item.dcDate = value
            "itunes:duration" -> item.duration = value
            "itunes:episode" -> item.episodeNumber = value
            "itunes:season" -> item.seasonNumber = value
        }
    }

    /**
     * Holds at most `maxItems` items, keeping the newest.
     *
     * Feeds are almost always newest first, but not always: a feed that appends to the end would
     * otherwise keep the oldest 500 episodes and lose everything recent.
     */
    private fun accept(item: ItemFields) {
        item.publishedEpochMs = FeedTime
            .parseDate(item.pubDate ?: item.dcDate, fetchedAt, limits.maxFutureSkewHours)
            ?.toEpochMilli()
            ?: Long.MIN_VALUE
        if (items.size < limits.maxItems) {
            items.add(item)
            return
        }
        var oldestIndex = 0
        var oldest = Long.MAX_VALUE
        for (index in items.indices) {
            val date = items[index].publishedEpochMs
            if (date < oldest) {
                oldest = date
                oldestIndex = index
            }
        }
        if (item.publishedEpochMs > oldest) {
            items[oldestIndex] = item
        }
        droppedItems++
    }

    fun result(failure: String?, etag: String?, lastModified: String?): FeedResult {
        val show = buildShow()
        val episodes = buildEpisodes(show.id)

        if (episodes.isEmpty()) {
            return if (failure != null) {
                FeedResult.NotAFeed("malformed before any episode: $failure")
            } else {
                FeedResult.EmptyFeed
            }
        }

        val feed = PodcastFeed(
            show = show,
            episodes = episodes,
            etag = etag,
            lastModified = lastModified,
            fetchedAt = fetchedAt,
            truncated = droppedItems > 0,
        )
        return if (failure != null) FeedResult.Malformed(feed, failure) else FeedResult.Ok(feed)
    }

    private fun buildShow(): PodcastShow {
        val title = FeedText.title(channel.title, limits.maxTitleChars)
            ?: FeedText.title(channel.itunesTitle, limits.maxTitleChars)
            ?: source.fallbackTitle
            ?: FALLBACK_TITLE
        val firstItemImage = items.firstNotNullOfOrNull { it.imageHref }
        val image = channel.imageHref ?: channel.imageUrl ?: firstItemImage ?: source.fallbackImageUrl
        return PodcastShow(
            id = source.showId ?: source.feedUrl,
            title = title,
            author = FeedText.title(channel.itunesAuthor ?: channel.author ?: channel.ownerName, 120),
            description = FeedText.plainText(channel.summary ?: channel.description, limits.maxDescriptionChars),
            imageUrl = FeedText.absoluteUrl(image, source.feedUrl),
            language = channel.language?.trim()?.takeIf { it.isNotEmpty() },
            explicit = isExplicit(channel.explicit),
            type = if (channel.type?.trim().equals("serial", ignoreCase = true)) ShowType.SERIAL else ShowType.EPISODIC,
            feedUrl = source.feedUrl,
        )
    }

    private fun buildEpisodes(showId: String): List<PodcastEpisode> {
        val built = ArrayList<PodcastEpisode>(items.size)
        for (item in items) {
            val episode = buildEpisode(item, showId) ?: continue
            built.add(episode)
        }
        val seen = HashSet<String>(built.size)
        val unique = built.filter { seen.add(it.id) }
        val dated = unique.filter { it.publishedAt != null }.sortedByDescending { it.publishedAt }
        val undated = unique.filter { it.publishedAt == null }
        val ordered = dated + undated
        return if (ordered.size > limits.maxItems) ordered.take(limits.maxItems) else ordered
    }

    private fun buildEpisode(item: ItemFields, showId: String): PodcastEpisode? {
        val mediaType = item.mediaType
        val audio = FeedText.absoluteUrl(item.enclosureUrl, source.feedUrl)
            ?: FeedText.absoluteUrl(item.mediaUrl, source.feedUrl)?.takeIf {
                mediaType == null || mediaType.startsWith("audio/", ignoreCase = true)
            }
            ?: FeedText.absoluteUrl(item.link, source.feedUrl)?.takeIf { looksLikeAudio(it) }
            ?: return null

        val guid = item.guid?.trim()?.takeIf { it.isNotEmpty() }
        val id = guid ?: item.link?.trim()?.takeIf { it.isNotEmpty() } ?: hashOf(audio)
        val published = FeedTime.parseDate(item.pubDate ?: item.dcDate, fetchedAt, limits.maxFutureSkewHours)
        val duration = FeedTime.parseDuration(item.duration)
            ?: item.mediaDuration?.trim()?.toDoubleOrNull()?.let { java.time.Duration.ofSeconds(it.toLong()) }
        val title = FeedText.title(item.title, limits.maxTitleChars)
            ?: FeedText.title(item.itunesTitle, limits.maxTitleChars)
            ?: EPISODE_FALLBACK_TITLE

        return PodcastEpisode(
            id = id,
            showId = showId,
            title = title,
            audioUrl = audio,
            description = FeedText.plainText(
                item.summary ?: item.description ?: item.contentEncoded,
                limits.maxDescriptionChars,
            ),
            publishedAt = published,
            duration = duration,
            mimeType = item.enclosureType?.trim()?.takeIf { it.isNotEmpty() },
            sizeBytes = item.enclosureLength?.trim()?.toLongOrNull()?.takeIf { it > 0 },
            imageUrl = FeedText.absoluteUrl(item.imageHref, source.feedUrl),
            episodeNumber = item.episodeNumber?.trim()?.toIntOrNull()?.takeIf { it > 0 },
            seasonNumber = item.seasonNumber?.trim()?.toIntOrNull()?.takeIf { it > 0 },
            transcripts = item.transcripts.toList(),
        )
    }

    private fun looksLikeAudio(url: String): Boolean {
        val path = url.substringBefore('?').lowercase(Locale.ROOT)
        return AUDIO_EXTENSIONS.any { path.endsWith(it) }
    }

    private fun hashOf(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val FALLBACK_TITLE = "بودكاست"
        const val EPISODE_FALLBACK_TITLE = "حلقة"

        /** Per-element text cap while streaming. */
        const val MAX_ELEMENT_CHARS = 32_768

        val TEXT_ELEMENTS = setOf(
            "title", "itunes:title", "description", "itunes:summary", "content:encoded",
            "author", "itunes:author", "itunes:name", "language", "itunes:explicit", "itunes:type",
            "guid", "id", "link", "pubdate", "published", "updated", "dc:date",
            "itunes:duration", "itunes:episode", "itunes:season", "url",
        )

        val AUDIO_EXTENSIONS = setOf(".mp3", ".m4a", ".aac", ".ogg", ".opus", ".wav", ".mp4", ".m4b")

        fun isExplicit(raw: String?): Boolean = when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "true", "yes", "explicit", "1" -> true
            else -> false
        }
    }
}

private fun Attributes.value(name: String): String? =
    getValue(name)?.takeIf { it.isNotBlank() }
