---
id: 0010-keep-tachiyomi-identity
type: adr
status: accepted
scope: app
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0010 Keep the Tachiyomi application identity

Recorded in the project rules since the bootstrap of `next`.

## Context

Icon packs, launchers and extensions find the app by its application id and launcher activity.
Extensions also load against the app's own classes.

## Decision

- The release application id stays `eu.kanade.tachiyomi`, with the launcher activity
  `eu.kanade.tachiyomi.ui.main.MainActivity` and the Tachiyomi launcher icons. Debug and nightly
  builds add `.debug` and `.nightly`.
- The visible app name is **Tachi**.
- The extension `Source` API stays compatible with J2K extensions.

## Consequences

- J2K 1.8.1 uses its own package (`eu.kanade.tachiyomi.j2k`), so it can stay installed beside Tachi
  as the reference on a test phone.
- Changing the id or the activity would break icon packs and existing shortcuts.
