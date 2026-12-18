package com.eyadmkv.mawja.core.podcast

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.URLEncoder

/**
 * Apple's directory: search, lookup and the two chart feeds.
 *
 * Everything here was measured live before it was written down (docs/podcasts/DATA_AND_FEEDS.md):
 * search caps at 100 results whatever `limit` says and has no paging, the charts are per storefront
 * and carry no feed URL, and a batch lookup of ids is how a chart becomes playable in one extra
 * call. The client is deliberately blocking: the caller owns the dispatcher, so this module needs no
 * coroutines dependency and its tests are plain functions.
 */
interface HttpSource {
    /** Performs a GET and returns the body. Failures throw, ideally as [HttpFailure]. */
    fun get(url: String): ByteArray
}

/**
 * A download that reports its progress as it goes.
 *
 * Separate from [HttpSource] on purpose: an episode is megabytes, so it is streamed to disk with
 * progress and a cancel, not read into a byte array the way a feed is.
 */
interface DownloadSource {
    /**
     * Streams [url] into [target] through [onProgress], which is called with the bytes written and
     * the total when the server declares one.
     *
     * Implementations must leave nothing behind on failure: the caller owns the final file name, so
     * a download that dies half way must not look finished.
     */
    fun download(url: String, target: java.io.File, onProgress: (written: Long, total: Long) -> Unit)
}

/** A failed request, carrying the status when there was one. */
class HttpFailure(val status: Int, message: String = "HTTP $status") : IOException(message)

/**
 * What a directory call produced.
 *
 * A failure is a value, not an exception, because the app shows the three differently: throttled
 * means wait, unavailable means the network, and an empty list means the search genuinely found
 * nothing. Apple also answers with an HTML page when it is unhappy, which is a bad response rather
 * than a bad request.
 */
sealed interface DirectoryResult<out T> {

    data class Ok<T>(val value: T) : DirectoryResult<T>

    data class Failed(val reason: Reason, val detail: String? = null) : DirectoryResult<Nothing>

    enum class Reason {
        /** 403 or 429. Back off and retry later rather than hammering it. */
        THROTTLED,

        /** The network or the host failed. */
        UNAVAILABLE,

        /** It answered, but not with the JSON that was asked for. */
        BAD_RESPONSE,
    }
}

/** One episode from the trending chart, which is the only keyless "what is new" surface. */
data class TrendingEpisode(
    val episodeId: String,
    val showId: String?,
    val title: String,
    val showName: String,
    val imageUrl: String?,
)

