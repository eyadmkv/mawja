# Podcast screens: the mockups and what they are built from

Three screens for M5, drawn at 412 x 915 dp from the repo's design system, not from a fresh
palette. Every colour, radius, type style and spacing value below is a token that already exists in
`docs/DESIGN_SYSTEM.md` and `core/ui/theme`; every icon is the app's own hand-drawn set, copied
path for path.

Sources in `../mockups/`: `screen1.html`, `screen2.html`, `screen3.html`, `style.css`, `gen_mockups.py`
and `fetch_art.py` (which downloads the show artwork the screens use, because it belongs to the
shows and is not committed). The fonts come from the repo's own resources. The screens live in `docs/mockups/` with the Explore ones, because they share one stylesheet.

## The bottom bar, which is now part of this milestone

Podcasts joins the bar, so M5 builds the bar. `docs/SCREENS.md` already specifies it:
`ShortNavigationBar`, a rail on wide screens. Three items ship, in order:

| Tab | Icon | Note |
|---|---|---|
| الرئيسية | `ic_home` | Today's Home, unchanged |
| المفضلة | `ic_favorite` | Today's Favourites screen, promoted from a pushed screen to a tab |
| بودكاست | `ic_mic` | New |

Explore is not one of them yet. A tab labelled Explore that opens search is a tab that lies about
itself, so Explore arrives as a fourth tab in the same commit as its real screen (chips for genre,
language and country, popularity sort, long-press on a station for its sheet). The bar takes a
fourth item without a rewrite: the items are one list.

All three glyphs already exist in `core/ui/res/drawable`, so the bar needs no new artwork. The bar is
64dp, `surfaceContainer`, with a 56x30 pill in `primaryContainer` behind the selected icon, labels
at `labelMedium`, and the selected label in `primary`.

What the bar does to the screens that already exist, which is the part that is easy to underrate:

- **Favourites loses its back chevron** and becomes a tab root. Search and Settings stay pushed
  screens: they keep the chevron and the bar is not shown on them.
- **Bottom insets.** Every screen that shows the bar needs room for 64dp of bar plus the player bar
  above it. Home's list bottom padding, Favourites' list padding and the podcast lists all grow;
  the player bar itself docks above the bar instead of against the navigation inset.
- **The player bar moves.** It keeps its 8dp margins and 28dp radius, but its `navigationBarsPadding`
  becomes a padding above the nav bar, and the bar's own navigation inset goes to the nav bar.
- **Predictive back** now has a tab to return to, so a back gesture from a tab root should leave the
  app rather than do nothing.

## 1. بودكاست, the tab root

| Element | Built from |
|---|---|
| Header | `titleLarge`, no chevron, because it is a tab root |
| Search field | The station search field: 56dp tall, `extraLarge` 28dp radius, `surfaceContainerHigh`, 16sp placeholder |
| Genre chips | 32dp tall, `small` 8dp radius, selected = `primaryContainer` / `onPrimaryContainer` |
| Section header | `titleMediumEmphasized` label + the country pill from Home (48dp, 28dp radius, `surfaceContainerHigh`) |
| Show row | `StationListItem`'s anatomy: 70dp tall, 56dp artwork at `medium` 12dp, `surfaceContainerLow`, name `titleMediumEmphasized`, publisher `bodyMedium` on `onSurfaceVariant` |
| Subscribe | The star, the app's one save control: **outline** when not subscribed, **filled in `primary`** when subscribed. State differs by shape, not only colour |
| Overflow | `ic_more_vert`, as on a station row |
| Player bar | `MawjaPlayerBar`, docked above the bar |
| Bottom bar | as above, بودكاست selected |

Why rows and not a grid: the show row is the same object as a station row, so the app teaches the
pattern once. A grid would be a second way to read a list in the same app, and Home's grid already
means "stations".

The country pill is not decoration: Apple's search and charts answer per storefront, and the same
term returns different shows in `eg` and `sa`. It reuses the Home control so there is one place to
change the market.

## 2. Show page, the episodes

