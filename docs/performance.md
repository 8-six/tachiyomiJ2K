# Performance record

Record every measurement here, newest first, with the commit, the date and the machine or device.
See AGENTS.md, section Performance, for the layers and the regression procedure.

## Build times

Machine: Linux x86_64, 16 GB RAM, `--max-workers=2`, Gradle heap 2 GB. Task set: `quality unitTest`
(ktlint, detekt, Android Lint debug, all JVM tests with screenshot verification).

| Date       | Commit    | Cold | No-op | Incremental | Notes                                                                                                                                                                                        |
| ---------- | --------- | ---- | ----- | ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 2026-12-13 | bootstrap | 51 s | 1 s   | 13 s        | Cold: daemon stopped, no build output, `--no-build-cache`, dependencies already downloaded. Incremental: one line changed in `StartViewModel.kt`. Times from Gradle's `BUILD SUCCESSFUL in`. |

## APK size

Budget: `tachi.apkSizeBudgetKiB` in `gradle.properties`, checked by `:app:checkReleaseApkSize`.

| Date       | Commit    | Universal | arm64-v8a | Budget    | Notes                                               |
| ---------- | --------- | --------- | --------- | --------- | --------------------------------------------------- |
| 2026-12-14 | next      | 15557 KiB | 10642 KiB | 17408 KiB | Release, R8, unsigned. Budget raised, reason below  |
| 2026-12-13 | bootstrap | 2473 KiB  | 2424 KiB  | 3072 KiB  | Release, R8 full mode, resource shrinking, unsigned |

Why the budget rose from 3072 KiB to 17408 KiB: extensions load against the app's own classes, so
the keep rules in `app/proguard-rules.pro` and `source-api/consumer-rules.pro` stop R8 from removing
Kotlin, coroutines, serialization, OkHttp, Okio, Jsoup, Injekt and RxJava. The arm64-v8a APK
(unzipped sizes, 2026-12-14): `classes.dex` 7.4 MiB, `libquickjs.so` 0.95 MiB, `libzstd-kmp.so` 0.70
MiB, `assets/novel/runtime.js` 0.61 MiB (0.19 MiB compressed). Measured with `unzip -lv`; not
compared with the J2K release APK.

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

`app/src/main/generated/baselineProfiles/baseline-prof.txt` and `startup-prof.txt` are empty until
the first run of `./gradlew :app:generateBaselineProfile` on a real device. Commit the generated
files.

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
