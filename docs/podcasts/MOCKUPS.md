# Podcast screens: the mockups and what they are built from

Three screens for M5, drawn at 412 x 915 dp (the app's own size class) from the repo's design
system, not from a fresh palette. Every colour, radius, type style and spacing value below is a
token that already exists in `docs/DESIGN_SYSTEM.md` and `core/ui/theme`; every icon is the app's
own hand-drawn set, copied path for path.

Sources in `mockups/podcasts/`: `screen1.html`, `screen2.html`, `screen3.html`, `style.css`, the
two bundled fonts, and real artwork and episode data pulled from the Egyptian storefront and the
فنجان feed. `gen_mockups.py` rebuilds the three HTML files.

## 1. بودكاست — browse and search

The entry screen for podcasts, reached from Home the way Search is.

| Element | Built from |
|---|---|
| Header | Back `IconButton` 48dp + `titleLarge` title, the Favorites and Settings header exactly |
| Search field | The station search field: 56dp tall, `extraLarge` 28dp radius, `surfaceContainerHigh`, 16sp placeholder |
| Genre chips | 32dp tall, `small` 8dp radius, selected = `primaryContainer` / `onPrimaryContainer` |
| Section header | `titleMediumEmphasized` label + the country pill from Home (48dp, 28dp radius, `surfaceContainerHigh`) |
| Show row | `StationListItem`'s anatomy: 70dp tall, 56dp artwork at `medium` 12dp, `surfaceContainerLow`, name in `titleMediumEmphasized`, publisher in `bodyMedium` on `onSurfaceVariant` |
| Subscribe | The star, the app's one save control. **Outline star** when not subscribed, **filled star in `primary`** when subscribed: the state differs by shape, not only by colour |
| Overflow | `ic_more_vert`, as on a station row |
| Player bar | `MawjaPlayerBar` unchanged |

Why rows and not a grid: the show row is the same object as a station row, so the app teaches the
pattern once. A grid would be a second way to read a list in the same app, and Home's grid already
means "stations".

The country pill is not decoration: Apple's search and charts answer per storefront, and the same
term returns different shows in `eg` and `sa`. It reuses the Home control so there is one place to
change the market.

## 2. Show page — the episodes

| Element | Built from |
|---|---|
| Header | Back + share `IconButton`s, 48dp |
| Hero | 120dp artwork at `large` 16dp, show name `headlineSmallEmphasized`, publisher and episode count `bodyMedium` on `onSurfaceVariant` |
| Subscribe | `FilledTonalButton` shape (40dp, 20dp radius) in `primaryContainer`, showing a check and متابَع once subscribed |
| Section header | `titleMediumEmphasized` + a sort control in `labelSmall` |
| Episode row | `surfaceContainerLow`, `large` 16dp radius, 4dp apart (the Favorites list rhythm), title `titleMedium` two lines, date and duration `bodyMedium` |
| Playing row | The three-bar equalizer in `primary`, the app's existing marker for what is playing |
| Player bar | Shows the episode title, with the same wave |

## 3. Episode player — the timeline

| Element | Built from |
|---|---|
| Top row | Chevron-down close + `يُشغَّل الآن` in `labelMediumEmphasized`, the radio Now Playing header |
| Artwork | 248dp at `extraLarge` 28dp, the same as radio |
| Titles | Show name `bodyMedium` on `onSurfaceVariant`, episode title `headlineMediumEmphasized` |
| Seek bar | M3 slider, 4dp track, 4dp bar thumb; elapsed and remaining in `labelSmall`. The state drawn is 42:10 played of a 2:13:05 episode, so 1:30:55 remains and the handle sits at 31.7% from the start edge |
| Controls | back 15 on the right, play 76dp, forward 30 on the left, `spacedBy` 32dp |
| Play button | `PlayPauseButton` at 76dp: `signal` fill, `MawjaSignalInk` glyph, rounded square while playing |
| Secondary | Speed chip (8dp radius, `surfaceContainerHigh`), subscribe star, share |

## Decisions in these screens

1. **The wave becomes a timeline.** The design system calls the wave the hero of Now Playing
   because radio is live and has no timeline. A podcast is a recording with a fixed length, so the
   hero of that screen is the seek bar. The wave stays where it means something: live radio, the
   player bar, and the row that is playing.
2. **Skip direction is fixed, not mirrored.** The right-hand control goes back 15 seconds and its
   arrow curls anticlockwise; the left-hand one goes forward 30 and curls clockwise. Positions
   swap for RTL, glyphs do not: a mirrored rewind arrow reads as "forward" to anyone who has used
   a player in either direction, and the number inside the glyph would then contradict the curl.
   This needs two new icons in the app's line style, drawn unmirrored, and the screen never applies
   a horizontal flip to them.
3. **The signal orange still belongs to one control.** On the player it is the 76dp play button. On
   the show page the episode rows carry plain `onSurfaceVariant` play glyphs on
   `surfaceContainerHighest`, never the signal, because the bar's button is already the one signal
   object on that screen.
4. **Numbers are Latin digits, left to right**, matching `SleepDial`'s counter ("Numbers read left
   to right even in an RTL app"). Times are `12:40` and `-2:00:25`, not `١٢:٤٠`.
5. **The player bar shows the episode title, not the show name.** It answers "what is playing".
6. **No bottom navigation in these screens, because the build does not have one yet.**
   `docs/SCREENS.md` specifies a bottom bar with Home, Explore and Favourites, but `MainActivity`
   today has no `NavigationBar`: screens are reached from Home's top bar and leave with a back
   chevron. So the mockups match what exists rather than what is planned. Where podcasts enters the
   app is an open decision (a fourth tab, or a door on Home) and these screens do not presume it.
7. **The podcast surfaces keep the system palette.** The artwork palette from M4 will tint the
   player surface when it lands; these screens assume the neutral surface and do not depend on it.

## What has to change outside the new code

These are the places where M5 touches something M4 is holding. None of them are in the mockups as
new pixels; they are the wiring behind them.

1. **An entry point, undecided.** Podcasts needs a door. The two candidates are a fourth item in
   the bottom bar once it exists, or a `mic` icon button in Home's top bar beside search. Home's top
   bar is M4's while it wires the sleep timer, so either way this is a coordinated edit. Nothing is
   built until the user picks.
2. **The star's two states, in the shared component.** `FavoriteButton` today tints one filled star,
   so saved and unsaved differ by colour alone. The same outline/filled pair these mockups use
   belongs in that component, which covers stations and shows in one change. It is shared with M4.
3. **The player and media session.** Episodes need the same service with `seekTo`, resume position
   and a speed parameter. M4 owns those files right now.
4. **Two new icons** in the app's line style: replay-15 and forward-30, drawn unmirrored.
   Everything else in the three screens already exists in `core/ui/res/drawable`.
5. **Module wiring**: `settings.gradle.kts`, `libs.versions.toml` if the parser needs a new
   dependency (it should not: `XmlPullParser` is in the platform), and the new
   `:core:podcast` / `:feature:podcasts` modules.

## A note on the milestone number

This work calls podcasts M5 because that is the order he gave it in. `docs/ROADMAP.md` still reads
M5 = Release 1.0 and M7 = alarm and podcasts, which was the order before he moved podcasts ahead of
cast and alarm. The roadmap document is out of step with him and should be updated rather than
followed; nothing in this work changes the roadmap's own milestones.
