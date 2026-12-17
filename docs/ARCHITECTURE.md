# Architecture

## Modules
```
:app
:core:model      pure Kotlin
:core:data       repositories
:core:network    Retrofit, Radio Browser
:core:database   Room
:core:datastore  settings
:core:playback   Media3 service
:core:ui         theme, shared components
:feature:home, :explore, :search, :favorites, :player, :settings
```
Feature modules never depend on each other; `:app` wires navigation.

## UI layer
- One immutable `UiState` per screen as `StateFlow`.
- One-time effects through a buffered `Channel`.
- Screens are stateless composables below the route level.

## Data
- Room is the source of truth for favorites, recents and cached stations.
- Directory cache refreshes after 24 h or on pull.
- Network and database errors map to domain errors in repositories.

## Playback
- `MediaLibraryService` + ExoPlayer; UI talks to it through `MediaController`.
- `mediaPlaybackType` foreground service; audio focus and “becoming noisy” handled.
- ICY metadata → song title.
- Include the HLS module for `.m3u8` streams.
- Sleep timer lives in the service so it survives the UI closing.

## Android version notes
| Feature | Android 11 behavior |
|---|---|
| Dynamic color (12+) | brand scheme |
| Predictive back (13+) | normal back |
| Notification permission (13+) | not needed |
| Splash screen (12+) | `core-splashscreen` |
| Blur (12+) | scrim only |

## Versions
Pin in `gradle/libs.versions.toml`. Checked December 2026: Compose 1.13.1, Material3 1.5.0, Navigation3 1.2.2, Media3 1.11.1.
Pick the latest stable Kotlin, AGP, Hilt, Room and compile/target SDK when scaffolding.

## Testing
Unit tests for repositories and ViewModels, Compose UI tests for player and favorites, manual run on an Android 11 device or emulator.