| Element | Built from |
|---|---|
| Header | Back + share `IconButton`s, 48dp. Pushed from the tab, so the bar stays and the chevron returns |
| Hero | 120dp artwork at `large` 16dp, show name `headlineSmallEmphasized`, publisher and episode count `bodyMedium` on `onSurfaceVariant` |
| Subscribe | `FilledTonalButton` shape (40dp, 20dp radius) in `primaryContainer`, showing a check and متابَع once subscribed |
| Section header | `titleMediumEmphasized` + a sort control in `labelSmall` |
| Episode row | `surfaceContainerLow`, `large` 16dp radius, 4dp apart (the Favorites list rhythm), title `titleMedium` two lines, date and duration `bodyMedium` |
| Playing row | The three-bar equalizer in `primary`, the app's existing marker for what is playing |
| Player bar | Shows the episode title, with the same wave |

## 3. Episode player, the timeline

| Element | Built from |
|---|---|
| Top row | Chevron-down close + share, the radio Now Playing header |
| Artwork | 248dp at `extraLarge` 28dp, the same as radio |
| Titles | Show name `bodyMedium` on `onSurfaceVariant`, episode title `headlineMediumEmphasized` |
| Seek bar | M3 slider, 4dp track, 4dp bar thumb; elapsed and remaining in `labelSmall`. The state drawn is 42:10 played of a 2:13:05 episode, so 1:30:55 remains and the handle sits at 31.7% from the start edge |
| Controls | back 15 on the right, play 76dp, forward 30 on the left, `spacedBy` 32dp |
| Action row | speed chip, sleep chip, subscribe star, share. All 40dp tall except the two 48dp icon buttons |
| Sleep chip | Opens the shared sleep sheet, the same one radio uses, and shows `ic_timer` at rest. While a timer runs the chip shows the remaining time in place of the icon, in the signal accent as text on a neutral container, which is what the design system now asks for |

## Decisions in these screens

1. **The wave becomes a timeline.** The design system calls the wave the hero of Now Playing because
   radio is live and has no timeline. A podcast is a recording with a fixed length, so the hero of
   that screen is the seek bar. The wave stays where it means something: live radio, the player bar,
   and the row that is playing.
2. **Skip direction follows the language.** The right-hand control goes back 15 seconds and the
   left-hand one forward 30, so the positions swap for RTL, and the glyphs mirror with the layout as
   well: in Arabic the rewind arrow curls to the right and the forward arrow to the left. That is his
   call, made after this note first kept the glyphs unmirrored. Neither icon carries a number, as in
   the mockup he approved, so the curl is the only thing saying which way is which. This needs two
   new icons in the app's line style, mirrored only in an RTL layout, and no screen applies a
   them.
3. **The signal orange follows the design system's current rule.** It means live and running: the
   play/pause control and an active sleep timer, and nothing else. Where both appear on one screen,
   play/pause takes the orange and the running timer shows its remaining time in the accent as text
   rather than a second orange object. So on the episode player the 76dp play button is the orange
   object and the sleep chip's `29:14` is accent text on a neutral container. On the show page the
   episode rows carry plain `onSurfaceVariant` play glyphs on `surfaceContainerHighest`, because the
   bar's button is already the one signal object there.
4. **Numbers are Latin digits, left to right**, everywhere, the sleep sheet's preset chips included:
   the chips used to take their digits from the Arabic resources and showed ٦٠/٤٥/٣٠/١٥ while the
   dial beside them showed 30. Every count string now takes an already-formatted number, so the
   digits do not change with the language. This matches `SleepDial`'s counter ("Numbers read left
   to right even in an RTL app"). Times are `42:10` and `-1:30:55`, not `٤٢:١٠`.
5. **The player bar shows the episode title, not the show name.** It answers "what is playing".
6. **The podcast surfaces keep the system palette.** The artwork palette from M4 will tint the
   player surface when it lands; these screens assume the neutral surface and do not depend on it.

## What has to change outside the new code

1. **The bottom bar and the insets around it**, as described at the top. This touches Home,
   Favourites, Search, Settings and the player bar's placement, all of which M4 is holding right now.
2. **The star's two states, in the shared component.** `FavoriteButton` today tints one filled star,
   so saved and unsaved differ by colour alone. The outline/filled pair belongs in that component,
   which covers stations and shows in one change.
3. **The player and media session.** Episodes need the same service with `seekTo`, resume position
   and a speed parameter.
4. **Two new icons** in the app's line style: replay-15 and forward-30, mirrored with the layout. Everything
   else in the three screens already exists in `core/ui/res/drawable`, including `ic_timer` for the
   sleep control, which landed with the sleep timer itself.
