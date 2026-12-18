---
id: 0001-follow-j2k-parity
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0001 Follow TachiyomiJ2K parity

Date: 2026-12-16. Decided by the owner.

## Context

Tachi is rebuilt from an empty project on the `next` branch of `8-six/tachiyomiJ2K`, with Compose,
Material 3, Navigation 3, Metro and SQLDelight. Its users come from TachiyomiJ2K (J2K) and expect
the same screens, flows, settings and data. The J2K code is in the same remote: `master` is the
stable app and `feat/novel-support` adds novels, LNReader plugins and the novel reader. Without a
fixed reference, each screen would drift toward a new design and existing users and extension
authors would lose abilities.

## Decision

- J2K is the behavior reference. Every screen and flow of the product specs exists, uses the J2K
  strings and works like J2K unless a divergence is recorded.
- For novel behavior `feat/novel-support` wins; elsewhere `master` is the reference. Read the
  reference only (`git show origin/master:<path>`); never commit to those branches.
- Port behavior, not architecture: no Conductor, XML layouts, Injekt, Storio, RxJava or UniFile in
  new code.
- Every intended difference from J2K gets an entry in
  [j2k-divergences.md](../references/j2k-divergences.md) in the same commit, with the next free `D-`
  number. Numbers are never reused.
- A change that removes a J2K ability that users or extensions rely on is not allowed, unless the
  owner asks for it and an ADR records it (for example [0002](0002-remove-flaresolverr.md)).

## Consequences

- Reviews compare each screen with J2K, on a phone when possible (see
  [device-testing.md](../runbooks/device-testing.md)).
- The divergence list grows with the port and is the place to check before calling a difference a
  bug.
- Extensions and LNReader plugins that work in J2K must keep working.