class PodcastDirectory(
    private val http: HttpSource,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true },
) {

    /** Search shows by term. One page of at most 100, because Apple has no offset. */
    fun search(term: String, country: String, limit: Int = SEARCH_LIMIT): DirectoryResult<List<PodcastShow>> {
        val trimmed = term.trim()
        if (trimmed.isEmpty()) return DirectoryResult.Ok(emptyList())
        val url = buildString {
            append("https://itunes.apple.com/search?")
            append("term=").append(encode(trimmed))
            append("&media=podcast&entity=podcast")
            append("&country=").append(country.lowercase())
            append("&limit=").append(limit.coerceIn(1, SEARCH_LIMIT))
        }
        return showsFrom(url)
    }

    /**
     * Browse a genre. Apple has no genre-scoped chart, so this is search with `attribute=genreIndex`
     * and an English genre name, which is what its index matches on.
     */
    fun browseGenre(genre: String, country: String, limit: Int = SEARCH_LIMIT): DirectoryResult<List<PodcastShow>> {
        val trimmed = genre.trim()
        if (trimmed.isEmpty()) return DirectoryResult.Ok(emptyList())
        val url = buildString {
            append("https://itunes.apple.com/search?")
            append("term=").append(encode(trimmed))
            append("&media=podcast&entity=podcast&attribute=genreIndex")
            append("&country=").append(country.lowercase())
            append("&limit=").append(limit.coerceIn(1, SEARCH_LIMIT))
        }
        return showsFrom(url)
    }

    /** Look up shows by Apple id, in one call. 25 ids came back in 0.28 s when measured. */
    fun lookup(ids: List<String>, country: String): DirectoryResult<List<PodcastShow>> {
        val clean = ids.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return DirectoryResult.Ok(emptyList())
        val url = "https://itunes.apple.com/lookup?id=${clean.joinToString(",")}" +
            "&country=${country.lowercase()}&entity=podcast"
        return showsFrom(url)
    }

    /**
     * The feed URL for an Apple collection id.
     *
     * Apple's chart feed carries a collection id and no feed, so a show opened from a chart has no
     * address to read until the lookup gives it one. No storefront is passed: the id is global and
     * the default answer is the feed URL.
     */
    fun resolveFeedUrl(id: String): DirectoryResult<String?> {
        if (id.isBlank()) return DirectoryResult.Ok(null)
        val url = "https://itunes.apple.com/lookup?id=${encode(id)}&entity=podcast"
        return when (val found = showsFrom(url)) {
            is DirectoryResult.Ok ->
                DirectoryResult.Ok(found.value.firstOrNull { it.id == id }?.feedUrl ?: found.value.firstOrNull()?.feedUrl)
            is DirectoryResult.Failed -> found
        }
    }

    /** The storefront's ranked shows. `limit` works up to 100. */
    fun topShows(country: String, limit: Int = CHART_LIMIT): DirectoryResult<List<PodcastShow>> {
        val url = chartUrl(country, limit, "podcasts.json")
        return when (val chart = chartFrom(url)) {
            is DirectoryResult.Ok -> DirectoryResult.Ok(chart.value.map { it.toShow() })
            is DirectoryResult.Failed -> chart
        }
    }

    /** The storefront's trending episodes. */
    fun trendingEpisodes(country: String, limit: Int = CHART_LIMIT): DirectoryResult<List<TrendingEpisode>> {
        val url = chartUrl(country, limit, "podcast-episodes.json")
        return when (val chart = chartFrom(url)) {
            is DirectoryResult.Ok -> DirectoryResult.Ok(
                chart.value.mapNotNull { item ->
                    TrendingEpisode(
                        episodeId = item.id,
                        showId = SHOW_ID_IN_URL.find(item.url.orEmpty())?.groupValues?.get(1),
                        title = item.name,
                        showName = item.artistName,
                        imageUrl = artworkAt(item.artworkUrl100, 200),
                    )
                },
            )
            is DirectoryResult.Failed -> chart
        }
    }

    private fun chartUrl(country: String, limit: Int, file: String): String =
        "https://rss.applemarketingtools.com/api/v2/${country.lowercase()}" +
            "/podcasts/top/${limit.coerceIn(1, CHART_LIMIT)}/$file"

    private fun showsFrom(url: String): DirectoryResult<List<PodcastShow>> = withBody(url) { body ->
        val response = runCatching { json.decodeFromString<SearchResponse>(body.decodeToString()) }.getOrNull()
            ?: return@withBody DirectoryResult.Failed(
                DirectoryResult.Reason.BAD_RESPONSE,
                if (body.looksLikeMarkup()) "body was not json" else "unexpected json",
            )
        DirectoryResult.Ok(response.results.mapNotNull { it.toShow() })
    }

    private fun chartFrom(url: String): DirectoryResult<List<ChartItem>> = withBody(url) { body ->
        val envelope = runCatching { json.decodeFromString<ChartEnvelope>(body.decodeToString()) }.getOrNull()
            ?: return@withBody DirectoryResult.Failed(
                DirectoryResult.Reason.BAD_RESPONSE,
                if (body.looksLikeMarkup()) "body was not json" else "unexpected json",
            )
        DirectoryResult.Ok(envelope.feed.results)
    }

    /** Runs the request and turns every way it can fail into a reason the caller can act on. */
    private fun <T> withBody(url: String, block: (ByteArray) -> DirectoryResult<T>): DirectoryResult<T> {
        val body = try {
            http.get(url)
        } catch (e: HttpFailure) {
            val throttled = e.status == 403 || e.status == 429
            return DirectoryResult.Failed(
                if (throttled) DirectoryResult.Reason.THROTTLED else DirectoryResult.Reason.UNAVAILABLE,
                e.message,
            )
        } catch (e: IOException) {
            return DirectoryResult.Failed(DirectoryResult.Reason.UNAVAILABLE, e.message)
        } catch (e: Exception) {
            return DirectoryResult.Failed(DirectoryResult.Reason.BAD_RESPONSE, e.message)
        }
        if (body.isEmpty()) {
            return DirectoryResult.Failed(DirectoryResult.Reason.BAD_RESPONSE, "empty body")
        }
        return block(body)
    }

    private fun ByteArray.looksLikeMarkup(): Boolean =
        decodeToString().trimStart().take(80).startsWith("<")

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    @Serializable
    private data class SearchResponse(
        val resultCount: Int = 0,
        val results: List<ShowDto> = emptyList(),
    )

    @Serializable
    private data class ShowDto(
        val collectionId: Long? = null,
        val collectionName: String? = null,
        val artistName: String? = null,
        val feedUrl: String? = null,
        val artworkUrl600: String? = null,
        val artworkUrl100: String? = null,
        val trackCount: Int? = null,
        val primaryGenreName: String? = null,
        val genres: List<String>? = null,
        val country: String? = null,
    ) {
        fun toShow(): PodcastShow? {
            val id = collectionId?.toString() ?: return null
            val name = collectionName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val art = artworkUrl600 ?: artworkUrl100
            return PodcastShow(
                id = id,
                title = name,
                author = artistName?.trim()?.takeIf { it.isNotEmpty() },
                imageUrl = artworkAt(art, 600),
                feedUrl = feedUrl?.trim()?.takeIf { it.isNotEmpty() },
                episodeCount = trackCount,
                primaryGenre = primaryGenreName ?: genres?.firstOrNull(),
            )
        }
    }

    @Serializable
    private data class ChartEnvelope(val feed: ChartFeed = ChartFeed())

    @Serializable
    private data class ChartFeed(
        val results: List<ChartItem> = emptyList(),
        val updated: String? = null,
        val country: String? = null,
    )

    @Serializable
    private data class ChartItem(
        val id: String = "",
        val name: String = "",
        val artistName: String = "",
        val artworkUrl100: String? = null,
        val url: String? = null,
        val genres: List<ChartGenre> = emptyList(),
    ) {
        fun toShow(): PodcastShow = PodcastShow(
            id = id,
            title = name,
            author = artistName.takeIf { it.isNotBlank() },
            imageUrl = artworkAt(artworkUrl100, 600),
            primaryGenre = genres.firstOrNull()?.name,
        )
    }

    @Serializable
    private data class ChartGenre(val genreId: String? = null, val name: String? = null)

    companion object {
        /** Apple documents 1..200 but podcast search answers with at most 100. */
        const val SEARCH_LIMIT = 100
        const val CHART_LIMIT = 100

        private val ARTWORK_SIZE = Regex("""\d+x\d+bb\.\w+$""")
        private val SHOW_ID_IN_URL = Regex("""/id(\d+)""")

        /**
         * The same artwork at the size the layout needs.
         *
         * mzstatic serves any square size in the path, and the extension is free: the chart hands
         * out `100x100bb.png`, and `600x600bb.jpg` on the same path answers with a JPEG. JPEG
         * because the same 600 px image measured 118 KB as `.jpg` and 470 KB as `.png`.
         */
        fun artworkAt(url: String?, size: Int): String? {
            val value = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return ARTWORK_SIZE.replace(value, "${size}x${size}bb.jpg")
        }
    }
}