5. **Module wiring**: `settings.gradle.kts`, the version catalog if the parser needs a dependency (it
   should not: `XmlPullParser` is in the platform), and the new `:core:podcast` / `:feature:podcasts`
   modules.

## What changed after approval

The mockups were approved before M4 landed the sleep timer and the station links, and that work
changed one rule in `docs/DESIGN_SYSTEM.md`: the signal accent now covers an active sleep timer as
well as play/pause, with the caveat that a running timer shows its time as accent text rather than a
second orange object. Screen 3 was re-rendered to follow it, and its sleep control now uses the
app's own `ic_timer` instead of an invented moon. Nothing else in the three screens moved.

## A note on the milestone number

This work calls podcasts M5 because that is the order he gave it in. `docs/ROADMAP.md` still reads
M5 = Release 1.0 and M7 = alarm and podcasts, which was the order before he moved podcasts ahead of
cast and alarm. The roadmap document is out of step with him and should be updated rather than
followed; nothing in this work changes the roadmap's own milestones.

## 4. The episode player, with its transcript

`screen6.html` and `screen7.html`, from `gen_player.py`, sharing the same stylesheet. The player
takes its structure from the reference player he sent: artwork, the episode title with the show
under it, the scrubber with elapsed on one side and what is left on the other, the skip controls
either side of play, and one action pill at the bottom.

Three things on it come from his notes rather than the reference:

- **A segmented row: الاستماع، التفاصيل، النص.** The transcript lives there rather than on a screen
  of its own, and التفاصيل is where the show notes go, which is what most Arabic feeds actually
  publish.
- **Which episode of how many, 3 من 11, with the arrows that walk the show.** Podcasts have an
  order even though live radio does not.
- **Speed in the action pill**, beside the sleep timer, the star and share, rather than behind a
  menu. The pill is the app's own `ButtonGroup`.

Two divergences from the reference, both deliberate: play stays the signal orange rather than
white, because a white play button would break the one-colour rule, and the skips stay 15 back and
30 forward as in the mockup he already approved, not the reference's numbers.

**The transcript text is real.** It is the publisher's own file for Mr Cairo عراب الجن, an Egyptian
show whose feed carries `podcast:transcript` pointing at a Spotify-hosted SRT: 620 Arabic cues with
timings, and the frame draws the sixth of them as the line being spoken, with the five before it
dimmed. The episode title and artwork are that episode's own. Nothing in either frame is invented
text, and nothing in that path needs a key, an account or a paid service.

Measured on the way here: of 179 feeds reachable from the Egyptian chart, ten publish a transcript,
and the formats in the wild are SRT, VTT, plain text, HTML and JSON. Buzzsprout and Spotify publish
cues with timings; Spreaker publishes both an SRT and a plain text file; some publishers ship only
an HTML page. So the reader has to take all five and never break the episode when one fails.

## 5. Dark, with the surface taken from the artwork

`screen8.html` and `screen9.html` are the same two frames on the dark palette, from `style-dark.css`.
The tokens are the dark scheme in `docs/DESIGN_SYSTEM.md`; the surface, the container and the high
surface are derived from the Mr Cairo artwork the frame shows, the way the radio side derives its
surface from a station's logo: keep the hue, drop the lightness to a surface level, keep a little
saturation. The artwork's own hue here is a warm red, so the surface lands at `#1D100E` rather than a
flat grey, and the artwork sits on it instead of fighting it. The accent stays the app's primary.

Two things that break in dark, checked rather than assumed:

- **The dimmed past lines.** Grey at low alpha on a near-black surface disappears. They are drawn in
  `onSurfaceVariant` at 0.58 alpha: clearly behind the spoken line, still readable.
- **The highlighted current line.** The light frame's filled `primaryContainer` block would be the
  brightest thing on a near-black screen. In dark it is a 10% tint of the accent with the text in
  `onPrimaryContainer` and bold, so it reads as the line you are on without shouting.

The derived palette is already general in the app: `ArtworkPaletteLoader.paletteFor` takes an artwork
URL and a fallback, not a station, so an episode's artwork drives it through the same path as a
station's logo. There is no second palette path for podcasts, and the three fixes landing on the
radio side (the area floor, the accent from a different candidate, the fallback when the derived
surface lands near the signal orange) apply to the podcast player for free.
