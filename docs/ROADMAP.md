# Roadmap

Order follows the owner's decisions, not the original plan. Podcasts moved ahead of the release work at his request on 17 Dec, so the numbering below reflects what is actually being built rather than the first draft.

## Done

- [x] **M0 Setup:** modules, version catalog, theme, CI build.
- [x] **M1 Sound:** Media3 service, notification, one station, playing end to end.
- [x] **M2 Directory:** Radio Browser with server rotation, Room cache, Home, Search, the persistent player bar, favourites with Undo. Shipped 0.2.1-m2.
- [x] **M3 Player:** mini player, Now Playing, shared-element transitions, the real wave. Shipped 0.2.2-m3.
- [x] **M4 Daily use:** favourites with drag reorder, the sleep timer with its dial and its player button, settings, Arabic search folding, grid and list, station links and sharing, the media volume slider, the artwork palette with contrast guards. Shipped 0.3.0.

## In progress

- [ ] **M5 Podcasts:** shows search and browse, the show page with its episode list, episode playback with a seek bar, resume and speed, subscriptions on the device, and the shared player, notification and artwork theming.
  - Landed: the feed parser, the directory client, the subscription store, the bottom bar with Home and Favourites as tab roots, and the directory query Explore needs.
  - Episode downloads: a control on the episode row and on the player with real progress and a working cancel; a downloads list showing what is on the phone, how much space it takes and a way to delete; offline playback through the same player and media session rather than a second one; resume for an interrupted download.
  - Transcripts, publisher-provided only: the `podcast:transcript` tag in an item, read forgivingly whether the file is VTT, SRT, plain text, HTML or JSON, and shown in a Transcript tab on the player with the spoken line highlighted, what is past dimmed, tapping a line to seek, and a search over the lines. Nothing in this path needs a key, an account or a paid API: the file is the publisher's own and the app only downloads and renders it. No speech recognition of any kind, on device or in the cloud, and no transcription service even on a free tier, because a free tier can start charging. An episode with no transcript says so in the tab rather than showing an empty panel.
  - Downloads run on wifi by default because he pays for his data. تحميل الحلقات عبر بيانات الهاتف in settings is the deliberate override, and when it is off the app explains why rather than doing nothing, offering to download this one anyway or to open the setting.
  - Next: the Explore screen and its tab, then the podcast screens to the approved mockups with the Podcasts tab in the same commit, then the network source and the on-device store.
  - The parser is built to survive real feeds: a 10 MB cap, the newest 500 items, a field ladder per value, and a failure taxonomy that keeps what it could read. Tested against live feeds, not only fixtures.

## Next

- [ ] **Explore:** chips for genre, language and country, one sort pill, the same station row Home uses. Approved and in progress.
- [ ] **M6 Cast and alarm:** both were deferred out of M4 because neither can be proved without hardware.
  - Cast needs the Cast SDK, a media route button, a session and a receiver app, and a real second screen to test against.
  - Alarm needs the exact-alarm permission, a receiver that survives reboot, and a notification channel that still exists in the morning. Its failure mode is a radio that does not wake you, so it does not ship untested.
- [ ] **M7 The surfaces:** a custom station URL, a home screen widget, Android Auto, and backup and restore.

## Then 1.0

- [ ] Accessibility audit: TalkBack read through every screen, 200% text, contrast checked rather than assumed.
- [ ] Performance pass: cold start, list scrolling, and the player's memory while a station plays.
- [ ] A signed build to keep, with the signing key backed up somewhere he can recover it.

## Known limits

- No device or emulator in the build environment, so anything about feel, haptics, real audio and the shrunk build's runtime behaviour is only proven on his phone.
- The https half of a station link needs a domain he controls and an assetlinks file on it, so only the app's own scheme works today.
