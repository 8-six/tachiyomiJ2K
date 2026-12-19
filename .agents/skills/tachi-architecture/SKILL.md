---
name: tachi-architecture
description: >-
  Sets the architecture rules for Tachi: layers, repositories, use cases, ViewModels, UI state,
  unidirectional data flow, Navigation 3, Metro dependency injection and lifecycle effects. Use
  whenever you add or review a screen, ViewModel, repository, use case, data source, module or Metro
  binding.
---

# Tachi Architecture

## Status and terminology

This skill is normative. The words **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT** and **MAY** show
the strength of a rule:

- **MUST / MUST NOT**: the rule is required. An exception needs a comment with the reason at the code.
- **SHOULD / SHOULD NOT**: the rule is the default. A deviation needs a concrete reason in review.
- **MAY**: the rule is optional.

Source: [Android architecture recommendations](https://developer.android.com/topic/architecture/recommendations),
adapted to Metro and Navigation 3, as of December 2026. `AGENTS.md` has the module map (detail in
`docs/references/module-map.md`); `docs/rules/kotlin-style.md` has the naming table.

## Layers

- The app MUST have a UI layer and a data layer. A domain layer (use cases) is optional.
- Composables and ViewModels MUST NOT use a data source directly: no SQLDelight queries, network
  clients, `SharedPreferences`, DataStore or file APIs. They MUST go through a repository.
- Every data source MUST have a repository in front of it, even when the repository has one source.
- The data layer MUST hold the business logic that is about data: caching, merging, conflict rules.
- A use case MUST exist only when two or more ViewModels share the logic, or when one ViewModel's logic
  is too large to test as one class.
- A use case MUST have one public `operator fun invoke` and MUST be named `VerbNounUseCase`,
  for example `GetLibraryUseCase`.
- Layers MUST talk through `suspend` functions and `Flow`. The coroutines skill has the rules.

## Models

- The data layer MUST map database rows and network models to app models before they leave the
  repository.
- A network model MUST NOT reach a ViewModel.
- A `XUiState` MAY contain app models. It MUST NOT contain database or network models.
- A repository stream MUST be named `getXStream(): Flow<X>`, or `getXsStream(): Flow<List<X>>` for lists.

## ViewModels

- A ViewModel MUST exist only for a screen: a Navigation 3 entry. Reusable composables MUST use plain
  state holder classes or hoisted state.
- A ViewModel MUST NOT hold a `Context`, `Activity`, `Resources`, `View` or `Lifecycle`. It MUST NOT
  extend `AndroidViewModel`.
- A ViewModel MUST receive its dependencies through the constructor. The Metro graph builds it.
- A ViewModel MUST expose one `state: StateFlow<XUiState>`. A second `StateFlow` is allowed only for
  data that has no relation to the first.
- A ViewModel MUST expose one entry point for UI input: `fun onEvent(event: XEvent)`.
- A ViewModel MUST NOT expose a `suspend` function that returns data. It launches the work in
  `viewModelScope` and puts the result in the state.
- The ViewModel MUST pass every state change through the pure reducer `XUiState.reduce(event)`.

## UI state and events

- `XUiState` MUST be one immutable `data class` per screen. It MUST hold loading, content and error
  state together, or use a `sealed interface` when the states exclude each other.
- `XUiState` MUST be annotated `@Immutable` when it holds a collection.
- `XEvent` MUST be a `sealed interface`. Each case names a user action in the past tense or as a
  request: `SectionClicked`, `RefreshRequested`.
- The reducer MUST be a pure function with no I/O, no coroutines and no time source.
- A one-off effect, such as a snackbar message or a navigation request, MUST be a field in `XUiState`.
  The UI MUST send an event (for example `MessageShown`) after it handles the effect.

## Screens and navigation

- Each screen MUST have a `XScreen` composable that reads the ViewModel, and a `XContent` composable
  that receives `state` and `onEvent` only.
- `XScreen` MUST collect state with `collectAsStateWithLifecycle()`.
- The app MUST have one activity, `MainActivity`. Each screen MUST be a Navigation 3 entry with a
  `XRoute` key.
- A route key MUST be `@Serializable` and MUST hold only IDs and primitive values, never whole models.
- Navigation entries MUST use `rememberSaveableStateHolderNavEntryDecorator()` and
  `rememberViewModelStoreNavEntryDecorator()`, so each entry keeps its own state and ViewModel.
- A ViewModel MUST be created in its entry with `viewModel { graph.xViewModel }` or a Metro ViewModel
  factory. It MUST NOT be created in a reusable composable.
- Navigation state MUST live in the back stack, not in a ViewModel.

## Dependency injection

- All dependencies MUST come from the Metro graph through constructor injection (`@Inject`).
- A feature module MUST contribute bindings with `@ContributesBinding(AppScope::class)` or
  `@ContributesTo(AppScope::class)`. It MUST NOT edit `AppGraph` for each binding.
- A binding MUST be scoped (`@SingleIn(AppScope::class)`) only when it holds shared mutable state, or
  when it is costly to create and used in many places.
- A class MUST depend on an interface when tests need a fake of it.
- Code MUST NOT read the graph from inside a class (service locator). Only the composition root
  (`App`, `MainActivity`, navigation entries) reads the graph.

## Lifecycle

- UI code MUST NOT override `Activity` lifecycle callbacks to run screen logic.
- Synchronous start/stop work MUST use `LifecycleStartEffect`, with cleanup in `onStopOrDispose`.
- Synchronous resume/pause work MUST use `LifecycleResumeEffect`.
- A lambda that a long-lived effect calls later MUST be wrapped in `rememberUpdatedState`.

## Release performance

- Release and nightly builds MUST keep R8 full mode and resource shrinking on.
- The app MUST ship a baseline profile and a startup profile. The benchmarking skill has the process.

## Checklist

- [ ] No data source call in a composable or ViewModel.
- [ ] No `Context` or `AndroidViewModel` in a ViewModel.
- [ ] One `state: StateFlow<XUiState>` and one `onEvent(XEvent)` per ViewModel.
- [ ] State changes only through the pure reducer.
- [ ] One-off effects are state fields, not `Channel` events.
- [ ] Route keys hold IDs only.
- [ ] Bindings are contributed from the feature module; no service locator calls.