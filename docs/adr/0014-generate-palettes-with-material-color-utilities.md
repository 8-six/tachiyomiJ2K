---
id: 0014-generate-palettes-with-material-color-utilities
type: adr
status: accepted
scope: repo
updated: 2026-12-22
supersedes: none
superseded_by: none
---

# 0014 Generate palettes with material-color-utilities

Date: 2026-12-22. Accepted by the owner on 2026-12-22.

## Context

The owner asked for Appearance settings that pick a palette style (Tonal Spot, Vibrant, Expressive
and others) and a Material color specification. Compose Material 3 has no public way to build a
color scheme from a seed color.

## Decision

- Add `com.materialkolor:material-color-utilities` to `:core:designsystem`. It is the color math of
  `material-kolor` and depends only on the Kotlin standard library.
- Do not add `material-kolor` itself: it pulls in a Material 3 alpha.
- The default palette style keeps each theme's own colors. A picked style grows the scheme from the
  theme's primary color, or from the system accent with dynamic color.

## Consequences

- One new dependency, checked by `:app:checkReleaseApkSize`.
- The library offers the 2021 and 2025 specifications only.
