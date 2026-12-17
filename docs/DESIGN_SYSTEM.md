# Design System

Material 3 Expressive, `androidx.compose.material3:material3:1.5.0`.

## Principles
1. Sound first: playing state is always visible and one tap away.
2. Expressive where it matters (play button, player, favorites), calm in lists.
3. One thumb: primary actions in the bottom half.

## Theme
```kotlin
MaterialExpressiveTheme(
    colorScheme = scheme,
    motionScheme = MotionScheme.expressive(),
    typography = RadioTypography,
    shapes = RadioShapes,
    content = content,
)
```

## Color
- Android 12+: dynamic color (default, user can turn off).
- Android 11: brand scheme below. Seed `#6750F2`, Tonal Spot.
- AMOLED: dark scheme with `background` and `surface` set to `#000000`.
- Never hardcode colors in composables.

| Role | Light | Dark |
|---|---|---|
| primary | `#5E5791` | `#C7BFFF` |
| onPrimary | `#FFFFFF` | `#2F295F` |
| primaryContainer | `#E4DFFF` | `#463F77` |
| onPrimaryContainer | `#1A1249` | `#E4DFFF` |
| secondary | `#5F5C71` | `#C8C3DC` |
| onSecondary | `#FFFFFF` | `#302E41` |
| secondaryContainer | `#E5DFF9` | `#474459` |
| onSecondaryContainer | `#1B192C` | `#E5DFF9` |
| tertiary | `#7B5265` | `#ECB8CE` |
| onTertiary | `#FFFFFF` | `#482537` |
| tertiaryContainer | `#FFD8E8` | `#613B4D` |
| onTertiaryContainer | `#301121` | `#FFD8E8` |
| error | `#BA1A1A` | `#FFB4AB` |
| onError | `#FFFFFF` | `#690005` |
| errorContainer | `#FFDAD6` | `#93000A` |
| onErrorContainer | `#410002` | `#FFDAD6` |
| background | `#FCF8FF` | `#141318` |
| onBackground | `#1C1B20` | `#E5E1E9` |
| surface | `#FCF8FF` | `#141318` |
| onSurface | `#1C1B20` | `#E5E1E9` |
| surfaceVariant | `#E5E1EC` | `#47464F` |
| onSurfaceVariant | `#47464F` | `#C9C5D0` |
| outline | `#78767F` | `#928F99` |
| outlineVariant | `#C9C5D0` | `#47464F` |
| surfaceContainerLowest | `#FFFFFF` | `#0E0E13` |
| surfaceContainerLow | `#F7F2FA` | `#1C1B20` |
| surfaceContainer | `#F1ECF4` | `#201F25` |
| surfaceContainerHigh | `#EBE6EF` | `#2A292F` |
| surfaceContainerHighest | `#E5E1E9` | `#35343A` |
| inverseSurface | `#313036` | `#E5E1E9` |
| inverseOnSurface | `#F4EFF7` | `#313036` |
| inversePrimary | `#C7BFFF` | `#5E5791` |

## Typography
M3 type scale, one variable font for Latin (Roboto Flex) and one for Arabic (Noto Sans Arabic), bundled with the app.

| Use | Style |
|---|---|
| Station name, Now Playing | headlineMediumEmphasized |
| Screen title | headlineSmall |
| Section header | titleMediumEmphasized |
| Station row | titleMedium |
| Metadata | bodyMedium |
| Chips, buttons | labelLarge |

Arabic: add 2 sp line height; no letter spacing.

## Shape
| Token | Radius | Use |
|---|---|---|
| extraSmall | 4 dp | menu inner items |
| small | 8 dp | chips |
| medium | 12 dp | station art |
| large | 16 dp | cards, menus |
| extraLarge | 28 dp | sheets, mini player |
| full | circle | play button (morphs to rounded square while playing) |

## Spacing
4, 8, 12, 16, 24, 32 dp. Screen margin 16 dp. Station grid: adaptive, min 104 dp.

## Motion
Use `MaterialTheme.motionScheme` specs, not hand-picked durations.
- **Spatial** (position, size, shape): springs that may overshoot.
- **Effects** (color, alpha): no overshoot.

| Interaction | Animation |
|---|---|
| Mini player → Now Playing | shared element on art and title, drag to follow finger |
| Play / pause | shape morph + icon crossfade |
| Press on button group | pressed item widens, neighbors compress |
| Favorite | scale spring + haptic |
| Buffering | `LoadingIndicator` |
| Playing station in list | 3-bar equalizer, paused when not visible |
| Menu open | scale and fade from anchor |
| Screen change | fade through; predictive back on supported versions |

When system animations are off, replace movement with an instant change or a fade.

## Components
| Need | Component |
|---|---|
| Bottom navigation | `ShortNavigationBar` (rail on wide screens) |
| Player actions | `ButtonGroup` |
| Contextual toolbar | `HorizontalFloatingToolbar` |
| Sheets | `ModalBottomSheet` with drag handle, predictive back |
| Menus | `DropdownMenu` expressive groups with leading icons |
| Lists | segmented list items |
| Feedback | `Snackbar` with Undo |
| Refresh | `PullToRefreshBox` with `LoadingIndicator` |

Check each API’s opt-in status when adding it.

## Sheets
- Station actions: play, favorite, share. No report: the owner does not want one, so there is no
  row for it and no glyph for it.
- Sleep timer: 15, 30, 45, 60 min, custom.
- Country and filter pickers: search field, opens expanded.
- Rules: one sheet at a time; dismiss by drag, scrim or back; respect navigation bar insets.

## Accessibility
- Contrast 4.5:1 for text, 3:1 for icons and controls.
- Every icon button has a label; a station card reads as one item.
- Layouts work at 200% font size and in RTL.

## Signal accent
The one orange. It marks the single control that makes sound, and nothing else.

| Token | Light | Dark |
|---|---|---|
| signal | `#F46E13` | `#FF8A3D` |
| onSignal | `#1C1B20` | `#1C1B20` |

- Ink on signal measures 5.78:1 in the light scheme, so the glyph on the play button is ink, never white (white on the light signal is 2.96:1 and fails).
- The signal means live and running: it covers the play/pause control and an active sleep timer, and nothing else. Where those two sit on one screen, play/pause takes the signal and the running timer shows its remaining time in the accent as text rather than a second orange object.
- The remaining time in the player bar is ordinary text, never the accent, so it does not compete with the play button.
- Never use it for: favourite stars, live or status chips, equalizers, navigation icons, badges, links, section headers, borders, or any icon accent inside the navigation set. Those read from `primary`, `primaryContainer`, or `onSurfaceVariant`.
- One signal object per screen. If a second one appears, the second one is wrong.
