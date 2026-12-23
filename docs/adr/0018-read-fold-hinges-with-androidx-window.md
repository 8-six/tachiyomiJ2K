---
id: 0018-read-fold-hinges-with-androidx-window
type: adr
status: draft
scope: repo
updated: 2026-12-23
supersedes: none
superseded_by: none
---

# 0018 Read fold hinges with androidx.window

Date: 2026-12-23. Draft, not yet accepted. The coordinating session reported that the owner approved the dependency;
the owner has not confirmed it on this record.

## Context

J2K widens the divider of its tablet details to a hinge that `WindowInfoTracker` reports. Tachi did
not (D-330, tech-debt row 25): the window size alone does not say where a hinge or a fold is, and
`androidx.window` was only a transitive dependency, through Compose.

## Decision

- Declare `androidx.window:window` 1.5.0, the version already resolved for the app, in `:core:ui`.
- `:core:ui` turns the window's folding features into `FoldArea`: a separating hinge or a half-opened
  fold that runs from top to bottom. `:app` provides it to the screens as `LocalFoldArea`.
- The two-pane details and the double page reader keep clear of it. Nothing else changes.
- No `window-testing`: tests implement the `FoldingFeature` interface or provide a `FoldArea`.

## Consequences

- The library was already in the release APK through Compose: the universal APK stays at 50,773 KiB and
  the arm64-v8a one at 26,289 KiB, under the 64 MiB budget of
  [ADR 0004](0004-cap-apk-size-at-64-mib.md).
- A horizontal fold is ignored.
- Update it together with Compose, which also depends on it.
