# Podcast feed parser: the contract

M5 reads two kinds of input: Apple's JSON (search and charts) and the publisher's RSS. This
document is the contract for the second one. It exists because the feed is the only part of the
data we do not control, and the difference between a podcast app and a crash is what the parser
does with the fifth feed it meets.

The evidence behind each rule is in `DATA_AND_FEEDS.md`; the numbers quoted here come from that
probe of 190 live feeds.

## Shape of the thing

```
FeedParser.parse(stream: InputStream, source: FeedSource) : FeedResult
```

- **Streaming pull parser** (`XmlPullParser`), never a DOM. The largest feed measured was 13.1 MB
  with 2,000 items; building a tree of that on a phone is how an app dies quietly.
- **Off the main thread.** Parse on `Dispatchers.IO`; the screen shows a skeleton meanwhile.
- **Never throws.** Every failure is a value in `FeedResult`, because a dead feed is a state the
  browse screen must render (two of the Egyptian top 100 shows had 404 feeds).
- **Deterministic.** Same bytes in, same `Feed` out, whatever the host did with whitespace.

## Limits (hard, enforced by the parser)

| Limit | Value | Why |
|---|---|---|
| Max downloaded bytes | 10 MB | The 13.1 MB feed is over it; abort with `FeedTooLarge` rather than eat the data |
| Max items kept | 500 newest | Nobody scrolls to episode 1,400, and each item costs memory. Newest by date, not first in the file: a feed that appends to the end would otherwise keep the oldest 500 |
| Max characters per element | 32,768 | One 20 KB show note times a thousand items is how a parser runs a phone out of memory |
| Max description characters | 2,000 | Publishers ship 20 KB show notes; we render text, not articles |
| Max item title characters | 300 | A title that long is a paragraph, not a title |
| Read timeout | 15 s connect, 30 s total | The slowest feed measured took 1.94 s; beyond 30 s the host is broken |
| Redirects | 5 | Enough for feedburner-style hops, not a loop |
| Max XML depth | 32 | Guards against entity-expansion tricks |

Also: `Accept: application/rss+xml, application/xml;q=0.9, */*;q=0.5`, gzip accepted,
`User-Agent: Mawja/<version> (+https://github.com/eyadmkv/radio)`. No host in the sample behaved
differently for our User-Agent, but identifying ourselves is the polite default and the cost is
zero.

## Output model

```kotlin
data class PodcastShow(
    val id: String,            // Apple collectionId when we have it, else the feed URL
    val title: String,         // never blank
    val author: String?,
    val description: String?,  // plain text, HTML stripped
    val imageUrl: String?,     // publisher artwork, absolute https URL
    val language: String?,     // BCP-47-ish as published, not normalised
    val explicit: Boolean,
    val type: ShowType,        // EPISODIC or SERIAL
    val episodes: List<PodcastEpisode>,
    val fetchedAt: Instant,
    val etag: String?,
    val lastModified: String?,
)

data class PodcastEpisode(
    val id: String,            // stable: see the identity ladder
    val showId: String,
    val title: String,         // never blank
    val description: String?,  // plain text, capped
    val publishedAt: Instant?, // null when the date is unusable
    val duration: Duration?,   // null when unknown; Media3 fills it on prepare
    val audioUrl: String,      // absolute
    val mimeType: String?,     // "audio/mpeg" etc, when declared
    val sizeBytes: Long?,      // enclosure length, when it is a number
    val imageUrl: String?,     // item artwork, else show artwork
    val episodeNumber: Int?,   // <itunes:episode>
    val seasonNumber: Int?,    // <itunes:season>
)
```

## Field mapping, with the fallback ladder

Each field is resolved top-down. The first rung that yields a non-blank value wins. No rung throws.

**Show title**
1. `<channel><title>`
2. `<channel><itunes:title>`
3. The name Apple gave us for this show (we already hold it from the browse screen)
4. `"بودكاست"` — never blank, because a blank title is a broken row

**Show author**
1. `<itunes:author>` → 2. `<channel><author>` → 3. `<itunes:owner><itunes:name>` → 4. null

**Show image**
1. `<itunes:image href>` → 2. `<image><url>` → 3. the first item's `<itunes:image href>`
→ 4. Apple's `artworkUrl600` we arrived with → 5. null (the artwork component draws a letter tile)

**Show description**
1. `<itunes:summary>` → 2. `<description>` → 3. `<content:encoded>` → 4. null. HTML stripped, capped.

**Episode title**
1. `<title>` → 2. `<itunes:title>` → 3. `"حلقة"` plus the date, or `"حلقة"` alone. Never blank, never
   the URL.

