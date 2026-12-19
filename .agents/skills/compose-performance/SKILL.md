---
name: compose-performance
description: >-
  Sets the Jetpack Compose performance rules for Tachi: stable parameters, remember, lazy list keys,
  derived state, deferred state reads and recomposition. Use whenever you write, edit or review a
  `@Composable` function, a `LazyColumn`, `LazyRow` or lazy grid, or a modifier that reads state.
---

# Compose Performance

## Status and terminology

This skill is normative. The words **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT** and **MAY** show
the strength of a rule:

- **MUST / MUST NOT**: the rule is required. An exception needs a comment with the reason at the code.
- **SHOULD / SHOULD NOT**: the rule is the default. A deviation needs a concrete reason in review.
- **MAY**: the rule is optional.

Source: [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices),
as of December 2026. Compose UI and runtime 1.13 (BOM 2026.12.00).

## Stability

- A `XScreen` or `XContent` parameter MUST be a stable type. CI runs
  `./gradlew checkComposeStability -Ptachi.composeReports=true` and fails on an unstable parameter.
- UI state that holds a collection MUST be annotated `@Immutable`, or use an immutable collection type.
- A type MUST be added to `config/compose-stability.conf` only when it is immutable in practice.
- A composable MUST receive the data it shows, not a ViewModel. Only `XScreen` receives a ViewModel.

## Work in composition

- A composable body MUST NOT sort, filter, parse or format large data. Do that work in the ViewModel
  or the reducer.
- A computation that must stay in composition MUST be wrapped in `remember(key1, key2) { }` with every
  input as a key.
- `remember` MUST be used only for costly work or objects whose identity matters, such as a formatter.
  A key with a costly `equals()` MUST NOT guard a cheap computation.
- Composition MUST NOT write to state that it already read in the same composition. Write state only
  in event callbacks such as `onClick`.

## Lazy layouts

- Every `items` and `itemsIndexed` call MUST pass `key = { it.id }`. The key MUST be unique, stable
  and storable in a `Bundle`: `Long`, `Int` or `String`.
- A key MUST NOT be the list index or `hashCode()`.
- A list with more than one item layout MUST pass `contentType`.
- An item block MUST NOT call `list.indexOf(item)`. Use `itemsIndexed`.
- Values read once for all items, such as `LocalDensity.current` or a collected flow, MUST be read
  above the lazy layout and passed down.
- A list with 10 or fewer fixed items SHOULD use `Column` or `Row`, not a lazy layout.

## Derived and fast-changing state

- Code MUST NOT read fast-changing state directly in composition, such as
  `listState.firstVisibleItemIndex > 0`.
- A cheap condition on fast-changing state MUST use `remember { computedStateOf { ... } }` (runtime 1.13).
- A costly derivation that composition reads several times MUST use `remember { derivedStateOf { ... } }`.
- A state read inside `derivedStateOf` or `computedStateOf` MUST NOT also be a `remember` key.
- Code MUST NOT use `produceState` with `snapshotFlow` for a synchronous derivation.

## Deferred reads

- A frequently changing value that a child needs SHOULD be passed as a lambda: `scrollProvider: () -> Int`.
- A position that changes per frame MUST use `Modifier.offset { IntOffset(x, y) }`, not
  `Modifier.offset(x, y)`.
- A color that animates MUST be drawn with `Modifier.drawBehind { drawRect(color) }`, not
  `Modifier.background(color)`.
- A modifier that takes changing state MUST use its lambda form when one exists.
- `Box`, `Column` and `Row` are inline and do not limit recomposition. A state read inside them
  recomposes the enclosing composable function.

## Measuring

- A performance change MUST be measured on a release build with R8 and the baseline profile. Debug
  builds run without R8, so their numbers do not count.
- Measure scroll jank with the frame timing macrobenchmark. The benchmarking skill has the process.

## Checklist

- [ ] `checkComposeStability` passes; collection state is `@Immutable`.
- [ ] No sorting or filtering in composable bodies.
- [ ] Every lazy `items` call has a stable `key`; mixed layouts have `contentType`.
- [ ] Fast-changing state is read through `computedStateOf`, `derivedStateOf` or a lambda.
- [ ] Per-frame position and color changes use lambda modifiers.