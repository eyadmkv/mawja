# Roadmap

Status as of 1.0.3, 18 Dec 2026. Order follows the owner's decisions, not the original plan. Podcasts moved ahead of the release work at his request on 17 Dec.

Everything below that a build can prove is built and in main. What is left at the bottom is left for one reason each, and every one of those reasons is the same kind: it cannot be proved here.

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

## Left

- [ ] **M6 Cast and alarm.** Both were deferred out of M4 and are still deferred, for the same reason. Cast needs the Cast SDK, a media route button, a session and a receiver app, and a real second screen to test against. Alarm needs the exact-alarm permission, a receiver that survives reboot, and a notification channel that still exists in the morning. Its failure mode is a radio that does not wake you, so it does not ship untested.
- [ ] **TalkBack read through every screen.** It needs a phone with a screen reader on, and a person listening.
- [ ] **Performance pass:** cold start, list scrolling, and the player's memory while a station plays. Real numbers need the real device.
- [ ] **Store screenshot set**, made with ceorkm/aso-shots: headlines written first, one style chosen from its eighteen, three directions for the first screen, then the full set built in HTML and exported at Google Play sizes with no alpha. It needs real screenshots of the finished app from his phone, because its own rule is that the app's UI is never redrawn by AI, and it needs Playwright and Chromium installed at that point to do the export.
- [ ] **A signed build to keep, with the signing key backed up somewhere he can recover it.** The key exists and every release so far is signed with it. Where the backup lives is his call.
- [ ] **The five-second test** on Home and the store screens. It needs a person who has never seen the app, looking at it for five seconds.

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
