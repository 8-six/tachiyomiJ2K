---
id: 0016-offer-tracker-covers-in-the-editor
type: adr
status: accepted
scope: feature/manga
updated: 2026-12-22
supersedes: none
superseded_by: none
---

# 0016 Offer tracker covers in the details editor

Decided by the owner, who asked for J2K's volume covers from MangaBaka in the edit sheet.

## Context

`:core:track` already reaches MangaBaka and the other trackers for tracking and details sync. The
editor did not use them: it only took a picture from the device.

## Decision

- Opening the editor asks the work's trackers, and the anonymous ones when the settings allow it, for
  details and every cover (`TrackMetadataSync.lookup`). Nothing is saved until Save.
- MangaBaka (`api.mangabaka.org`) returns every volume, season and other cover, filtered by the
  safe-only cover setting.
- `:feature:manga` declares `EntryMetadata`; `:app` implements it over `:core:track`.
- No new dependency.

## Consequences

- Opening the editor sends the work's title to MangaBaka when the work has no linked tracker and
  anonymous trackers are on, and image requests go to the hosts that serve the covers.
