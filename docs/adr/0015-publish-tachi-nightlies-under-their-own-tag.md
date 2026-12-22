---
id: 0015-publish-tachi-nightlies-under-their-own-tag
type: adr
status: accepted
scope: .github
updated: 2026-12-22
supersedes: none
superseded_by: none
---

# 0015 Publish Tachi nightlies under their own tag

Decided by the owner, to test Tachi from a build that updates itself.

## Context

[ADR 0009](0009-keep-releases-disabled.md) kept both release workflows off because this repository's
releases feed the J2K app's updater. The J2K app reads the `nightly` tag, and versioned releases.

## Decision

- `nightly.yml` publishes on every push to `next`, without `RELEASES_ENABLED`, as the prerelease
  `tachi-nightly`. The J2K updater skips it: the tag is not `nightly` and is not a version.
- Tachi's updater reads `tachi-nightly` for its nightly channel.
- It signs with the same repository secrets as the J2K nightly.
- `release.yml` stays off, as ADR 0009 decided: a versioned release would be offered to J2K users.

## Consequences

- Testers install **Tachi Nightly** beside the J2K app and update it from inside the app.
- The workflow does not run the checks itself; `ci.yml` runs them on the same push.
