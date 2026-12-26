---
name: run-gate
description: >-
  Runs the Tachi verification gate the way CI does: docs contract, ktlint, detekt with types,
  Android Lint, Compose stability, JVM and screenshot tests, the debug, release and benchmark APKs
  and the 64 MiB release APK budget, per module or in full, and in parts on a machine with little
  memory. Lists the known environment-only failures. Use when a CI job fails or a full local run is
  wanted; a normal push needs only the short check: compile, test and typedDetekt the changed
  modules (plus :app:compileDebugKotlin when an API changed), with `tools/check.sh`.
---

# Run the gate

Before a push compile, test and run typedDetekt on the changed modules and compile `:app` when an
API it uses changed (`tools/check.sh :module`); this is the full gate. Never report a check
as passed when it did not run: say what you skipped.

## Setup

```bash
export JAVA_HOME=<jdk-21>
export ANDROID_HOME=<android-sdk>      # also sdk.dir in local.properties, which git ignores
```

CI installs JDK 21, platform `android-37.1` and build-tools `37.0.0` (`.github/actions/setup`).

Always check the exit code of each command, not the last lines of its log:

```bash
./gradlew <tasks> > <log-file> 2>&1; rc=$?; echo "EXIT $rc"
grep -n "^e:\|What went wrong\|FAILED\|\.kt:[0-9]" <log-file> | sort -u
grep -l "<failure" */build/test-results/*/*.xml */*/build/test-results/*/*.xml */*/*/build/test-results/*/*.xml
```

## The full gate (what `.github/workflows/ci.yml` runs)

| Step | Command | CI job |
| --- | --- | --- |
| 1. Docs contract | `python3 .github/scripts/check_docs.py` and `python3 -B -m unittest discover -s .github/scripts/test` | Docs contract |
| 2. Formatting | `./gradlew ktlintFormat` and `dprint fmt` locally; CI runs `./gradlew ktlintCheck` and `dprint check` | Format and secrets |
| 3. Static checks | `./gradlew quality` (ktlint, detekt with type resolution, Android Lint on debug) | static |
| 4. Compose stability | `./gradlew checkComposeStability -Ptachi.composeReports=true` | static |
| 5. JVM tests | `./gradlew unitTest` (JUnit, Robolectric, Compose UI, Roborazzi verify) | test |
| 6. APKs and budget | `./gradlew :app:assembleDebug :app:assembleRelease :app:checkReleaseApkSize :benchmark:assembleBenchmarkRelease` | assemble |
| 7. Shell | `shellcheck`, `shfmt --diff --indent 4` and `bats .github/scripts/test`, when a `.sh` or `.bats` file changed | Shell scripts |

Run step 4 in its own command, never together with `unitTest`: the reports switch Kotlin to full,
non-incremental compilation, which costs time and memory and invalidates the test classes.

Secrets are scanned by gitleaks in CI and in the pre-commit hook; `check_docs.py` also rejects
tokens in the repository's Markdown (`.agents/` and any other `.md` file).

## Per module

Every module has the lifecycle tasks `quality` and `unitTest` (in pure JVM modules `unitTest` runs
`test`). Run the modules you touched plus the ones that depend on them, usually `:app`:

```bash
./gradlew :feature:library:quality :feature:library:unitTest
./gradlew :core:data:quality :core:data:unitTest
./gradlew :feature:library:checkComposeStability -Ptachi.composeReports=true
```

`quality` already runs the typed detekt tasks (`detektDebug` and `detektDebugUnitTest` in Android
modules, `detektMain` and `detektTest` in JVM modules). Do not replace them with plain `detekt`, which
skips every rule that needs types. A change in `:app` also needs `:app:lintDebug` (part of
`:app:quality`); lint `NewApi` fails on any API above minSdk 29.

After an intended UI change, record new Roborazzi baselines, look at the PNGs, and commit them with
the change:

```bash
./gradlew :feature:library:recordRoborazziDebug -Proborazzi.test.verify=false -Proborazzi.test.record=true
```

## APK size budget

`:app:checkReleaseApkSize` fails when a release APK is larger than `tachi.apkSizeBudgetKiB` in
`gradle.properties`: 65536 KiB (64 MiB), set by the owner on 2026-12-17. Do not raise or lower it
without the owner's request. Read the sizes from
`app/build/outputs/apk/release/` after the task runs.

## Low memory: run in parts

On a machine with less than about 8 GB free, or shared with other builds:

- One Gradle build at a time on the machine. Add `--max-workers=2`.
- Raise the daemon heap and metaspace for the app module:
  `-Dorg.gradle.jvmargs="-Xmx3g -XX:MaxMetaspaceSize=1536m -XX:+UseParallelGC"`.
- Split the gate and run the parts in this order, each with its own exit code:
  1. `check_docs.py` (no Gradle)
  2. `./gradlew ktlintCheck`
  3. `quality` and `unitTest` per module group: `:core:*`, then `:feature:*`, then `:source-*`,
     `:updater`, then `:app`
  4. `checkComposeStability -Ptachi.composeReports=true`
  5. `:app:assembleRelease :app:checkReleaseApkSize`, then `:app:assembleDebug`
- Never `clean`, `--no-daemon` or `--rerun-tasks` as a habit, and never delete `~/.gradle`,
  `.gradle/`, `.kotlin/` or `build/`.
- At the end, stop the Gradle daemons, Kotlin daemons and test workers that you started, by PID
  (`ps -eo pid,lstart,args | grep "[G]radleDaemon\|[K]otlinCompileDaemon"`), and check with `ps`
  that they are gone. Leave other sessions' processes alone.

## Known environment-only failures

These fail on some machines and pass in CI. Report them as environment failures, with the test
name; do not change the test or the code to make them pass locally.

- `:core:extension:test`, `PrivateExtensionStoreTest` "installs a signed extension as a read-only
  private file", fails when Gradle runs as the root user: root may write a read-only file, so
  `File.canWrite()` returns true. Run the build as a normal user, or confirm that this is the only
  failure in that module.
- `:app` resolves `com.github.mihonapp:injekt` from jitpack. Where jitpack is blocked, `:app` tasks
  fail at dependency resolution. A local Maven stub outside the repository, passed with
  `--init-script <stub>/init.gradle.kts`, lets `:app` compile and test; CI uses jitpack.

## Done

- Every command above that applies to the change exited 0, or the report names the one that did
  not run and why.
- CI on the pull request is green before any task is marked verified.
- The project's OpenChamber knowledge records the change and the pending items.
