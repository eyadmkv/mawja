# Product Requirements

## 1. Problem
Popular radio apps are full of banner ads, unrelated promotions and crowded grids. Listeners want to tap a station and hear it.

## 2. Goals
- Hear a station within 2 taps of opening the app.
- Personal project for me, my family and my portfolio; not published on any app store.
- Free: no ads, in-app purchases, accounts or analytics SDKs.
- Feel native and modern on Android 11 and later.

**Non-goals (v1):** FM tuner hardware, recording, social features, our own backend, iOS.

## 3. Users
- Daily listener: same few stations, often Quran, news, sport or music.
- Explorer: browses by country, language or genre.
- Arabic-first user: needs correct RTL and Arabic search.

## 4. Features
P0 = first release, P1 = next, P2 = later.

| ID | Feature | P | Done when |
|---|---|---|---|
| F1 | Home: recents, favorites, top in country | P0 | Cached content shows offline |
| F2 | Country selection | P0 | Defaults from device locale, no location permission; user can change it |
| F3 | Search by name, tag, language | P0 | Results 300 ms after typing stops (network time excluded); Arabic alef/hamza variants match in local results |
| F4 | Playback in background | P0 | Survives screen off and app swipe while playing |
| F5 | Media notification, lock screen, headset buttons | P0 | Play, pause, next/previous favorite work |
| F6 | Mini player and Now Playing | P0 | Shows ICY song title when the stream sends it |
| F7 | Favorites | P0 | Add, remove with undo, reorder |
| F8 | Sleep timer | P0 | Presets and custom; fades out in the last 10 s |
| F9 | Themes: system, light, dark, AMOLED, dynamic | P0 | Changes apply without restart |
| F10 | Recover from broken streams | P0 | 3 retries with backoff, then clear error with Retry |
| F11 | Add custom stream URL | P1 | Validated by test playback |
| F12 | Home screen widget | P1 | Play/pause last station |
| F13 | Android Auto | P1 | Browse favorites and recents |
| F14 | Backup: export/import favorites (JSON) | P1 | Round-trip is lossless |
| F15 | Alarm: wake to a station | P2 | Falls back to system tone if offline |
| F16 | Podcasts | P2 | Search, subscribe, resume position |

## 5. Quality bar
- Cold start under 1.5 s on a mid-range Android 11 phone
- Audio starts under 3 s on good Wi-Fi
- No crashes in a full day of playback on family phones
- APK under 15 MB
- TalkBack works on every screen; touch targets 48 dp or larger
- Data-saver option: prefer lower bitrate streams on mobile data

## 6. Permissions
INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, POST_NOTIFICATIONS (13+), WAKE_LOCK. Nothing else in v1.

## 7. Risks
| Risk | Mitigation |
|---|---|
| Dead or wrong stations in the directory | Hide broken, retry, let user add own URL |
| Many streams are plain HTTP | Allow cleartext for playback; API calls stay HTTPS |
| Station names and logos belong to their owners | Show directory data only; honor removal requests; never copy another app’s assets |
| Battery managers kill playback | Proper media foreground service; in-app help |

## 8. Open questions
- Final app name and package ID
- License, if the repo is public

## 9. Distribution
Signed APK from GitHub Releases, installed by hand. No store listing.

Google’s developer verification for sideloaded apps starts rolling out worldwide in January 2027. A free limited distribution account (no government ID, up to 50 devices) covers family use: register the package name and signing key.
