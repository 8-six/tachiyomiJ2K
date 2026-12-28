---
name: compose
description: Tachi's own Compose components, theme values and screenshot tests. Use when creating, editing or reviewing a composable, a screen, a sheet, a dialog, an animation or a screenshot test.
---

Tachi looks like J2K: **compact**, regular weight, one accent color, quick quiet motion. Find the screen on
`origin/master` first, and keep its layout and labels. The sizes, text styles and patterns already chosen are in
[`design.md`](references/design.md): read it before drawing or reviewing a list, a title, a dialog or a button.

Readers change the theme, density, corners, font and animation speed in Settings > Appearance. A value written by hand
ignores all of them. ktlint catches Material's own components, fixed gaps, fixed corners and the cover of a row with a
size of its own, and names the replacement. The rest of this skill passes the linters when it is wrong.

## Components

Look in `core/ui/.../components` before drawing anything. The KDoc of each says where it belongs. The choices that are
easy to miss:

| Need                            | Use                                                                       |
| ------------------------------- | ------------------------------------------------------------------------- |
| Page with a big title           | `TachiLargeScaffold`                                                      |
| Title of a group                | `TachiSectionTitle` in a list, `TachiGroupTitle` inside `TachiCardGroups` |
| Title elsewhere                 | `TachiHeadingText`                                                        |
| Work in a list                  | `TachiWorkRow`                                                            |
| Label on a cover                | `TachiCoverLabel` with `coverBadgeOverhang`                               |
| Top of a sheet                  | `TachiSheetHeader` or a tab row                                           |
| Row that is checked or switched | `TachiCheckRow`, `TachiRadioRow`, `TachiSwitchRow`, `TachiTriStateRow`    |
| One choice of many              | `TachiChoiceSheet`, or `TachiChoiceDialog` inside a sheet or a dialog     |
| Choice or value as a card row   | `TachiChoiceRow`, `TachiValueRow`                                         |
| Number with `−` and `+`         | `TachiStepperRow`                                                         |
| Settings few people change      | `TachiFoldRow` with `TachiFoldRows`                                       |
| Confirm what cannot be undone   | `TachiDestructiveButton`                                                  |
| Group of settings               | `TachiSettingsGroup`                                                      |
| Nothing to show                 | `EmptyState`                                                              |
| Waiting                         | `TachiLoadingIndicator`, or `TachiProgressRing` around a small control    |

A component that a second feature needs moves to `:core:ui`.

To see them all, with the colors, text styles and icons, run `tools/screenshots/design_kit.sh` and open
`build/design-kit/light.png`. A new component of `:core:ui` goes on that kit, in `DesignKitComponents.kt`, or in
`DesignKitOverlays.kt` when it opens in a window of its own. `DesignKitTest` fails while one is missing.

## Theme values

- **Sides of a screen**: `TachiTokens.ListHorizontalMargin`, or `CardMargin` for a card of a list. Any other gap goes
  through `scaled`.
- **Cover in a row**: `TachiTokens.SmallCover` or `LargeCover`.
- **Height of a row**: `heightIn(min = LocalTachiSpacing.current.rowHeight)`, so it grows with the font.
- **Text**: a `MaterialTheme.typography` style as it is, without its own `fontSize` or `fontWeight`.
- **Color**: `MaterialTheme.colorScheme`. Text over a cover uses `TachiCoverOverlay`. A new literal color goes in
  `:core:designsystem`.
- **Shape**: `MaterialTheme.shapes`, which follows the corners setting.

## Motion

- A value that moves uses `MaterialTheme.motionScheme`: a `Spatial` spec for size and position, an `Effects` spec for
  color and alpha. It already follows the animation speed, and snaps under reduced motion. A `tween`, a `spring` or an
  animation left with its default spec does neither, and then has to ask `LocalReduceMotion`.
- The rows of a list take `tachiRowMotion()`, not `animateItem()`. What opens under a row takes `tachiUnfoldEnter()` and
  `tachiFoldExit()`.
- Content that replaces other content uses `tachiFadeThrough`. Sheets, bars and counters have their own in
  `TachiTransitions.kt`.

```kotlin
// Passes the linters
animationSpec = tween(durationMillis = 300)

// Instead
animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
```

## Text and access

- Every visible word is a string resource, a count is a `pluralStringResource`, and a sentence is one resource with
  arguments.
- An icon button says what it does in `contentDescription`. An icon beside its own label has `null`.
- An error says what failed and offers the next action.

## Lists

Each `items` of a lazy list has a `key` from the data, so rows keep their state and animate when the list changes. The
key is a string or a number, because Android saves it in a `Bundle`: for a work, its source id and path joined.

## Screenshot tests

Test `XContent` with a state built by hand. Copy the setup of `MoreScreenshotTest`: it fixes the screen size and turns
`dynamicColor` off, so the image is the same on every machine.

- Capture each state the user can see: loading, empty, failed and full.
- Capture the full one again in dark, in Portuguese and with the font at 1.3.
- Record with `tools/screenshots/record.sh`, then open every new image and look for cut text, uneven margins and low
  contrast.

## Done

`tools/check.sh` prints no problem, every changed image has been looked at, and every added line has been read against
each section above.