**Episode identity (the thing resume and "played" state hang on)**
1. `<guid>` text, trimmed. `isPermaLink` is ignored; the text is the identity either way.
2. `<itunes:episodeGuid>` (Podcasting 2.0 feeds)
3. `<link>`
4. A stable hash of the enclosure URL (SHA-256, first 16 bytes, hex)
5. **No enclosure URL → the item is dropped**, because an episode we cannot play is not an episode.

**Episode audio URL**
1. `<enclosure url>` → 2. `<media:content url>` where `type` starts with `audio/`
→ 3. `<link>` when it ends in a known audio extension (`.mp3`, `.m4a`, `.aac`, `.ogg`, `.opus`)
→ 4. drop the item. Resolve relative URLs against the feed URL, and upgrade `http` to `https`
   only when the host serves https (probe once, remember the answer per host; many streams are
   http-only and forcing https breaks them).

**Episode date**
1. `<pubDate>` as RFC 822 → 2. `<pubDate>` as ISO 8601 (some feeds cheat) → 3. `<dc:date>`
→ 4. `<itunes:...>` absent, so null. **The weekday is dropped and the date retried when the two
contradict each other**, because publishers get the weekday wrong and `java.time` refuses the whole
date when they do, which would throw away a perfectly good date. A null date sorts last and renders without a date; it is not
   an error. **A date more than 24 h in the future is clamped to `fetchedAt`** rather than trusted,
   because a wrong clock on a publisher's server must not put an episode above the newest one for
   a month.

**Episode duration**
1. `<itunes:duration>` as `h:mm:ss` (7,201 of the measured items) → 2. as `mm:ss` (45)
→ 3. as whole seconds (801) → 4. as fractional seconds → 5. `<media:content duration>` (seconds)
→ 6. null. **Null is a first-class value**: the row shows no duration, and the player fills the real
   one from Media3 when the episode is prepared. Never show `0:00` for an unknown duration.

**Episode number / season**
`<itunes:episode>` and `<itunes:season>` when they parse as positive integers, else null. Used to
label the row ("الحلقة ٢٧٢"), never to sort.

**Explicit**
Truthy set: `true`, `yes`, `explicit`, `1`. Falsy set: `false`, `no`, `clean`, `0`, anything else.
Measured values in the wild: `false`, `no`, `true`, `yes`, `clean`. Case-insensitive.

**Show type**
`<itunes:type>`: `serial` → SERIAL, `episodic` → EPISODIC, anything else or absent → EPISODIC.

## Text handling

- Decode HTML entities once (`&amp;`, `&#39;`, `&nbsp;`) and CDATA as text. `&amp;amp;` appears in
  real feeds; decoding twice is a bug, so decode exactly once.
- Strip tags from descriptions to plain text: drop `<script>`/`<style>` content entirely, turn
  `<br>` and `</p>` into a newline, collapse runs of blank lines, trim.
- Preserve Arabic exactly: no normalisation, no letter folding, no stripping of diacritics for
  display. (Folding belongs in *search*, where `ArabicText` already does it, not in storage.)
- Trim whitespace, collapse internal runs of spaces in titles only.

## Character encoding

1. Honour the XML declaration's `encoding`.
2. Honour a UTF-8 BOM.
3. If neither, try UTF-8 strictly.
4. If that fails and the feed claims or looks Arabic, retry as windows-1256.
5. Otherwise Latin-1, so the text is ugly but the feed still opens.
Every measured feed was UTF-8 and three declared nothing; the fallbacks exist for the older Arabic
hosts, and are cheap.

## Ordering, dedupe, and the "new episode" question

- Sort by `publishedAt` descending, nulls last. Stable within equal timestamps by feed order.
- Dedupe by episode id, keeping the first occurrence (feeds do repeat items).
- Do not re-sort by episode number: some shows publish in the "wrong" order on purpose.
- The feed's own `<lastBuildDate>` is metadata for our cache, not a signal for the UI.

## Failure taxonomy

Every case maps to a value the UI already knows how to render.

| Result | Cause | UI |
|---|---|---|
| `Ok(feed)` | parsed, ≥1 playable item | the show page |
| `NotAFeed` | body is HTML, or the root element is not `rss`/`feed` | "تعذّر تحميل حلقات هذا البودكاست" + retry. Measured case: a 404 returning an HTML page |
| `FeedTooLarge` | over 10 MB | same message; the show is still browsable from Apple's data |
| `EmptyFeed` | parsed, zero playable items | "لا حلقات بعد" |
| `Unreachable` | timeout, DNS, TLS, 4xx/5xx | offline banner if the device is offline, else the retry message |
| `Offline` | no network, cache exists | the cached episodes with the offline banner |
| `Malformed` | XML error after the root element | **partial success**: keep the items parsed before the error. A truncated feed still has episodes |

