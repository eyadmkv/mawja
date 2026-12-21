# Mawja · موجة

An Arabic internet radio app for Android, built for my family and my portfolio. Live stations, Arabic podcasts, and nothing to buy: no ads, no accounts, no tracking.

## What's in it

- **Radio from the open directory.** Stations come from [Radio Browser](https://api.radio-browser.info/), the community-run directory, so the list is what people actually listen to rather than a shortlist someone picked. Filter by genre, language or country, sort by listeners, votes or name, and paste a stream URL to add a station the directory does not have.
- **The Egyptian Radio stations.** البرنامج العام, البرنامج الثقافى ودراما إف إم, الشرق الاوسط and صوت العرب play in the app's own player, with the screen off, instead of handing you to the broadcaster's page in a browser.
- **Podcasts.** Search and browse Arabic shows, subscribe, download episodes over Wi-Fi and listen offline, resume where you stopped, change the speed, and read the publisher's transcript when there is one.
- **A player that gets out of the way.** Colours taken from the artwork, a sleep timer with a dial, the media notification, the lock screen and headset buttons, and an interface that is right to left all the way through, transport controls included.
- **A home screen widget** in 4×2 and 2×2, so play and pause never need the app open.
- **Android Auto.** The station list and your favourites, from the car screen.
- **Favourites** you can drag into order, and swipe away with undo.
- **Backup.** Favourites, subscriptions, downloads and settings in one JSON file, restored in one go or refused whole.
- **Themes.** Light, dark, AMOLED, or follow the system.
- **Arabic first.** The app is written in Arabic and laid out RTL, not translated into it afterwards.
- **Updates from inside the app.** It checks the latest release once a day and installs it when you say so.

## Stack
Kotlin · Jetpack Compose · Material 3 1.5 · Media3 · Navigation 3 · Hilt · Room · DataStore · Retrofit · Coil

**minSdk 30 (Android 11)** · targetSdk 37

## Download
The current release is **1.0.9**, 19 December 2026: [mawja-1.0.9.apk](https://github.com/eyadmkv/mawja/releases/latest). It is the signed release build, shrunk with R8, about 7 MB. Sideload it; there is no store listing. Every version and what changed in it is on the [releases page](https://github.com/eyadmkv/mawja/releases).

Screenshots and the long version: https://eyadmkv.vercel.app/mawja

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
No accounts, no ads, no analytics. Favourites and settings stay on the device. [PRIVACY.md](PRIVACY.md) lists the servers the app talks to and what each of them sees.

## Credits
Station data from [Radio Browser](https://api.radio-browser.info/), a free community-run directory. The bundled fonts are Roboto Flex and Noto Sans Arabic, both under the SIL Open Font License 1.1; the licences are in [licenses](licenses).

## Licence
There is no licence file yet. The source is public so it can be read, but it is not offered under an open-source licence until I choose one.

## Status
Shipped. The newest release is 1.0.9, and [docs/ROADMAP.md](docs/ROADMAP.md) says what is still open: the performance pass and the store screenshots, both of which need the phone in my hand.
