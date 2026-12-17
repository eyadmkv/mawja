# Podcasts: the directory, the data, and its limits

Researched and measured on 17 December 2026 against the live services, for M5. Everything below
was observed, not recalled: the probe scripts fetched the endpoints and nearly 200 real feeds, and the
numbers are what came back.

## The decision

| Need | Source | Why |
|---|---|---|
| Find shows | iTunes Search API, `media=podcast&entity=podcast` | Keyless, free, returns the RSS `feedUrl` for every show we saw |
| Browse shows | Apple Marketing Tools charts, `top/{n}/podcasts.json` per storefront | Keyless, free, one call gives a country's ranked shows |
| Browse new episodes | Apple Marketing Tools charts, `top/{n}/podcast-episodes.json` | Same, and it is the only keyless "what is new" surface |
| Episodes of a show | The publisher's RSS feed | Apple's episode index is incomplete and stale (measured below) |
| Playback URL | `<enclosure url>` in the feed | Apple's `episodeUrl` is a tracking chain we do not need |

Rejected:

- **Podcast Index.** Its API requires an `AuthKey` and a `SecretKey` per caller
  (<https://podcastindex-org.github.io/docs-api/>), which means an application and a credential
  wall before the first version ships. It is the better index, and the natural upgrade if Apple's
  search ever fails us, but not for M5.
- **Apple's episode entity for episode lists.** See "Lookup" below: it returns a slice, sometimes
  months out of date.
- **Any paid directory** (Listen Notes, Podchaser, Taddy): out of scope by the free-tiers-only rule.

## iTunes Search API

`https://itunes.apple.com/search?term=&media=podcast&entity=podcast&country=eg&limit=50`

Measured fields on a show result: `collectionId`, `collectionName`, `artistName`, `feedUrl`,
`artworkUrl600` (and 100/60/30), `genres`, `genreIds`, `primaryGenreName`, `trackCount`,
`releaseDate`, `country`, `collectionViewUrl`, `contentAdvisoryRating`.

Limits that shaped the design:

1. **Apple documents `limit` as 1..200, but podcast search returns at most 100.** Asking for 200
   returned `resultCount: 100` on four different terms. So one query is one page of at most 100
   shows.
2. **There is no `offset`.** Apple's parameter list has no paging parameter, so "load more" cannot
   exist. The search screen shows one page and stops; refinement is by changing the term.
3. **`country` picks the storefront, and the storefront changes the answers.** The same term
   `بودكاست` returned different shows in `eg`, `sa`, `ae`, `us` and `gb`. The app's existing
   country setting should drive podcast search and charts, exactly as it drives radio.
4. **Arabic matching is done server-side and is good.** `أبجورة` and `ابجورة` both found
   `بودكاست أبجورة`; `فِنجان` with a kasra found `فنجان`. A typo (`الدهيح` for `الدحيح`) returned
   nothing, which is the honest limit: folding helps, spelling still matters.
5. **Rate limit is "approximately 20 calls per minute (subject to change)"**, and Apple asks for
   caching. We measured 25 sequential searches in 11.9 s (about 2/s) all returning 200, so the
   limit is not a hard per-second gate, but the client should still keep one request in flight,
   cache, and back off on 403 rather than treating the documented number as the real ceiling.
6. **Genre browse works through `attribute=genreIndex`.** `term=News&attribute=genreIndex&country=eg`
   returned news shows; `term=Education` in `sa` returned El Daheeh and other education shows.
   Ordering is relevance, not popularity, so the charts stay the popularity surface.
7. **`lang` is `en_us` or `ja_jp` only.** It does not translate anything for us; Arabic names come
   from the storefront data itself.

## Lookup

`https://itunes.apple.com/lookup?id=<id>,<id>,...&entity=podcast&country=eg`

- **Batch ids work.** 25 chart ids in one call returned 25 shows, all with `feedUrl`, in 0.28 s.
  That is what makes a chart screen affordable: one chart call plus one lookup, not 25.
- **`entity=podcastEpisode` is not an episode list.** It returns a capped slice: The Daily came
  back with 44 episodes against 73 items in its feed, and فنجان with 200 against 364. On freshness
  Apple is usually right — across nine shows from the Egyptian chart its newest episode matched the
  feed's newest, and only one (a 2010 archive) was 40 days behind — so the limit is coverage, not
  staleness. Either way, an episode list read from Apple would silently lose the back catalogue.
  Episodes come from RSS.

## Apple Marketing Tools charts

`https://rss.applemarketingtools.com/api/v2/{cc}/podcasts/top/{n}/podcasts.json`
`https://rss.applemarketingtools.com/api/v2/{cc}/podcasts/top/{n}/podcast-episodes.json`

- `n` works from 1 to 100. Per-country. No key.
- Each result carries `id`, `name`, `artistName`, `artworkUrl100`, `genres[]`, `url` — **no
  `feedUrl`**, so a chart screen needs the batch lookup above to become playable.
- Genre-scoped paths (`.../top/25/comedy.json` and six other slugs) all return
  `{"status":404,"error":"Not Found"}`. There is no genre-filtered chart; genre browsing goes
  through `genreIndex` search instead.
- The episode chart's `url` contains both ids (`.../id1456108932?i=1000807684278`), which is how we
  can open the show for a trending episode without another call.

## Artwork

- mzstatic thumbnail URLs take any square size in the path: `100x100bb`, `200x200bb`, `600x600bb`
  all return 200 for both search and chart URLs. The extension is not tied to the source:
  the chart hands out `.../100x100bb.png`, and `600x600bb.jpg` on the same path returns a JPEG.
- **Ask for `.jpg`.** The same artwork at 600 was 118 KB as `.jpg` and 470 KB as `.png`. On a phone
  in Egypt on mobile data that difference is the whole point of choosing a size.
- Apple's terms describe artwork and previews as promotional content for promoting store content
  (iTunes Search API documentation, Legal section). So: **use Apple's artwork for browsing, and
  switch to the publisher's own `<itunes:image>` once the feed is read.** The feed image is the
  publisher's asset at the publisher's size, it costs Apple nothing, and it is the same picture the
  show actually ships.

## RSS: what 189 real feeds did

Corpus: 90 feeds from iTunes search results across Arabic and English terms, then the full top 100
of the Egyptian storefront (99 shows with a feed). Every fetch used a plain `Mawja/<version>`
User-Agent.

**Health.** The 90 search-derived feeds were all 200, UTF-8 and well-formed RSS. The Egyptian top
100 was not: two shows had dead feeds, both still listed by Apple.

| Show | Status | Body |
|---|---|---|
| كلام من لهب | 404 | an HTML error page, 2,877 bytes |
| المُصْحَـفْ المُـرَتَّـل: مشاري راشد العفاسي | 404 | 9 bytes of plain text |

So a stale catalog entry is a real, reachable state on the browse screen: a chart row whose feed is
gone. It needs a stated error ("تعذّر تحميل حلقات هذا البودكاست") and it must not crash the screen.

**Size.** This is the number that dictates the parser.

| Show | Feed bytes | Items |
|---|---|---|
| موسوعة الكتب الصوتية | 13,114,572 | 2,000 |
| All Ears English Podcast | 7,284,519 | 2,880 |
| The Mel Robbins Podcast | 5,789,638 | 471 |
| فنجان مع عبدالرحمن أبومالح | 4,869,966 | 364 |

A 13 MB feed is 13 MB of someone's data allowance. Parsing it in one `DOM` on the main thread is
not an option: pull-parse, cap items, and cache.

**Duration.** `<itunes:duration>` came in three shapes across 40 Arabic feeds:

| Shape | Count | Example |
|---|---|---|
| `h:mm:ss` | 7,201 | `1:02:33` |
| seconds | 801 | `3753` |
| `mm:ss` | 45 | `12:40` |

Three feeds in the wider sample had no `<itunes:duration>` at all. Missing duration is normal, not
an error: Media3 reports the real duration when the episode is prepared.

**Dates.** `<pubDate>` is RFC 822 in both observed forms: numeric offset (5,785 items) and `GMT`
(2,508). No ISO 8601 appeared in any RSS `pubDate`; ISO appears only in Atom feeds.

**Other fields, and how loose they are.**

- `<itunes:explicit>`: `false` 7,543, `no` 347, `true` 50, `yes` 9, `clean` 1. Parse it as a set of
  truthy strings, not a boolean.
- `<itunes:type>`: `episodic` 30 feeds, `serial` 7. Serial shows want newest-first reading too, but
  it is worth knowing.
- `<language>`: `ar` 25, missing 14, `en` 1. Missing is normal.
- No sampled feed had an item without `<enclosure>` or without `<title>`, but both are cheap to
  guard, and the parser contract treats them as skippable rather than fatal.
- Encoding: every feed decoded as UTF-8; three declared no encoding at all. The contract still
  falls back to windows-1256 for Arabic if a body fails UTF-8, because older Arabic hosts exist.

## Caching and cost

- Charts: cache per country for 6 hours. They are ranked lists, not live data.
- Search: keep the last query's result in memory for the session; do not re-query on back
  navigation.
- Feeds: conditional GET with `If-None-Match` / `If-Modified-Since` when the host gives us an ETag
  or Last-Modified, plus a 30-minute freshness window. An episode list that is half an hour old is
  fine; re-downloading 5 MB to learn nothing is not.
- Artwork: Coil's disk cache, keyed by URL. Ask for the size the layout needs (56–92 dp in rows,
  248 dp in the player) rather than always 600.

## What this means for M5

1. Browse = charts (popularity, per country) + search (term, and genre via `genreIndex`).
2. A show page always reads its feed; it never trusts Apple's episode list.
3. The parser is a streaming pull parser with a hard byte cap and an item cap, and every field has
   a stated fallback (see `FEED_PARSER_CONTRACT.md`).
4. A dead feed is a normal UI state with its own message, not an exception.
5. Artwork: Apple for browsing, the publisher's for the show and the player.
