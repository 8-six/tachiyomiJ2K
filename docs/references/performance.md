---
id: performance
type: reference
status: active
scope: repo
updated: 2026-12-23
---

# Performance record

Record every measurement here, newest first, with the commit, the date and the machine or device.
See AGENTS.md, section Performance, for the layers and the regression procedure.

## Release calendar on a generated library (JVM)

2026-12-22, `work/calendar`, cloud VM with 4 cores and 16 GB, JDK 21, SQLite over JDBC on a 182 MB
file. The library had 5,000 works of 200 chapters, 4,000 of them ongoing, with 230,468 chapter dates
in the last 400 days. Five runs of `RecentsRepository.releaseHistoriesStream` and the predictor,
from a temporary test that was not committed. No phone was measured; expect it to be slower.

| Step                                 |    Min | Median |    Max |
| ------------------------------------ | -----: | -----: | -----: |
| Read the dates (17 queries by parts) | 428 ms | 493 ms | 571 ms |
| Predict and group by day             |  94 ms | 118 ms | 273 ms |

## Device measurements on Moto G53 (debug build)

Device: Motorola moto g53 5G (`penang`), Android 14 (SDK 34), arm64-v8a, 720x1600 at 280 dpi,
2026-12-15. Build: `eu.kanade.tachiyomi.debug` version 0.1.0-debug, commit `ecc4b480c`, debug (no
R8), animations 1.0. Measurements ran through `phone -s moto`; the timing logs were temporary
debug-only instrumentation, removed before the documentation commit, and the device app and temp
files were deleted at the end.

Migration: repository `plan` and `apply` in `MOVE` mode on a seeded SQLite database (schema v2
migrated to v3 on launch), driven by a temporary debug broadcast. Each kind had 5 fresh
source/destination pairs: manga `197` chapters (from `Infinite Mage`), novel `1315` chapters (from
`A Will Eternal`), 1 category, 1 tracking entry, and 4 novel history entries. Times are
`System.nanoTime` around the repository calls; the UI frame that taps the button is not included.

| Kind  | Chapters | Plan median | Plan min–max (ms) | Apply median | Apply min–max (ms) | Written |
| ----- | -------: | ----------: | ----------------- | -----------: | ------------------ | ------: |
| Manga |      197 |  240.929 ms | 235.485–511.169   |    47.004 ms | 45.583–71.588      |     197 |
| Novel |     1315 |  519.779 ms | 518.721–652.024   |   240.657 ms | 228.703–267.983    |    1315 |

The first pair of each kind ran cold: manga plan 511.169 ms and apply 71.588 ms; novel plan 652.024
ms and apply 267.983 ms.

Readers: local fixtures only. `Perf Manga` had 8 CBZ chapters with three 188 KiB JPEG pages each;
`Perf Novel` had 8 EPUB chapters of 16,880 HTML characters (16,478 parsed characters, 479 lines).
Open starts at the chapter tap in the entry screen; chapter switch starts at the chapter-bar tap.
Both end after the content is laid out and one frame elapses. The fixture `sourceOrder` made
`Previous chapter` the enabled forward button; both buttons call the same move path.

| Interaction                    | Samples |  Median |     Min |     Max |
| ------------------------------ | ------: | ------: | ------: | ------: |
| Manga open (warm, Chapter 1)   |       5 | 254.878 | 236.914 | 271.899 |
| Manga open (first, cold)       |       1 | 818.801 |         |         |
| Manga chapter switch (7 moves) |       7 | 174.970 | 154.148 | 209.347 |
| Novel open (warm, Chapter 1)   |       5 | 229.800 | 171.836 | 248.599 |
| Novel open (first, cold)       |       1 | 362.994 |         |         |
| Novel chapter switch (7 moves) |       7 | 156.000 | 139.488 | 171.132 |

Remote/network reader latency and prefetch timing were not measured. The earlier A54 section below
remains the only startup, memory and frame timing set.

## Device measurements on A54 (debug build)

Device: Samsung SM-A546E (A54), Android 16, arm64-v8a, 2026-12-15. Build:
`eu.kanade.tachiyomi.debug` version 0.1.0-debug, commit `2ff3cc4e4`, debug (no R8), animations 1.0.
Commands ran through `phone adb` under the shared device lease. Not comparable to the R8 nightly
cold-start below.

Startup: `am force-stop <pkg>; input keyevent KEYCODE_HOME; sleep 1; am start -W -n
<pkg>/eu.kanade.tachiyomi.ui.main.MainActivity`, field `TotalTime`. 10 runs cold (force-stop each)
and 10 warm (HOME only, process kept). Cold: median 1293.5 ms, min 1248 ms, max 1357 ms. Warm:
median 49.5 ms, min 40 ms, max 57 ms.

Memory: `dumpsys meminfo <pkg>` field `TOTAL PSS`, KiB, read after the screen settled.

