---
name: tachi-benchmarking
description: >-
  Sets the rules for measuring Tachi's performance: Macrobenchmark startup and frame tests, baseline
  and startup profiles, kotlinx-benchmark microbenchmarks, and recording results. Use whenever you
  write, edit, run or review code in `benchmark/` or a `src/benchmark` source set, regenerate a
  baseline profile, or claim a performance change.
---

# Tachi Benchmarking

## Status and terminology

This skill is normative. The words **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT** and **MAY** show
the strength of a rule:

- **MUST / MUST NOT**: the rule is required. An exception needs a comment with the reason at the code.
- **SHOULD / SHOULD NOT**: the rule is the default. A deviation needs a concrete reason in review.
- **MAY**: the rule is optional.

Sources: [Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview),
[Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile),
and the [kotlinx-benchmark README](https://github.com/Kotlin/kotlinx-benchmark), as of December 2026.
Versions: benchmark 1.5.0, kotlinx-benchmark 0.5.0. `docs/references/performance.md` has the layers,
the regression procedure and the recorded numbers.

## Choose the tool

- Startup, scrolling, animation and navigation MUST be measured with Macrobenchmark in `:benchmark`.
- Pure Kotlin logic (parsers, sorters, reducers) MUST be measured with kotlinx-benchmark in a JVM module.
- A performance claim in a commit or pull request MUST name the benchmark, the device or JVM, and the
  numbers before and after.
- A `perf` commit MUST record the numbers in `docs/references/performance.md`.

## Macrobenchmark module

- Macrobenchmarks MUST live in `:benchmark`, a `com.android.test` module that targets `:app`.
- Macrobenchmarks MUST run against `benchmarkRelease`: R8 on, not debuggable, `<profileable android:shell="true" />`.
- The app MUST keep the `androidx.profileinstaller` dependency. Macrobenchmark needs it to install and
  reset profiles.
- Macrobenchmark tests MUST use JUnit 4 (`@RunWith(AndroidJUnit4::class)`, `MacrobenchmarkRule`).
- A macrobenchmark MUST drive the app through UI Automator only. It MUST NOT call app code. The test
  runs in another process.
- Shared user journeys, such as `scrollStartList()` in `Target.kt`, MUST be functions used by both the
  benchmarks and `BaselineProfileGenerator`.
- A composable that a benchmark finds MUST have a test tag, and its screen root MUST set
  `Modifier.semantics { testTagsAsResourceId = true }`. UI Automator then finds it with `By.res(tag)`.
- Before a fling, the benchmark MUST call `setGestureMargin(device.displayWidth / 5)`. Otherwise the
  fling can trigger the system back gesture.

## Macrobenchmark parameters

- Startup tests MUST use `StartupTimingMetric()` and measure `StartupMode.COLD` and `StartupMode.WARM`.
- Scroll and animation tests MUST use `FrameTimingMetric()` with `StartupMode.WARM`.
- App-specific sections MAY be measured with `TraceSectionMetric` and `trace("name") { }` in app code.
- A benchmark MUST set `compilationMode` explicitly. The default for comparisons is
  `CompilationMode.Partial(BaselineProfileMode.UseIfAvailable)`.
- A baseline profile check MUST compare `CompilationMode.Partial(BaselineProfileMode.Require)` with
  `CompilationMode.None()`.
- A benchmark MUST use at least 10 iterations for startup and 5 for frame timing.
- State prepared in `setupBlock` is lost in `StartupMode.COLD`, because the process restarts. Use
  `StartupMode.WARM` when the setup must survive.

## Running macrobenchmarks

**Warning:** a macrobenchmark installs and starts the app on the connected device and clears its data.
Use a test device without the user's library.

- Macrobenchmarks MUST run on a physical device. Emulator numbers are not valid, and Macrobenchmark
  reports an error on an emulator.
- The device MUST be charged above 25 %, unlocked, and idle. Close other apps first.
- The device SHOULD run API 34 or later, so Macrobenchmark resets compilation state without a reinstall.
- Do not suppress Macrobenchmark errors with `androidx.benchmark.suppressErrors`. Fix the configuration.
- Run all macrobenchmarks: `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest`.
- Run one test: add `-Pandroid.testInstrumentationRunnerArguments.class=eu.kanade.tachiyomi.benchmark.StartupBenchmark#startupCold`.
- Results and Perfetto traces are in `benchmark/build/outputs/connected_android_test_additional_output/`.
- Record the median and P90 of each metric, the device model and the Android version.

## Baseline and startup profiles

- Profiles MUST be generated with `./gradlew :app:generateBaselineProfile` on a physical device with
  API 33 or later. No root is needed on API 33 or later.
- The generator MUST cover startup and the main journeys of each feature: library scroll, opening an
  entry, reading pages.
- Startup journeys MUST use `collect(..., includeInStartupProfile = true)`. Other journeys MUST NOT, so
  the startup profile stays small.
- The plugin MUST copy the result to `app/src/main/generated/baselineProfiles/`. Do not copy files from
  `build/outputs` by hand.
- The regenerated profile files MUST be committed with a `perf(app):` commit.
- The app SHOULD report when it is fully drawn with `ReportDrawnWhen { state.isLoaded }` or
  `ReportDrawnAfter { }`. Code that runs after that point is not in the profile.
- Profile generation MUST NOT run as part of a normal build (`automaticGenerationDuringBuild = false`).

## Microbenchmarks (kotlinx-benchmark)

- A microbenchmark MUST be in the `src/benchmark/kotlin` source set of a JVM module that applies
  `tachi.jvm.benchmark`. Do not add benchmarks to `:app` or Android modules.
- A benchmark class MUST be annotated `@State(Scope.Benchmark)`. The convention plugin opens it with
  `allopen`.
- A `@Benchmark` function MUST return the computed value, or pass it to a `Blackhole`. Otherwise the
  JIT can remove the work.
- Input data MUST be built in a `@Setup` function, not inside the `@Benchmark` function.
- Input data MUST be deterministic: no `Random` without a fixed seed, no clock, no file system.
- `./gradlew :<module>:smokeBenchmark` only proves that a benchmark runs. Compare numbers only from the
  full `./gradlew :<module>:benchmark` run on the same machine.
- Microbenchmarks MUST NOT be added to `quality`, `unitTest`, `assemble` or the git hooks.

## Checklist

- [ ] The right tool: Macrobenchmark for user journeys, kotlinx-benchmark for pure logic.
- [ ] Explicit `compilationMode`; enough iterations.
- [ ] Physical device, charged, idle; never an emulator.
- [ ] Journeys shared between benchmarks and the profile generator.
- [ ] Startup journeys only in the startup profile.
- [ ] `@Benchmark` functions return their result; input built in `@Setup`.
- [ ] Numbers, device and commit recorded in `docs/references/performance.md`.