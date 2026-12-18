---
id: 0012-use-aboutlibraries-for-licenses
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0012 Use AboutLibraries for the open source licenses

Date: 2026-12-18. Decided by the owner.

## Context

J2K's About has an "Open source licenses" row, built with Google's `oss-licenses-plugin` and
`play-services-oss-licenses`. In Tachi that pair failed two rules of the build:

- `OssLicensesMenuActivity` is deprecated, and Kotlin warnings are errors here.
- The plugin's `LicensesTask` is not compatible with the configuration cache, so every build that
  runs it discards the cache.

## Decision

- Use mikepenz AboutLibraries 15.3.0: the Android Gradle plugin
  `com.mikepenz.aboutlibraries.plugin.android` in `:app`, and `aboutlibraries-compose-m3` for the
  screen.
- The plugin runs offline (`offlineMode`, no remote license or funding lookups), so builds do not
  depend on the network and the generated list is reproducible.
- `:app` loads the generated `R.raw.aboutlibraries` and passes the list to `LicensesContent` in
  `:feature:more`, so the feature does not read `:app` resources.

## Consequences

- About opens a Compose licenses screen in the app theme; a tap on a library shows its license.
- Release APKs grow by about 196 KiB (arm64 18,631 to 18,827 KiB, universal 23,546 to 23,743 KiB),
  well inside the 64 MiB budget of [ADR 0004](0004-cap-apk-size-at-64-mib.md).
- No Google Play services library is added; [ADR 0008](0008-exclude-firebase-telemetry.md) stands.
- The configuration cache keeps working with the plugin applied.
