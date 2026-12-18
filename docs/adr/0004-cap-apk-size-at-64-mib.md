---
id: 0004-cap-apk-size-at-64-mib
type: adr
status: accepted
scope: app
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0004 Cap the release APK at 64 MiB

Date: 2026-12-17. Set by the owner.

## Context

`:app:checkReleaseApkSize` fails a build when a release APK is larger than `tachi.apkSizeBudgetKiB`
in `gradle.properties`. The budget had been raised step by step (3072, 17408, then 19456 KiB) as
features arrived. On 2026-12-17 the universal APK passed 19456 KiB again (20104 KiB at `8f5cee901`),
with no native library or new third-party library behind the growth. Raising the budget by a few KiB
after each batch cost a commit and a discussion every time.

## Decision

- `tachi.apkSizeBudgetKiB` is 65536 KiB (64 MiB).
- Do not raise or lower it unless the owner asks. A change records its reason in
  [performance.md](../references/performance.md) in the same commit.
- The check runs in CI (`assemble` job) and in the release workflow.

## Consequences

- The check guards against a sudden jump (a native library or an asset by mistake), not against slow
  growth. Size work keeps its own tasks.
- Every release and nightly build must stay at or under 64 MiB per APK, the universal APK included.
