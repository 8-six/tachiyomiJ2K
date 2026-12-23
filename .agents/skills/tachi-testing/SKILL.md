---
name: tachi-testing
description: >-
  Sets the testing rules for Tachi: what to test, test doubles, JUnit Jupiter and JUnit 4, coroutine
  and Flow tests, Compose UI tests, Roborazzi screenshot tests and Maestro flows. Use whenever you
  write, edit or review a file in `src/test`, `src/androidTest` or `e2e/maestro`, or add a feature
  that needs tests.
---

# Tachi Testing

## Status and terminology

This skill is normative. The words **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT** and **MAY** show
the strength of a rule:

- **MUST / MUST NOT**: the rule is required. An exception needs a comment with the reason at the code.
- **SHOULD / SHOULD NOT**: the rule is the default. A deviation needs a concrete reason in review.
- **MAY**: the rule is optional.

Sources: Android testing guides ([what to test](https://developer.android.com/training/testing/fundamentals/what-to-test),
[coroutines](https://developer.android.com/kotlin/coroutines/test), [flows](https://developer.android.com/kotlin/flow/test),
[Compose](https://developer.android.com/develop/ui/compose/testing),
[screenshots](https://developer.android.com/training/testing/ui-tests/screenshot)) and the Roborazzi
README, as of December 2026.

## What to test

- Every reducer MUST have unit tests for each `XEvent` case.
- Every ViewModel MUST have a test that sends an event and checks the exposed `state`.
- Every repository, use case and parser MUST have unit tests.
- Unit tests MUST cover edge cases: empty input, zero, negative numbers, malformed JSON or HTML,
  network errors and a full disk.
- Every `XContent` MUST have a Compose UI test for each interaction.
- Every `XContent` MUST have screenshot tests for its visible states: content, empty, loading, error.
- A test MUST NOT test framework or library behavior.
- `MainActivity` and `App` MUST stay thin and MUST NOT get unit tests.
- Coverage numbers MUST NOT be a goal. Use them only to find untested code.

## Location and runner

- Tests that run on the JVM MUST be in `src/test`. That includes Robolectric, Compose UI and Roborazzi
  tests.
- A test MUST be in `src/androidTest` only when it needs a real device.
- Plain unit tests MUST use JUnit Jupiter (`org.junit.jupiter.api.Test`).
- Robolectric, Compose UI and Roborazzi tests MUST use JUnit 4 (`org.junit.Test`,
  `@RunWith(RobolectricTestRunner::class)`). The vintage engine runs them.
- A test class MUST NOT mix JUnit 4 and JUnit Jupiter annotations.
- A feature module MUST NOT have its own `robolectric.properties`. It runs on SDK 37 with the shared
  `config/robolectric`, which keeps screenshots from coming out blank. `:app` and `core` run SDK 36.

## Structure and names

- A test class MUST be named after the class under test plus `Test`: `StartViewModelTest`.
- A test name MUST be a backtick sentence that states the behavior: ``fun `clicking the selected section clears the selection`()``.
- A test body MUST have three parts in this order, separated by blank lines: arrange, act, assert.
- A test MUST check one behavior. Several asserts are allowed when they check that one behavior.
- A test MUST NOT depend on another test or on test order.

## Test doubles

- Tests MUST use fakes. A fake is a small working implementation of an interface, such as
  `FakeLibraryRepository` with an in-memory list.
- Tests MUST NOT use a mocking library unless a fake is impossible. The project has no mocking library.
- A fake MUST be named `FakeX` and MUST live in `core/testing` when two or more modules use it.
- A test MUST build the class under test with its constructor. It MUST NOT build the Metro graph.
- A test MUST NOT make a real network call. Use a fake data source.

## Coroutine tests

- A test that calls a suspend function MUST use `runTest` as an expression body: `fun x() = runTest { }`.
- A test MUST have one `runTest` call.
- Tests MUST NOT use `runBlocking` or `Thread.sleep`. `runTest` skips `delay` with virtual time.
- A test MUST inject a `TestDispatcher` into the class under test. All test dispatchers in one test MUST
  share one scheduler: `StandardTestDispatcher(testScheduler)`.
- A test of a ViewModel that uses `viewModelScope` MUST replace the main dispatcher with
  `Dispatchers.setMain` and MUST call `Dispatchers.resetMain()` after the test.
- The main dispatcher swap MUST be a reusable JUnit Jupiter extension, `MainDispatcherExtension`, in
  `core/testing`. Create it when the first ViewModel needs it.
- A test SHOULD use `StandardTestDispatcher`. Use `UnconfinedTestDispatcher` only when eager start
  makes the test simpler and order does not matter.
- A test MUST run queued work with `advanceUntilIdle()`, `runCurrent()` or `advanceTimeBy()` before it
  asserts.

## Flow tests

- A test of a finite flow MUST use `first()`, `toList()`, `take(n).toList()` or `single()`.
- A test MUST NOT call `toList()` on a flow that never completes.
- A test of a `StateFlow` MUST assert on `.value`. A `StateFlow` drops intermediate values, so a test
  MUST NOT expect every emission.
- A test of a `StateFlow` built with `stateIn(..., WhileSubscribed(...))` MUST keep a collector alive:
  `backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect { } }`.
- A collector that never ends MUST run in `backgroundScope`. `runTest` cancels it at the end.
- A fake hot source MUST be a `MutableSharedFlow` or `MutableStateFlow` that the test drives.

## Compose UI tests

- A test MUST use `androidx.compose.ui.test.junit4.v2.createComposeRule()`.
- A test MUST call `XContent` with a state value, inside `TachiTheme(dynamicColor = false)`. It MUST NOT
  use a ViewModel or the Metro graph.
- A test MUST find nodes by semantics: text from `strings.xml`, content description or role. It MAY
  use a test tag when no semantic finder fits.
- A test tag MUST be a `const val` named `X_TAG` in the screen file.
- A test MUST NOT call `Thread.sleep`. Use the rule's synchronization, `waitUntil` or `mainClock`.
- A test MUST read strings through resources, not hard-coded text, when the text comes from
  `strings.xml`.

## Screenshot tests (Roborazzi)

- A screenshot test MUST be annotated `@GraphicsMode(GraphicsMode.Mode.NATIVE)` and MUST set a fixed
  device with `@Config(qualifiers = ...)`.
- A screenshot test MUST use `TachiTheme(dynamicColor = false)`.
- Baselines MUST live in `src/test/screenshots` and MUST be committed.
- Every `./gradlew unitTest` run verifies the screenshots (`roborazzi.test.verify=true`).
- After an intended UI change, the author MUST record new baselines and commit them in the same commit:
  `./gradlew :app:recordRoborazziDebug -Proborazzi.test.verify=false -Proborazzi.test.record=true`.
- Baselines MUST be recorded on Linux. Other systems render text differently.
- Screenshot tests MUST cover unique combinations only. Test font scale in one theme; test dark theme
  at one font scale.
- A screenshot test MUST NOT raise the comparison threshold to hide a difference.

## Maestro flows

- A Maestro flow MUST cover one main user journey and MUST be named after it: `launch.yaml`,
  `read-chapter.yaml`.
- A flow MUST use `appId: eu.kanade.tachiyomi` and MUST start with `launchApp` and `clearState: true`.
- A flow MUST select elements by visible text or accessibility label, not by screen coordinates.
- A flow MUST NOT use a real account or real user data.

## Checklist

- [ ] Reducer, ViewModel, repository and parser tests exist for the change.
- [ ] Plain tests use JUnit Jupiter; Robolectric and Compose tests use JUnit 4.
- [ ] Fakes, not mocks; no Metro graph in tests.
- [ ] `runTest` with one shared scheduler; no `runBlocking` or `Thread.sleep`.
- [ ] `StateFlow` asserts on `.value`, with a `backgroundScope` collector for `WhileSubscribed`.
- [ ] Screenshot baselines recorded and committed with the UI change.
- [ ] `./gradlew unitTest` passes.