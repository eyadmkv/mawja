package com.eyadmkv.mawja.core.podcast

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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
    /** Performs a GET and returns the body, throwing on any failure. */
    fun get(url: String): ByteArray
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
    fun search(term: String, country: String, limit: Int = SEARCH_LIMIT): List<PodcastShow> {
        val trimmed = term.trim()
        if (trimmed.isEmpty()) return emptyList()
        val url = buildString {
            append("https://itunes.apple.com/search?")
            append("term=").append(encode(trimmed))
            append("&media=podcast&entity=podcast")
            append("&country=").append(country.lowercase())
            append("&limit=").append(limit.coerceIn(1, SEARCH_LIMIT))
        }
        return decodeShows(http.get(url))
    }

    /**
     * Browse a genre. Apple has no genre-scoped chart, so this is search with `attribute=genreIndex`
     * and an English genre name, which is what its index matches on.
     */
    fun browseGenre(genre: String, country: String, limit: Int = SEARCH_LIMIT): List<PodcastShow> {
        val trimmed = genre.trim()
        if (trimmed.isEmpty()) return emptyList()
        val url = buildString {
            append("https://itunes.apple.com/search?")
            append("term=").append(encode(trimmed))
            append("&media=podcast&entity=podcast&attribute=genreIndex")
            append("&country=").append(country.lowercase())
            append("&limit=").append(limit.coerceIn(1, SEARCH_LIMIT))
        }
        return decodeShows(http.get(url))
    }

    /** Look up shows by Apple id, in one call. 25 ids came back in 0.28 s when measured. */
    fun lookup(ids: List<String>, country: String): List<PodcastShow> {
        val clean = ids.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return emptyList()
        val url = "https://itunes.apple.com/lookup?id=${clean.joinToString(",")}" +
            "&country=${country.lowercase()}&entity=podcast"
        return decodeShows(http.get(url))
    }

    /** The storefront's ranked shows. `limit` works up to 100. */
    fun topShows(country: String, limit: Int = CHART_LIMIT): List<PodcastShow> {
        val url = "https://rss.applemarketingtools.com/api/v2/${country.lowercase()}" +
            "/podcasts/top/${limit.coerceIn(1, CHART_LIMIT)}/podcasts.json"
        return decodeChart(http.get(url)).map { it.toShow() }
    }

    /** The storefront's trending episodes. */
    fun trendingEpisodes(country: String, limit: Int = CHART_LIMIT): List<TrendingEpisode> {
        val url = "https://rss.applemarketingtools.com/api/v2/${country.lowercase()}" +
            "/podcasts/top/${limit.coerceIn(1, CHART_LIMIT)}/podcast-episodes.json"
        return decodeChart(http.get(url)).mapNotNull { item ->
            val showId = SHOW_ID_IN_URL.find(item.url.orEmpty())?.groupValues?.get(1)
            TrendingEpisode(
                episodeId = item.id,
                showId = showId,
                title = item.name,
                showName = item.artistName,
                imageUrl = artworkAt(item.artworkUrl100, 200),
            )
        }
    }

    private fun decodeShows(bytes: ByteArray): List<PodcastShow> {
        val response = runCatching { json.decodeFromString<SearchResponse>(bytes.decodeToString()) }.getOrNull()
            ?: return emptyList()
        return response.results.mapNotNull { it.toShow() }
    }

    private fun decodeChart(bytes: ByteArray): List<ChartItem> {
        val envelope = runCatching { json.decodeFromString<ChartEnvelope>(bytes.decodeToString()) }.getOrNull()
        return envelope?.feed?.results.orEmpty()
    }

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
        @SerialName("updated") val updated: String? = null,
        @SerialName("country") val country: String? = null,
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
