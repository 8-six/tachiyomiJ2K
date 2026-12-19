---
id: architecture
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Architecture

Load the [tachi-architecture](../../.agents/skills/tachi-architecture/SKILL.md) skill before you add
a screen, ViewModel, repository, use case, module or Metro binding. The module table and the feature
package layout are in [module-map.md](../references/module-map.md); the allowed imports between
modules are in the root `AGENTS.md`.

## Stack

| Area     | Choice                                                                                                                             |
| -------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| Language | Kotlin 2.5 (K2), JDK 21 toolchain, Java 17 bytecode                                                                                |
| Build    | Gradle 9.9 wrapper, AGP 9.5 with built-in Kotlin, convention plugins in `build-logic`, version catalog `gradle/libs.versions.toml` |
| UI       | Jetpack Compose, Material 3, Navigation 3                                                                                          |
| DI       | Metro (compiler plugin)                                                                                                            |
| State    | AndroidX ViewModel, `StateFlow`, unidirectional data flow                                                                          |
| Database | SQLDelight (convention plugin `tachi.sqldelight`) in `:core:database`                                                              |
| Tests    | JUnit Jupiter, Robolectric, Compose UI test, Roborazzi, Maestro, Macrobenchmark, kotlinx-benchmark                                 |
| Quality  | ktlint (standard rules), detekt (strict, compose-rules), Android Lint (compose lint checks), dprint                                |
| SDK      | minSdk 29, compileSdk 37 (minor 1), targetSdk 37                                                                                   |

Never use KSP or kapt. They slow every build. Pick libraries that work without them.

## Modules

Add a module to `settings.gradle.kts` only when its folder has code. An empty folder holds a
`.gitkeep` and nothing else. An empty module still costs configuration time in every build.

To add a module:

1. Create `build.gradle.kts` with one convention plugin: `tachi.android.library` or
   `tachi.kotlin.jvm`, plus `tachi.android.compose` for Compose code.
2. Add it to `include(...)` in `settings.gradle.kts`, in alphabetical order.
3. Remove the `.gitkeep`.
4. Update [module-map.md](../references/module-map.md) and the module map in `AGENTS.md` in the same
   commit, and add its commit scope (see [commits.md](commits.md)).

### Convention plugins

| Plugin                      | Applies                                                                                             |
| --------------------------- | --------------------------------------------------------------------------------------------------- |
| `tachi.android.application` | AGP application, baseline profile consumer, lint, ktlint, detekt, APK size check                    |
| `tachi.android.library`     | AGP library, lint, ktlint, detekt                                                                   |
| `tachi.android.compose`     | Compose compiler, Compose BOM, Robolectric, Roborazzi, compose lint, compose-rules, stability check |
| `tachi.android.benchmark`   | `com.android.test` module that targets `:app`, baseline profile producer                            |
| `tachi.kotlin.jvm`          | Kotlin JVM, JUnit Jupiter, ktlint, detekt                                                           |
| `tachi.jvm.benchmark`       | kotlinx-benchmark (JMH) in a separate `benchmark` source set                                        |
| `tachi.sqldelight`          | SQLDelight. Add the plugin to the root `plugins` block before the first use                         |

The root `build.gradle.kts` loads every Gradle plugin once (`apply false`). `build-logic` compiles
against them with `compileOnly`. Add a new Gradle plugin in both places.

## Dependency injection

- Metro. The graph is `AppGraph` in `:app`, scoped to `AppScope`.
- Constructor injection with `@Inject`. Feature modules contribute bindings with
  `@ContributesBinding(AppScope::class)` and similar annotations.
- No service locator calls inside classes. Pass dependencies through constructors.

## Database

- SQLDelight in `core/database`. Put the schema in `.sq` files.
- Every schema change needs a migration (`.sqm`) and a migration test. `verifyMigrations` is on.
- Backup and restore must cover every table that holds user data.

## Porting from TachiyomiJ2K

Port behavior, not J2K's architecture. The J2K code is the read-only reference on the `master` and
`feat/novel-support` branches (`git show origin/master:<path>`). Load the
[j2k-parity](../../.agents/skills/j2k-parity/SKILL.md) skill for the procedure.
