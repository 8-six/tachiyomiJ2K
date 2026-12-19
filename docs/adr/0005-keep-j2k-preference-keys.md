---
id: 0005-keep-j2k-preference-keys
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0005 Keep J2K preference keys and backup field numbers

Date: 2026-12-16. Decided by the owner in the product spec (principle 4).

## Context

Users move from J2K to Tachi with a backup (`.tachibk`) or with the old `tachiyomi.db`. Backups
carry preferences by key and entries by protobuf field number. Source and extension preferences are
stored under the keys the extension chose. New names would break restores in both directions and
make extension settings disappear.

## Decision

- Preference keys, their types and defaults follow J2K (`PreferenceKeys.kt` and
  `PreferencesHelper.kt` of `master` and `feat/novel-support`). Enums are stored by name, as in J2K.
  The J2K preference parity table in `:core:preferences` lists them and its test fails on a missing
  or changed key.
- Backup protobuf field numbers (`@ProtoNumber`) and `BackupConst` flags stay the J2K ones. A backup
  made by Tachi restores in J2K, and a J2K backup restores in Tachi with a report of skipped items.
- Persisted integers stay J2K integers (for example the DNS-over-HTTPS provider numbers and the
  extension installer modes 0, 1, 2).
- A key is removed only by an ADR (see [0002](0002-remove-flaresolverr.md)); old values in a backup
  are then ignored, never an error.
- New Tachi-only settings get new keys; they never reuse a J2K key with another meaning.

## Consequences

- Some keys keep J2K's odd names (`refresh_teacking_meta`, `pref_*_key`). Do not rename them.
- Every preference change touches the parity table and its test.
- Backup and legacy-import tests use synthetic J2K fixtures for each conversion.
