package com.eyadmkv.mawja.core.podcast

import java.time.Duration
import java.time.Instant

/**
 * A podcast show as the app knows it.
 *
 * [id] is Apple's collection id when the show came from the directory, and the feed URL when it did
 * not, so a show always has a stable identity even before its feed has been read.
 */
data class PodcastShow(
    val id: String,
    val title: String,
    val author: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val language: String? = null,
    val explicit: Boolean = false,
    val type: ShowType = ShowType.EPISODIC,
    val feedUrl: String? = null,
    val episodeCount: Int? = null,
    val primaryGenre: String? = null,
)

/** `<itunes:type>`. Serial shows are meant to be heard in order; episodic ones in any order. */
enum class ShowType { EPISODIC, SERIAL }

/**
 * One episode.
 *
 * [duration] is null when the feed did not say, which is normal (three of the feeds measured had no
 * `<itunes:duration>` at all). A null duration renders as no duration and is filled from the media
 * player once the episode is prepared; it is never shown as `0:00`.
 */
data class PodcastEpisode(
    val id: String,
    val showId: String,
    val title: String,
    val audioUrl: String,
    val description: String? = null,
    val publishedAt: Instant? = null,
    val duration: Duration? = null,
    val mimeType: String? = null,
    val sizeBytes: Long? = null,
    val imageUrl: String? = null,
    val episodeNumber: Int? = null,
    val seasonNumber: Int? = null,
    /**
     * The transcripts the publisher shipped for this episode, from `podcast:transcript`. Usually
     * more than one: the same transcript as SRT for timings and as plain text for reading. An empty
     * list is normal and means the episode has no transcript, which the player states plainly.
     */
    val transcripts: List<TranscriptRef> = emptyList(),
)

/**
 * One transcript file as the feed points at it. [mimeType] is what the publisher declared, which is
 * sometimes wrong or missing, so the reader sniffs the body as well.
 */
data class TranscriptRef(
    val url: String,
    val mimeType: String? = null,
    val language: String? = null,
)

/** A parsed feed: the show, its episodes newest first, and what the cache needs to revalidate it. */
data class PodcastFeed(
    val show: PodcastShow,
    val episodes: List<PodcastEpisode>,
    val etag: String? = null,
    val lastModified: String? = null,
    val fetchedAt: Instant = Instant.now(),
    val truncated: Boolean = false,
)

/**
 * What the parser needs to know that the feed may not say: where it came from, and the show's
 * identity and artwork as the directory gave them, so a feed with a blank `<title>` or no image
 * still produces a usable show.
 */
data class FeedSource(
    val feedUrl: String,
    val showId: String? = null,
    val fallbackTitle: String? = null,
    val fallbackImageUrl: String? = null,
    /**
     * What an episode with no title of its own is called. Supplied by the app, in its own language,
     * because the parser is pure Kotlin and has no resources to read.
     */
    val fallbackEpisodeTitle: String? = null,
)
