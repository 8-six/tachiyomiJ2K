---
id: performance-rules
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Performance rules

Load the [tachi-benchmarking](../../.agents/skills/tachi-benchmarking/SKILL.md) skill before you
touch `benchmark/` or `src/benchmark`, regenerate profiles, or claim a performance change. Every
measurement goes in [performance.md](../references/performance.md).

Four layers. The first two run on every push and are cheap. The last two need time or a device.

| Layer             | What                                                                                   | When                                                | Command                                                                                |
| ----------------- | -------------------------------------------------------------------------------------- | --------------------------------------------------- | -------------------------------------------------------------------------------------- |
| Compose stability | Fails when a `*Screen` or `*Content` composable has an unstable parameter              | CI, every push                                      | `./gradlew checkComposeStability -Ptachi.composeReports=true`                          |
| APK size budget   | Fails when a release APK is larger than `tachi.apkSizeBudgetKiB` (`gradle.properties`) | CI, every push                                      | `./gradlew :app:assembleRelease :app:checkReleaseApkSize`                              |
| Microbenchmarks   | JMH benchmarks of pure Kotlin logic                                                    | On demand, when you change hot logic                | `./gradlew :microbenchmark:smokeBenchmark` (short), `:microbenchmark:benchmark` (full) |
| Macrobenchmarks   | Cold and warm startup, start list frame timing                                         | Before each release, and on demand on a real device | `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest`                            |
| Baseline profile  | Generates `app/src/main/generated/baselineProfiles/*.txt`                              | Before each release, on a real device               | `./gradlew :app:generateBaselineProfile`                                               |

- Compose reports are off in normal builds. The property `tachi.composeReports=true` turns them on,
  with full (non-incremental) compilation, so the report covers every file.
- None of these run in `quality`, `unitTest`, `assembleDebug` or the git hooks.
- Macrobenchmarks need a physical device with `adb` access, the screen unlocked, and no other heavy
  apps. Never run them on an emulator: the numbers are meaningless.
- Commit the regenerated baseline profile files with a `perf(app):` commit.

## APK size budget

The budget is `tachi.apkSizeBudgetKiB=65536` (64 MiB) in `gradle.properties`, checked per release
APK by `:app:checkReleaseApkSize` (`build-logic/convention/src/main/kotlin/ApkSizeCheckTask.kt`).
The owner set it on 2026-12-17. Only the owner may raise or lower it; record the reason in
[performance.md](../references/performance.md) in the same commit.

## Regression procedure

1. Run the layer on the same device (or JVM) as the previous entry in
   [performance.md](../references/performance.md).
2. Compare with the previous numbers. Startup median or P90 frame time worse by more than 10 %, or
   throughput worse by more than 10 %, is a regression.
3. Record the new numbers, the device, the commit and the date in
   [performance.md](../references/performance.md).
4. If it is a regression, fix it before the release, or record why it is accepted.
