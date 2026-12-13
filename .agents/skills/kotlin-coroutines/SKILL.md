---
name: Kotlin Coroutines
description: >-
  Sets the coroutines and Flow rules for Tachi: scopes, dispatchers, main safety, cancellation,
  exceptions, StateFlow and SharedFlow. Use whenever you write, edit or review code that uses
  `suspend`, `launch`, `async`, `withContext`, `Flow`, `StateFlow`, `Channel` or a `CoroutineScope`.
---

# Kotlin Coroutines

## Status and terminology

This skill is normative. The words **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT** and **MAY** show
the strength of a rule:

- **MUST / MUST NOT**: the rule is required. An exception needs a comment with the reason at the code.
- **SHOULD / SHOULD NOT**: the rule is the default. A deviation needs a concrete reason in review.
- **MAY**: the rule is optional.

Sources: [Android coroutines best practices](https://developer.android.com/kotlin/coroutines/coroutines-best-practices),
[structured-coroutines best practices](https://github.com/santimattius/structured-coroutines/blob/main/docs/BEST_PRACTICES_COROUTINES.md)
(rule codes such as `SCOPE_001` refer to it), as of December 2026. kotlinx-coroutines 1.11.

## What the tools enforce

`./gradlew quality` runs these detekt rules with type resolution. A finding fails the build:

- `GlobalCoroutineUsage`: use of `GlobalScope`.
- `InjectDispatcher`: a hard-coded `Dispatchers.IO`, `Dispatchers.Default` or `Dispatchers.Unconfined`.
- `SuspendFunSwallowedCancellation`: a `try`/`catch` or `runCatching` that swallows cancellation.
- `SuspendFunInFinallySection`: a suspend call in `finally` without `NonCancellable`.
- `SleepInsteadOfDelay`: `Thread.sleep` in a coroutine.
- `RedundantSuspendModifier`: a `suspend` function that never suspends.
- `SuspendFunWithFlowReturnType`: a `suspend` function that returns a `Flow`.
- `SuspendFunWithCoroutineScopeReceiver`: a `suspend` function with a `CoroutineScope` receiver.
- `CoroutineLaunchedInTestWithoutRunTest`: a test that launches coroutines outside `runTest`.

The rules below cover what no tool checks. Do not replace `quality` with the plain `detekt` task: it
skips these rules.

## Scopes

- Code MUST NOT use `GlobalScope` (`SCOPE_001`).
- Code MUST NOT create a scope inline to launch work: `CoroutineScope(...).launch` is forbidden.
- A ViewModel MUST launch its work in `viewModelScope`.
- A composable MUST NOT launch business logic. It MAY use `rememberCoroutineScope` or `LaunchedEffect`
  for UI-only work such as scrolling or showing a snackbar.
- A suspend function that starts parallel work MUST use `coroutineScope { }` so the children end with
  the caller (`SCOPE_003`).
- Parallel work whose parts may fail on their own MUST use `supervisorScope { }` and handle each
  failure (`SCOPE_004`).
- Work that must outlive the screen, such as a download or a backup, MUST run in the app-scoped
  `CoroutineScope` from the Metro graph. The scope MUST be `CoroutineScope(SupervisorJob() + dispatcher)`.
- The caller of an app-scoped launch SHOULD `join()` the `Job` when it must wait for the result.
- Code MUST NOT pass a `Job()` or `SupervisorJob()` to `launch`, `async` or `withContext`
  (`DISPATCH_004`). The new job breaks the parent-child link.
- Code MUST NOT launch into a scope after `cancel()` (`CANCEL_005`). Use `coroutineContext.job.cancelChildren()`
  to reset a scope that stays in use.

## Dispatchers and main safety

- Every suspend function MUST be main-safe: a caller on the main thread MUST NOT need `withContext`.
- The class that does blocking I/O MUST switch with `withContext(ioDispatcher)` inside its own suspend
  function.
- A class MUST receive its dispatcher through the constructor: `private val ioDispatcher: CoroutineDispatcher`.
  Tests then pass a `TestDispatcher`.
- The Metro graph MUST provide dispatchers with qualifiers (`@IoDispatcher`, `@DefaultDispatcher`).
  Create them in `core/common` when the first class needs one.
- CPU work MUST use the default dispatcher. Blocking I/O MUST use the IO dispatcher.
- Code MUST NOT use `Dispatchers.Unconfined` in production (`DISPATCH_003`).
- Code MUST NOT call `runBlocking` in production code (`RUNBLOCK_002`). It blocks the thread and can
  cause an ANR.
- Code MUST NOT nest `withContext` calls with the same dispatcher (`CONCUR_004`).
- Mapping or filtering small lists MUST NOT switch dispatchers.

## launch and async

- Code MUST use `launch` when nobody reads the result (`SCOPE_002`). An `async` that nobody awaits hides
  its exception.
- Code MUST start all `async` calls before the first `await()` (`CONCUR_003`). `async { x() }.await()`
  in one expression MUST be a plain call `x()`.
- A function MUST NOT end with `coroutineScope { launch { } }` (`RUNBLOCK_001`). `coroutineScope` waits
  for the child anyway.
- A function that starts work in an injected scope SHOULD return the `Job` or `Deferred`, or be a
  `suspend` function. Tests then wait for it without `advanceUntilIdle`.

## Cancellation

- A loop of blocking or CPU work MUST call `ensureActive()` or `yield()` in each iteration (`CANCEL_001`).
- A polling loop MUST be `while (isActive) { ...; delay(interval) }` (`CANCEL_002`).
- Code MUST NOT swallow `CancellationException` (`CANCEL_003`). Rethrow it before a broader `catch`, or
  call `ensureActive()` in the `catch`.
- Code MUST NOT use `runCatching` around a suspend call. It catches `CancellationException`.
- Suspending cleanup in `finally` MUST run in `withContext(NonCancellable) { }` (`CANCEL_004`).
- Code SHOULD use `withTimeoutOrNull` (`CANCEL_006`). A `withTimeout` MUST catch
  `TimeoutCancellationException` at the call site.

## Exceptions

- A coroutine launched in `viewModelScope` MUST catch the expected exceptions inside its body and map
  them to UI state. An uncaught exception crashes the app.
- A domain error MUST extend `Exception`, never `CancellationException` (`EXCEPT_002`). A
  `CancellationException` does not propagate to the parent.
- Code MUST NOT use `launch(SupervisorJob())` to isolate one child (`EXCEPT_001`).
- A `try`/`catch` around `await()` inside the same `coroutineScope` does not stop the failure
  (`EXCEPT_004`). Wrap the whole `coroutineScope` call, or catch inside the child.
- A `CoroutineExceptionHandler` MAY log uncaught failures of the app scope. It MUST NOT replace
  catching expected errors.

## Flow

- The data layer MUST expose one-shot operations as `suspend` functions and changing data as `Flow`.
- A `flow { }` builder MUST NOT do blocking work (`FLOW_001`). Use `flowOn(ioDispatcher)` or suspend APIs.
- `map` and `filter` MUST be pure. Side effects such as logging go in `onEach` (`FLOW_008`).
- A flow chain that a scope collects MUST have `catch { }` before `collect` or `launchIn` (`FLOW_005`).
- Code MUST use `collectLatest` only when cancelling the previous work is correct, for example a search
  query (`FLOW_003`).
- Code MUST NOT use `launchIn(GlobalScope)` or `launchIn(CoroutineScope(...))` (`FLOW_007`).
- A `MutableSharedFlow` MUST set `replay`, `extraBufferCapacity` and `onBufferOverflow` explicitly (`FLOW_004`).
- A `Channel` MUST have a defined `close()` call, or be created with `produce { }` (`CHANNEL_001`).
  `consumeEach` MUST have one consumer only (`CHANNEL_002`).
- Callback APIs MUST be wrapped with `suspendCancellableCoroutine` or `callbackFlow` with
  `awaitClose { }` (`ARCH_001`).

## StateFlow in ViewModels

- A ViewModel MUST expose state as `StateFlow<XUiState>` and MUST NOT expose a `MutableStateFlow`
  (`FLOW_010`).
- The private state MUST be `private val _state = MutableStateFlow(XUiState())`, exposed with
  `_state.asStateFlow()`.
- The ViewModel MUST change state only through the reducer: `_state.update { it.reduce(event) }`.
- State built from an upstream flow MUST use `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.
  It MUST NOT use `SharingStarted.Eagerly` (`FLOW_006`).
- A cold `Flow` that several collectors read MUST be shared with `stateIn` or `shareIn` (`FLOW_002`).
- A ViewModel MUST NOT send one-off events to the UI through a `Channel` or `SharedFlow`. Put the event
  in the UI state, and let the UI report back when it handled it.
- The UI MUST collect with `collectAsStateWithLifecycle()`. `collectAsState()` is allowed only in
  `@Preview` functions.

## Checklist

- [ ] No `GlobalScope`, inline `CoroutineScope(...)`, `runBlocking` or `Dispatchers.Unconfined`.
- [ ] Dispatchers come from the constructor; blocking work is inside the class that owns it.
- [ ] No `async` without `await`; all `async` calls start before the first `await`.
- [ ] `CancellationException` is rethrown; no `runCatching` around suspend calls.
- [ ] Suspending cleanup uses `NonCancellable`.
- [ ] Flow chains have `catch` before `collect`; `map` is pure.
- [ ] `stateIn` uses `WhileSubscribed(5_000)`; no public `MutableStateFlow`.
- [ ] `./gradlew quality` passes.