---
id: compose-m3-expressive
type: rule
status: active
scope: repo
updated: 2026-12-23
---

# Compose, Material 3 Expressive and UI state

Load [material3-expressive](../../.agents/skills/material3-expressive/SKILL.md) before you design,
animate or review UI. Tachi uses its **compact and thin** style: read its `compact-thin.md` first
and finish with its review checklist. Load the matching `m3-*` skill for one topic's parameters, and
[compose-performance](../../.agents/skills/compose-performance/SKILL.md) before you write a
composable, a lazy list or a state-reading modifier. The Material 3 Expressive guide for this app is
[m3-expressive-reference.md](../references/m3-expressive-reference.md).

## Look and behavior

- Match TachiyomiJ2K's layout and behavior first. Apply Material 3 Expressive where J2K has no
  stronger answer. Record each deliberate difference in
  [j2k-divergences.md](../references/j2k-divergences.md).
- Expressive: springs from `MaterialTheme.motionScheme` (the standard scheme, for the compact style;
  no `tween` or `spring` numbers for component motion), shapes from the theme shape scale,
  containment, emphasized type. Check motion and transitions too, and fix small inconsistencies in
  the screens you touch.
- A screen takes its components from `core/ui`, which follow the app's settings (corners, motion,
  haptics). When a component moves there, add the raw one to `RawComponentRule` in
  `tools/ktlint-rules`, which then rejects it in `app` and `feature`. A justified exception carries
  `@file:Suppress("ktlint:tachi:raw-component")` with its reason.
- Use Material 3 components and theme tokens. No hard-coded colors outside `core/designsystem`.
- A bottom sheet opens with `TachiSheetHeader` or a tab row, never with a section label.

## State, UDF and ViewModels

- The UI state is one immutable `data class` per screen, annotated `@Immutable` when it holds
  collections.
- The UI sends events (`onEvent(XEvent)`). The ViewModel applies them with a pure reducer
  (`XUiState.reduce(event)`). Test the reducer with plain JUnit tests.
- The ViewModel exposes `StateFlow<XUiState>`, never a `MutableStateFlow`.
- `XScreen` reads the ViewModel with `collectAsStateWithLifecycle()` and calls `XContent(state,
  onEvent)`.
- `XContent` has no ViewModel, no flows and no side effects. Tests and previews call it directly.
- No business logic in composables. A ViewModel, use case or repository owns it.

## Compose

- Every public composable that emits UI takes `modifier: Modifier = Modifier` as its first optional
  parameter, and applies it to the root only.
- Add a `@Preview` for each `XContent`. Previews call `TachiTheme(dynamicColor = false)`.
- Screen-level composables (`*Screen`, `*Content`) take only stable parameters. CI checks this from
  the Compose compiler reports. Add a type to `config/compose-stability.conf` only when it is
  immutable.
- Touch targets are at least 48 dp. Every icon button and image has a content description, or
  `contentDescription = null` when it is decorative.

## Strings and localization

- Every user-visible string goes in `res/values/strings.xml`. No literals in composables.
- Add each new string in English and Brazilian Portuguese (`values-pt-rBR`). Translators own every
  other locale: do not edit them by hand.
- Use plurals and format arguments, never string concatenation.

## Accessibility

- Test with TalkBack, font scale 1.3 and 2.0, and both themes.
- Use semantic roles (`Role.Button`, `selectable`, `toggleable`) so the screen reader announces
  state.
- Contrast follows the Material 3 color roles. Do not lower it.

## Screenshots

A new screen gets Roborazzi baselines in light, dark, font scale 1.3 and pt-BR. Look at the PNGs you
record before you commit them. See [testing.md](testing.md).
