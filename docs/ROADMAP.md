# Roadmap

Status as of 1.0.3, 18 Dec 2026. Cast, the alarm and the TalkBack read-through were cut from the roadmap on 18 Dec. Order follows the owner's decisions, not the original plan. Podcasts moved ahead of the release work at his request on 17 Dec.

Everything a build can prove is built and in main. The three left are left for one reason each, and every one of those reasons is the same kind: it cannot be proved here.

## Done

- [x] **M0 Setup:** modules, version catalog, theme, CI build.
- [x] **M1 Sound:** Media3 service, notification, one station, playing end to end.
- [x] **M2 Directory:** Radio Browser with server rotation, Room cache, Home, Search, the persistent player bar, favourites with Undo. Shipped 0.2.1-m2.
- [x] **M3 Player:** mini player, Now Playing, shared-element transitions, the real wave. Shipped 0.2.2-m3.
- [x] **M4 Daily use:** favourites with drag reorder, the sleep timer with its dial and its player button, settings, Arabic search folding, grid and list, station links and sharing, the media volume slider, the artwork palette with contrast guards. Shipped 0.3.0.
- [x] **M5 Podcasts:** shows search and browse, the show page with its episode list, episode playback with a seek bar, resume and speed, subscriptions on the device, and the shared player, notification and artwork theming. Shipped in 1.0.
  - The feed parser survives real feeds: a 10 MB cap, the newest 500 items, a field ladder per value, and a failure taxonomy that keeps what it could read. Tested against live feeds, not only fixtures.
  - Episode downloads: a control on the episode row and on the player with real progress and a working cancel; a downloads list showing what is on the phone, how much space it takes and a way to delete; offline playback through the same player and media session rather than a second one; resume for an interrupted download.
  - Downloads run on wifi by default because he pays for his data. تحميل الحلقات عبر بيانات الهاتف in settings is the deliberate override, and when it is off the app explains why rather than doing nothing, offering to download this one anyway or to open the setting.
- [x] **Explore:** chips for genre, language and country, one sort pill, the same station row Home uses. Shipped in 1.0.
- [x] **M7 The surfaces:** a custom station URL, a home screen widget, Android Auto, and backup and restore. Shipped in 1.0.
- [x] **UX law audit, every screen:** Jakob, Hick, 60-30-10, Von Restorff, aesthetic-usability, peak-end and Zeigarnik, each with a verdict and either the change or the reason it already passes. Done 17 Dec, and the findings are fixed rather than filed.
- [x] **Hierarchy work:** the squint test and the delete test on every main screen, with the fixes that came out of them.
- [x] **Accessibility, the part a build can prove:** 200% text on every screen, and contrast measured rather than assumed. Every list and sheet now clears a visible plane against the page, and a control inside a sheet carries a border because one fill step cannot separate it. The ratios are asserted in a test, not eyeballed.
- [x] **The crash and the dead end:** the palette crash on open, and the chart that opened a page with no station behind it.
- [x] **The signing key.** It stays a GitHub Actions secret on the repo, which is what signs every release, and the workflow refuses to sign with any other certificate. Decided 18 Dec.

## Left

- [ ] **Performance pass:** cold start, list scrolling, and the player's memory while a station plays. Real numbers need the real device.
- [ ] **Store screenshot set**, made with ceorkm/aso-shots: headlines written first, one style chosen from its eighteen, three directions for the first screen, then the full set built in HTML and exported at Google Play sizes with no alpha. It needs real screenshots of the finished app from his phone, because its own rule is that the app's UI is never redrawn by AI, and it needs Playwright and Chromium installed at that point to do the export.
- [ ] **The five-second test** on Home and the store screens. It needs a person who has never seen the app, looking at it for five seconds.

## Wanted next

- [ ] **Time travel:** pick a year from 2000 to 2026 and hear radio from that year. His call on 18 Dec, and he chose real archived audio over "the stations that existed then".
  - What exists: the Internet Archive has about 2 GB of إذاعة البرنامج العام from 25 January 2011 onward, 42 files, CC BY-NC-SA, playable as plain audio. Beyond that there is one 2022 Cairo 107.4 aircheck and a handful of Radio Sinai and Radio Sharm recordings from 2010 and 2011.
  - What that means: the feature ships for the years that have audio and must say plainly when a year has none. A year with nothing is a fact to show, not a bug to hide.
  - Related: the live streams are not dead, only their master manifest is picky. Measured 18 December 2026: `cdndirector.dailymotion.com` answers 403 (x-error-code E005) to curl, wget, Java's own client and node, and 200 to a browser, for the same URL with the same headers; the audio-only renditions that master lists are plain HLS any client can fetch (init and segments verified byte for byte, decoded, and not silence). Four of the authority's stations are in the app this way: البرنامج العام, البرنامج الثقافى ودراما إف إم, الشرق الاوسط and صوت العرب. The archive is a second way to hear the general programme rather than the only one. Measured again 20 December 2026, from the app's side: the master's cross-origin permission names Dailymotion's own origins only, so a page on another origin is refused and so is a page with no origin of its own, such as the data document `loadDataWithBaseURL` builds; the master's signature is minted for the client that asked for the configuration; and the rendition playlist, its init segment and its media segments all answer the app's own OkHttp with 200. The master is therefore fetched from inside a page Dailymotion itself served, by the same browser that asked for the configuration, and every attempt that fails leaves a reason behind.

## Ten rules, every screen

Standing rules for anything built or changed from 17 Dec onward. On Android the tap floor is 48dp, which is the platform's own minimum and clears the 44pt figure.

1. Every tap target is at least 48dp square, with 8dp between neighbours.
2. Body text and text fields are at least 16sp.
3. A label sits close over its own field, fields have more space between them, and groups more again.
4. Anything that takes longer than 400ms shows progress immediately, on the control that was tapped.
5. No list or menu over about seven items without grouping it.
6. Text contrast is at least 4.5:1 against its background.
7. Related settings sit together in one container.
8. The most important items go first or last, never buried in the middle.
9. The app handles the complexity: smart defaults, no busywork for the user.
10. Flows with steps show how close the user is to done.

## Known limits

- No device or emulator in the build environment, so anything about feel, haptics, real audio and the shrunk build's runtime behaviour is only proven on his phone.
- The https half of a station link needs a domain he controls and an assetlinks file on it, so only the app's own scheme works today.