| Screen                                           | TOTAL PSS (KiB) |
| ------------------------------------------------ | --------------: |
| Start screen after warm start                    |         134,378 |
| Library after scrolling                          |         193,601 |
| Entry screen (`Final Reader Check`)              |         184,098 |
| Novel reader, `Long chapter` after scrolling     |         149,389 |
| Manga reader, `MangaUiFixture` after page swipes |         187,386 |

Frame timing: `dumpsys gfxinfo <pkg> reset` before the interaction, then `dumpsys gfxinfo <pkg>`
percentiles and janky frames.

| Interaction                                           | Frames | Janky |  P50 |   P90 |   P95 |   P99 |
| ----------------------------------------------------- | -----: | ----: | ---: | ----: | ----: | ----: |
| Library scroll (3 up/down swipes, 300 ms each)        |    671 | 10.9% | 8 ms | 19 ms | 28 ms | 34 ms |
| Novel reader, `Long chapter` scroll (6 swipes)        |    456 |  2.2% | 8 ms | 10 ms | 10 ms | 11 ms |
| Manga reader, `MangaUiFixture` page swipes (8 swipes) |    754 |  2.0% | 6 ms |  8 ms |  9 ms | 13 ms |

The app used synthetic local fixtures for the readers. Reader open and chapter switch latency was
not timed directly on the A54; only memory and frame stats were measured. The A54 library has
imported J2K works plus synthetic fixtures.

## Build times

Machine: Linux x86_64, 16 GB RAM, `--max-workers=2`, Gradle heap 2 GB. Task set: `quality unitTest`
(ktlint, detekt, Android Lint debug, all JVM tests with screenshot verification).

| Date       | Commit    | Cold | No-op | Incremental | Notes                                                                                                                                                                                        |
| ---------- | --------- | ---- | ----- | ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 2026-12-13 | bootstrap | 51 s | 1 s   | 13 s        | Cold: daemon stopped, no build output, `--no-build-cache`, dependencies already downloaded. Incremental: one line changed in `StartViewModel.kt`. Times from Gradle's `BUILD SUCCESSFUL in`. |

### Test run, 2026-12-22

Measured on a 4-core, 16 GB cloud machine, with other builds running beside it.

- Compiling is not the bottleneck: `compileDebugKotlin` of every module takes 13 s warm after a
  change in `:core:ui`. The tests are: 1,956 s of test time summed over the modules.
- `:feature:library` and `:feature:manga` ran with `forkEvery = 1`, so 74 test classes each started
  a JVM and a cold Robolectric sandbox. In one filtered run the class took 25 s and the task 81 s.
  Without the fork each module takes 2 min 20 s, and 114 screenshots match.
- A larger test heap, C1 only and the serial collector change nothing (24.7 s to 25.5 s for
  `LibraryContentTest`), so the defaults stay.
- A test worker with native graphics uses about 1.3 GB. Two Gradle builds with tests side by side
  run out of 16 GB: run one, or use one machine per build.
- CI on `next`, wall time of the slowest jobs: the single static job took 13 min 16 s and the tests
  13 min 7 s. With detekt and lint in jobs of their own, the runs on `5e07cfbe`, `c236b5a4` and
  `06afc5e0` took 7 to 11 min for detekt, 6 to 9 min for lint and stability, and 11 to 13 min for
  the tests. The tests take about 3 min when the cache holds the untouched modules.

## APK size

Budget: `tachi.apkSizeBudgetKiB` in `gradle.properties`, checked by `:app:checkReleaseApkSize`.

| Date       | Commit       | Universal | arm64-v8a | Budget    | Notes                                               |
| ---------- | ------------ | --------- | --------- | --------- | --------------------------------------------------- |
| 2026-12-23 | work/audit-a | 50773 KiB | 26289 KiB | 65536 KiB | `androidx.window` declared, ADR 0018: same size     |
| 2026-12-22 | next         | 50110 KiB | 25626 KiB | 65536 KiB | Release, R8, unsigned. `imagedecoder` 18, ADR 0017  |
| 2026-12-22 | ed96b7dd3    | 24478 KiB | 19562 KiB | 65536 KiB | Published nightly, before `imagedecoder`            |
| 2026-12-17 | 8f5cee901    | 20104 KiB | 15189 KiB | 65536 KiB | Release, R8, unsigned. Budget raised, reason below  |
| 2026-12-17 | d4319910e    | 17431 KiB | 12516 KiB | 19456 KiB | Release, R8, unsigned. Budget raised, reason below  |
| 2026-12-14 | next         | 15557 KiB | 10642 KiB | 17408 KiB | Release, R8, unsigned. Budget raised, reason below  |
| 2026-12-13 | bootstrap    | 2473 KiB  | 2424 KiB  | 3072 KiB  | Release, R8 full mode, resource shrinking, unsigned |

