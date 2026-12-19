---
id: 0009-keep-releases-disabled
type: adr
status: accepted
scope: .github
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0009 Keep releases disabled in this repository

Decided by the owner; recorded in the project rules and the product spec (non-goals).

## Context

`nightly.yml` and `release.yml` can publish signed APKs as GitHub releases. This repository's
releases feed the in-app updater of the existing J2K app, so a Tachi release here would offer Tachi
to every J2K user as an update.

## Decision

- Both workflows run only when the repository variable `RELEASES_ENABLED` is `true`. Do not set it
  here. Maestro E2E also needs `E2E_ENABLED=true`.
- Enable releases only after Tachi moves to its own repository, on the owner's request.
- CI keeps building debug and unsigned release APKs and uploads the universal debug APK for testers.

## Consequences

- Testers install the CI artifact of a green run, not a release.
- The updater code (`:updater`) is built and tested against stubs, never against a real release of
  this repository.
- See [release-apk.md](../runbooks/release-apk.md) for what changes when releases are enabled.
