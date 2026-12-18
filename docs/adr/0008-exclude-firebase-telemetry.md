---
id: 0008-exclude-firebase-telemetry
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0008 Exclude Firebase telemetry

Date: 2026-12-16. Decided by the owner in the product spec.

## Context

J2K ships Firebase Analytics and Crashlytics in its standard flavor. Firebase needs a
`google-services.json` and sends usage and crash data to Google. The owner excluded it from Tachi.

## Decision

- No Firebase Analytics, Crashlytics or other Firebase SDK in the app.
- Crash logs stay local. Settings > Advanced can share them with personal data removed, and the
  debug screens stay.
- The Security settings have no Firebase rows.

## Consequences

- Crashes are known only when a user shares a log or a tester reports them.
- No `google-services.json` is needed to build any variant.
