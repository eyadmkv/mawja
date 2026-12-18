package com.eyadmkv.mawja.core.podcast

/** Every way a feed can end. The parser never throws; a dead feed is a value the UI renders. */
sealed interface FeedResult {

    /** Parsed, with at least one playable episode. */
    data class Ok(val feed: PodcastFeed) : FeedResult

    /**
     * Parsed far enough to keep episodes, but the XML broke part way. A truncated download still has
     * the episodes it contained, so this carries them instead of throwing them away.
     */
    data class Malformed(val feed: PodcastFeed, val reason: String) : FeedResult

    /** The body was HTML, or the root element was neither `rss` nor `feed`. */
    data class NotAFeed(val reason: String) : FeedResult

    /**
     * The feed, or the lookup that was meant to find its address, could not be reached at all.
     * This is a different sentence from [NotAFeed]: the show may be perfectly fine.
     */
    data class Unreachable(val reason: String) : FeedResult

    /** Over the byte cap: the feed was not downloaded further. */
    data class FeedTooLarge(val bytes: Int, val cap: Int) : FeedResult

    /** Parsed cleanly and had nothing playable in it. */
    data object EmptyFeed : FeedResult
}

/** The hard limits the parser enforces. See docs/podcasts/FEED_PARSER_CONTRACT.md. */
data class FeedLimits(
    /** 10 MB. The largest feed measured was 13.1 MB, and it is not worth a family's data plan. */
    val maxBytes: Int = 10 * 1024 * 1024,
    /** Nobody scrolls to episode 1,400, and each item costs memory. */
    val maxItems: Int = 500,
    val maxDescriptionChars: Int = 2_000,
    val maxTitleChars: Int = 300,
    /** A date this far ahead of the fetch is treated as a broken publisher clock. */
    val maxFutureSkewHours: Long = 24,
)
