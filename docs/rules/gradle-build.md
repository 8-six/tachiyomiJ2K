---
id: gradle-build
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Gradle build

The gate commands are in the root `AGENTS.md`. This file explains them and the build speed rules.

## Environment

```bash
export JAVA_HOME=<JDK 21>
export ANDROID_HOME=<Android SDK>   # also sdk.dir in local.properties, which is git-ignored
```

CI sets both in the composite action `.github/actions/setup`.

## Tasks

| Task                                                 | Command                          |
| ---------------------------------------------------- | -------------------------------- |
| Format Kotlin                                        | `./gradlew ktlintFormat`         |
| Format JSON, YAML, TOML, Markdown                    | `dprint fmt`                     |
| All static checks (ktlint, detekt, Android Lint)     | `./gradlew quality`              |
| All JVM tests, with screenshot verification          | `./gradlew unitTest`             |
| Debug APK                                            | `./gradlew :app:assembleDebug`   |
| Release APK (R8; unsigned without signing env vars)  | `./gradlew :app:assembleRelease` |
| Nightly APK (R8; debug key without signing env vars) | `./gradlew :app:assembleNightly` |
| Every hook on every file                             | `prek run --all-files`           |

`quality` and `unitTest` are lifecycle tasks in every module. They avoid the slow all-variant
`check`. `quality` runs ktlint, detekt with type resolution (`detektDebug` and `detektDebugUnitTest`
in Android modules, `detektMain` and `detektTest` in JVM modules) and Android Lint (`lintDebug`) in
Android modules. Do not replace it with the plain `detekt` task: that task skips every rule that
needs types, such as `InjectDispatcher` and `SuspendFunSwallowedCancellation`.

## Build speed

- The configuration cache, build cache and parallel execution are on (`gradle.properties`). Keep
  every build script and task compatible with the configuration cache.
- Never use `--no-daemon`, `clean` or `--rerun-tasks` as a habit. Never delete `~/.gradle`.
- Disable every unused Android build feature. Keep the R class non-transitive. No Jetifier.
- Never add KSP or kapt.

## Constrained machines

- `:app` depends on `com.github.mihonapp:injekt` from JitPack. Where JitPack is blocked, a local
  Maven stub kept outside Git, passed with `--init-script`, lets you compile and test `:app`. CI
  uses JitPack.
- With little memory, split the gate into parts, one module at a time. `gradle.properties` caps the
  metaspace at 1536 MiB: with 768 MiB the daemon died with `OutOfMemoryError` after about an hour of
  builds, or in one build with the whole gate.
