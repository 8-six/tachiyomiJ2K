---
id: 0013-trace-compose-in-the-benchmark-build
type: adr
status: draft
scope: repo
updated: 2026-12-19
supersedes: none
superseded_by: none
---

# 0013 Trace Compose in the benchmark build

Date: 2026-12-19. Proposed to the owner; not accepted yet, so no dependency is added.

## Context

Opening an entry on the Moto G53 release build has one frame of about 55 ms. A perfetto trace puts
44 ms of it in `AndroidOwner:measureAndLayout` during draw. Six builds that each removed one part of
the entry screen did not move it (see [tech-debt](../exec-plans/tech-debt.md) item 23), so the cost
sits in the first navigation frame. The trace has no Compose slices, so it cannot name the
composable that costs the time.

## Decision

- Add `androidx.compose.runtime:runtime-tracing` to a tracing build type of `:app` only (derived
  from release, never shipped), as `<buildType>Implementation`. The release, nightly and debug
  builds do not get it.
- Compose then writes a slice per recomposition and per layout node into perfetto traces taken from
  the benchmark build.
- Remove it again once the 55 ms frame is fixed, or keep it if the benchmark module uses it.

## Consequences

- Release APK size and behavior stay the same.
- The benchmark build runs a little slower while tracing, so frame times from it are for finding the
  costly composable, not for the numbers in `tech-debt`.
- One new `androidx` artifact, a version in `gradle/libs.versions.toml`; `checkReleaseApkSize` is
  unaffected.
