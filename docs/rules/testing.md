---
id: testing
type: rule
status: active
scope: repo
updated: 2026-12-23
---

# Testing

Load the [tachi-testing](../../.agents/skills/tachi-testing/SKILL.md) skill before you write tests
in `src/test`, `src/androidTest` or `e2e/maestro`.

| Kind                                   | Where                                           | Runs on                                | Example                      |
| -------------------------------------- | ----------------------------------------------- | -------------------------------------- | ---------------------------- |
| Unit (JUnit Jupiter)                   | `src/test`                                      | JVM, every push                        | `StartViewModelTest`         |
| Compose UI (Robolectric, JUnit 4 rule) | `src/test`                                      | JVM, every push                        | `StartContentTest`           |
| Screenshot (Roborazzi)                 | `src/test`, baselines in `src/test/screenshots` | JVM, every push                        | `StartContentScreenshotTest` |
| E2E (Maestro)                          | `e2e/maestro`                                   | Device, on demand and before a release | `launch.yaml`                |
| Macrobenchmark                         | `benchmark`                                     | Device, on demand and before a release | `StartupBenchmark`           |
| Microbenchmark (JMH)                   | `src/benchmark` of a JVM module                 | JVM, on demand                         | `SortTitlesBenchmark`        |

Test pyramid: most tests are unit tests of reducers, use cases and repositories. Each `XContent`
gets UI tests for its interactions and screenshot tests for its visible states. E2E covers only the
main user journeys.

- Add tests for the acceptance criteria of each change (see `docs/product-specs/`).
- JUnit Jupiter for plain tests. Robolectric and Compose UI tests use JUnit 4 rules; the vintage
  engine runs them on the JUnit Platform.
- Repository tests in `core/data` use an in-memory `JdbcSqliteDriver` and `kotlinx-coroutines-test`.
  Copy the setup of an existing repository test.
- `:core:testing` holds the JUnit Jupiter main dispatcher extension for coroutine tests. Add it with
  `testImplementation` only.
- Every unit test run compares screenshots (`roborazzi.test.verify=true`). After an intended UI
  change, record new baselines and commit them with the change: `./gradlew :app:recordRoborazziDebug
  -Proborazzi.test.verify=false -Proborazzi.test.record=true` (use the module of the screen instead
  of `:app`).
- New screens get baselines in light, dark, font scale 1.3 and pt-BR. Look at the PNGs you record.
- Never set `forkEvery` on a module: each fork pays a cold Robolectric start. Isolate the one class
  that needs it.
- `:app` and the `core` modules run Robolectric on SDK 36
  (`src/test/resources/robolectric.properties`). The feature modules pin no SDK and run on SDK 37.
  Do not pin one: on SDK 36 a test that types in a dialog's text field never gets idle.
- On SDK 37 Robolectric copies the last frame a window presented, so a screenshot could come out
  blank. `config/robolectric` holds a shadow that draws the window again before each copy. The
  Compose convention plugin gives it to every Compose module through a package
  `robolectric.properties` in `eu/kanade/tachiyomi`, which Robolectric merges with a module's own.
  Keep screenshot tests under that package, add no file at the same path, set no other `PixelCopy`
  shadow in a test, and add no waits or retries to a capture.
- To find a failing test after a run: `grep -l "<failure" <module>/build/test-results/*/*.xml`.
- Never report a test as run when it did not run. Say what you did not verify.

Device tests (Maestro, macrobenchmarks, manual checks on a phone) follow
[device-testing.md](../runbooks/device-testing.md).
