<img src="docs/icon.png" width="96" alt="Mawja">

# Mawja · موجة

An internet radio app for Android, Arabic first and English too, built for my family and my portfolio. No ads, no accounts, no tracking, nothing to buy.

**Latest release: 1.1.0**, 21 December 2026. [Download the APK](https://github.com/eyadmkv/mawja/releases/latest). Sideload it; the app is not on any store.

<p>
  <img src="docs/screenshots/home.png" width="150" alt="Home: the most listened to stations in Egypt">
  <img src="docs/screenshots/explore.png" width="150" alt="Explore: filter by genre, language and country">
  <img src="docs/screenshots/podcasts.png" width="150" alt="Podcasts: the most listened to in Egypt">
  <img src="docs/screenshots/now-playing.png" width="150" alt="A station playing, with its artwork and the wave">
  <img src="docs/screenshots/sleep-timer.png" width="150" alt="The sleep timer's dial">
</p>

There is a longer version of all this on [my site](https://eyadmkv.vercel.app/mawja).

## What it does

Stations come from [Radio Browser](https://api.radio-browser.info/), the community-run directory, so the list is what people actually listen to rather than a shortlist someone picked. You can filter by genre, language or country, sort by listeners, votes or name, and paste a stream URL to add a station the directory does not have.

The Egyptian Radio stations (البرنامج العام, البرنامج الثقافى ودراما إف إم, الشرق الاوسط and صوت العرب) play in the app's own player with the screen off, instead of handing you to the broadcaster's page in a browser.

Podcasts are searched and browsed in Arabic, and you can subscribe, download episodes over Wi-Fi to listen offline, resume where you stopped, change the speed, and read the publisher's transcript when there is one.

The player takes its colours from the artwork, has a sleep timer with a dial, and comes with the media notification, the lock screen and headset buttons.

The interface is Arabic first: written in Arabic, with English written beside it rather than translated into it. Arabic reads right to left, with the transport controls mirrored so the skip arrows and the chevrons point the way the text reads; English reads left to right. The phone decides which one you get, and on Android 13 and up the app appears in the system's per-app language settings. A phone in any other language gets Arabic, which is what the app is.

There is a home screen widget in 4×2 and 2×2, so play and pause never need the app open, and Android Auto shows the station list and your favourites on the car screen.

Favourites can be dragged into order and swiped away with undo. Backup writes favourites, subscriptions, downloads and settings into one JSON file and restores it in one go or refuses it whole. The theme is light, dark, AMOLED, or whatever the system is doing. In the build from the releases page, the app checks for a new release once a day and installs it when you say so.

## Stack
Kotlin · Jetpack Compose · Material 3 1.5 · Media3 · Navigation 3 · Hilt · Room · DataStore · Retrofit · Coil

**minSdk 30 (Android 11)** · targetSdk 37

## Build

You need JDK 17 or newer, and the Android SDK with platform 37.2 and build-tools 37.0.0.

```
./gradlew :app:assembleGithubDebug
```

The APK lands in `app/build/outputs/apk/github/debug/`. Unit tests run with
`./gradlew testGithubDebugUnitTest`. A release build needs a keystore; without one the module still
configures and debug builds still work.

### Two builds of one app

`github` is the build the releases page carries: it has the in-app updater. `store` is the same app
for Huawei AppGallery and Samsung Galaxy Store, where an app that installs its own updates is
refused, so that build has neither the update check nor the install-packages permission. Both use
the same package name and the same signing key, so a store install replaces a sideloaded one.

```
./gradlew :app:assembleStoreRelease
```

The store flavour is the only one that changes anything: the updater's classes are dropped from it,
and `app/src/store/AndroidManifest.xml` removes the permission and the file provider the updater
used. CI builds both and fails if the store APK ever carries either of them.

## Docs
| File | What’s in it |
|---|---|
| [PRD](docs/PRD.md) | Goals, features, acceptance criteria |
| [Design system](docs/DESIGN_SYSTEM.md) | Color, type, shape, motion, components |
| [Screens](docs/SCREENS.md) | Layouts, sheets, menus, states |
| [Architecture](docs/ARCHITECTURE.md) | Modules, data flow, playback |
| [Data sources](docs/DATA_SOURCES.md) | Station and podcast APIs |
| [Roadmap](docs/ROADMAP.md) | Milestones |

## Privacy

No accounts, no ads, no analytics. Favourites and settings stay on the device. [PRIVACY.md](PRIVACY.md)
lists the servers the app talks to, what each of them sees, and how to have anything deleted. The
same policy, in both languages, is at <https://eyadmkv.vercel.app/mawja/privacy>, which is what the
privacy row in Settings opens.

## Licence

MIT, see [LICENSE](LICENSE).

## Credits

Station data from [Radio Browser](https://api.radio-browser.info/), a free community-run directory. The bundled fonts are Roboto Flex and Noto Sans Arabic, both under the SIL Open Font License 1.1; the licences are in [licenses](licenses).
