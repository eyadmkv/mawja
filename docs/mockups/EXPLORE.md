# Explore: the mockup, and what it is built from

Two frames at 412 x 915 dp: the screen, and the sheet a long press opens. `screen4.html` and
`screen5.html`, rendered from `gen_explore.py`, sharing `style.css` with the podcast screens.

## What the screen is

`docs/SCREENS.md` asks for chips for genre, language and country, sorted by popularity, with a long
press opening the station sheet. That is what the frames show, in the app's own parts:

- **Three picker chips**, one per dimension, each showing its current value: `النوع: الكل`,
  `اللغة: العربية`, `البلد: الكل`. A chip set to something is filled `primaryContainer`; a chip left
  on الكل stays on `surfaceContainerHigh`. Tapping one opens the same picker sheet the country
  control on Home already uses: a search field that opens expanded, then the list. No new sheet
  pattern.
- **The list is the station row the app already draws**, `StationListItem`: 56dp artwork, name,
  `stationMeta` under it ("MP3 · 128 kbps · EG"), the star, the overflow. No new row type, so
  Explore cannot drift from Home.
- **Sort** is one pill in the section row: `الأكثر استماعًا`, then `الأعلى تقييمًا`, then `أبجديًا`,
  which are the directory's `clickcount`, `votes` and `name` orders.
- **Long press opens the station sheet** (`screen5`): a `ModalBottomSheet` with a drag handle, the
  station as its header, then play, favourite and share, and report as a quiet row under a divider.
- **No search field on the screen.** Search lives in the top bar, so Explore carries the same
  search icon Home does and opens the same screen.
- **The bar shows four tabs here** because this mockup is Explore arriving with its own screen. The
  podcast screens show three until then; a tab that opens search would lie about itself.

## What is deliberately not in it

- **Set alarm.** `docs/DESIGN_SYSTEM.md` lists it among station actions, but the alarm is M7 and
  does not exist, so the sheet does not pretend it does.
- **Station website.** The directory publishes `homepage`, so the row can be built, but it is not
  in `docs/SCREENS.md`'s action list and nothing in this milestone needs it.
- **A report glyph.** The app has no icon for it, so report is a text row rather than an
  approximate icon. If he wants it as a row with a glyph, that glyph has to be drawn first.

## The rows are real

The stations, their names, codecs, bitrates and countries come from the directory the app uses,
asked for Arabic-language stations sorted by click count. `fetch_station_art.py` downloads the logos
they publish, and the frames exercise all three artwork tiers `StationArtwork` implements:

- square artwork, cropped: Nogoum FM, Arab Mix Drama, Radio Aswat, Radio Nasaem
- a wordmark, letterboxed on `surfaceContainerLowest`: OM Kalthom, 1000 x 749
- no usable logo, so the wave mark on a tonal tile: إذاعة القرآن الكريم من القاهرة (its logo URL
  fails at the source), Mosaique FM, Radio Hits 88.2 Cairo

Radio Aswat's tile is the WordPress icon because that is the favicon the directory publishes for
it. That is not a mistake in the frame; it is why the artwork component has a curated-mark tier
above the directory's own logo.

## Fixed on the way here

- **The font path was wrong.** `style.css` asked for `../../core/ui/...`, which from
  `docs/podcasts/mockups/` resolved to `docs/core/...` and loaded nothing, so the approved podcast
  screens were rendered in a fallback Arabic face rather than the app's Noto Sans Arabic. The
  stylesheet now sits in `docs/mockups/`, where the same relative path is correct, and every screen
  is re-rendered.
- **Two tab glyphs were approximations.** The house and the magnifier in the bar were hand-drawn
  stand-ins; they are now `ic_home` and `ic_search_radio` path for path, with `ic_pause` and
  `ic_check` corrected the same way.