Why the budget rose from 3072 KiB to 17408 KiB: extensions load against the app's own classes, so
the keep rules in `app/proguard-rules.pro` and `source-api/consumer-rules.pro` stop R8 from removing
Kotlin, coroutines, serialization, OkHttp, Okio, Jsoup, Injekt and RxJava. The arm64-v8a APK
(unzipped sizes, 2026-12-14): `classes.dex` 7.4 MiB, `libquickjs.so` 0.95 MiB, `libzstd-kmp.so` 0.70
MiB, `assets/novel/runtime.js` 0.61 MiB (0.19 MiB compressed). Measured with `unzip -lv`; not
compared with the J2K release APK.

Why the budget rose from 17408 KiB to 19456 KiB: the migration branch passed the old budget by 23
KiB once the library moved to the J2K grid. Between `1f95cd777` and `d4319910e` every split APK grew
by 328 KiB outside the native libraries, mostly because the screen now uses the Material 3
Expressive loading indicator and its shape library, the staggered grid and the new section and cover
code. The new budget is the measured size plus about 10 %.

Why the budget is 65536 KiB (64 MiB): the owner set it on 2026-12-17, after the universal APK passed
19456 KiB. The check stays as a guard against a sudden jump; size work keeps its own tasks. The
measurement behind the first proposal, 22528 KiB, follows.

Growth that passed 19456 KiB: between `d4319910e` and `8f5cee901` the migration added the manga
reader, source browsing with filters and global search, the download queue and storage screens,
recents and the tracking sheet with tracker settings. No native library or new third-party library
came with them; every split APK grew by about 2.6 MiB of app code and resources, measured from the
CI log of `:app:checkReleaseApkSize`, after the launcher icons moved to WebP saved 478 KiB. The
split APKs stay at about 15 MiB; the universal one carries every ABI's native libraries. The size
was not broken down per module.

## Microbenchmarks

| Date       | Commit    | Benchmark                                 | Config                       | Result     | Machine                     |
| ---------- | --------- | ----------------------------------------- | ---------------------------- | ---------- | --------------------------- |
| 2026-12-13 | bootstrap | `SortTitlesBenchmark.sortCaseInsensitive` | smoke (1 warmup, 2 x 300 ms) | 8875 ops/s | Linux x86_64 laptop, JDK 21 |

The smoke config only proves that the benchmark runs. Use `:microbenchmark:benchmark` (3 warmups, 5
x 1 s) for numbers you compare.

## Macrobenchmarks

No device run yet. Record `StartupBenchmark` (cold and warm, `timeToInitialDisplayMs` median and
P90) and `ScrollBenchmark` (`frameDurationCpuMs` P50 and P90) here, with the device model and
Android version.

| Date | Commit | Device | Cold startup median | Warm startup median | Frame P90 |
| ---- | ------ | ------ | ------------------- | ------------------- | --------- |

## Baseline profile

`app/src/main/generated/baselineProfiles/` holds `baseline-prof.txt` and `startup-prof.txt`. Both
were empty until 2026-12-23. The rules are per method, so they are generated on an x86_64 emulator
(`benchmark/generate-profile.sh`, workflow `qa-baseline.yml`); no timing from an emulator says
anything about a phone.

The first profile is partial: the manga and novel reader, details and library filter journeys failed
in the run that produced it, so those screens have few rules.

| Date       | Rules (baseline / startup) | arm64-v8a release before | after     |
| ---------- | -------------------------- | ------------------------ | --------- |
| 2026-12-23 | 37651 / 29622              | 26310 KiB                | 26965 KiB |

## Cold start on a device

Device: Samsung SM-A546E (A54), Android 16, arm64-v8a, 2026-12-14, charging state not controlled,
animations 1.0. Command per run: `am force-stop <pkg>; input keyevent KEYCODE_HOME; sleep 2; am
start -W -n <pkg>/eu.kanade.tachiyomi.ui.main.MainActivity`, field `TotalTime`. 11 runs, the first
dropped, median of the other 10.

| Build                                                                        | Package                     | Median | Min    | Max    |
| ---------------------------------------------------------------------------- | --------------------------- | ------ | ------ | ------ |
| Tachi nightly (R8, debug key), commit 0b1deb923 plus the Signature keep rule | eu.kanade.tachiyomi.nightly | 291 ms | 282 ms | 350 ms |
| J2K 1.8.1 release                                                            | eu.kanade.tachiyomi.j2k     | 670 ms | 647 ms | 719 ms |

Tachi shows only the start screen and no library; J2K opens its full UI with its own data. The
numbers are not a parity result for the finished app. Frame timing, memory and reader measurements
are not taken. The first nightly run crashed at `App.onCreate` (Injekt `TypeReference` lost its
generic signature under R8); the keep rule in `app/proguard-rules.pro` fixes it.