`Malformed` is the one that matters: a feed cut off mid-download should show the 40 episodes it
did contain, not an error page.

## Atom

Some publishers serve Atom. It is out of M5's measured corpus (all 190 feeds were RSS 2.0), but the
parser accepts it with the same ladder: `<entry>` as the item, `<id>` as identity,
`<link rel="enclosure">` as audio, `<published>`/`<updated>` as the date (ISO 8601), `<summary>` as
the description. If a feed has neither `<item>` nor `<entry>`, it is `NotAFeed`.

## Test fixtures

Each fixture is a small XML file in `core/network/src/test/resources/feeds/`, with the expected
result asserted in `FeedParserTest`. The first four are transcriptions of real shapes we saw; the
rest are deliberate damage, marked as such.

| Fixture | Case | Expected |
|---|---|---|
| `rss_minimal.xml` | channel + one item, enclosure, no itunes namespace | parses, 1 episode, duration null |
| `rss_durations.xml` | four items with `h:mm:ss`, `mm:ss`, seconds, fractional seconds | durations 3753 s, 760 s, 3753 s, 3753 s |
| `rss_dates.xml` | `+0000` offset, `GMT`, ISO 8601, missing | three dates parsed, fourth null, null sorts last |
| `rss_explicit_values.xml` | `false`, `no`, `true`, `yes`, `clean` | false, false, true, true, false |
| `rss_no_guid.xml` | items without guid | identity from enclosure URL hash, stable across two parses |
| `rss_relative_enclosure.xml` | `url="/audio/1.mp3"` | resolved against feed URL |
| `rss_http_enclosure.xml` | plain `http` audio on an http-only host | kept as http, played (many Arabic streams are http) |
| `rss_no_enclosure.xml` | one item with no enclosure, one with | 1 episode; the unplayable item is dropped, not an error |
| `rss_html_in_text.xml` | CDATA descriptions with tags, `&amp;`, `&nbsp;` | plain text, entities decoded once, newlines kept |
| `rss_duplicate_guids.xml` | same guid twice | 1 episode |
| `rss_future_date.xml` | pubDate 40 days ahead | clamped to fetch time, sorts first but not absurdly |
| `rss_atom.xml` | Atom with `rel="enclosure"` | parses as 1 episode with ISO date |
| `html_error_page.xml` | a 404 HTML page | `NotAFeed`, no exception |
| `truncated.xml` | feed cut mid-item | `Malformed` with the items before the cut |
| `windows1256.xml` | Arabic bytes, no declaration, `windows-1256` in the declaration | correct Arabic text, not mojibake |
| `huge_feed.xml` | 800 generated items, generated in the test | 500 kept, newest first |
| `rss_no_title.xml` | item with no title | title is "حلقة", never blank |
| `rss_bad_duration.xml` | `N/A` and `1:2:3:4` | both durations null |
| `rss_media_content.xml` | `media:content` audio with a duration, and a video-only item | 1 episode, 1830 s, the video dropped |
| `rss_channel_image.xml` | `<image><url>` and no `itunes:image` | show image from the channel |
| `rss_episode_numbers.xml` | `itunes:episode`, `itunes:season` | 272 and 4 |
| `rss_bad_ampersand.xml` | a raw `&` in the second item | `Malformed`, first item kept |
| `rss_opml.xml` | an OPML file | `NotAFeed` |
| `rss_empty_enclosure.xml` | `url=""` | `EmptyFeed` |
| `rss_same_audio_two_guids.xml` | two guids, one audio file | 2 episodes: identity is the guid, not the URL |

## The directory's failures

Apple fails differently from a feed and the app answers differently, so the client returns a value
too rather than throwing:

| Result | Cause | What the app does |
|---|---|---|
| `Ok(list)` | it answered | show the list, including an empty one |
| `Failed(THROTTLED)` | 403 or 429 | back off, keep the cached screen, do not retry in a loop |
| `Failed(UNAVAILABLE)` | network or host failure | offline banner if the device is offline, else retry |
| `Failed(BAD_RESPONSE)` | HTML instead of JSON, empty body, unexpected shape | retry, and treat it as Apple's bad day rather than the user's |

## What this contract deliberately does not do

- No transcripts, no chapters, no chapter images (Podcasting 2.0 fields are read past, not stored).
- No `podcast:value` / payment tags. Nothing in M5 spends money.
- No feed auto-discovery from a website URL. Custom feed URLs are M6.
- No refresh scheduling inside the parser; the repository decides when to fetch.
