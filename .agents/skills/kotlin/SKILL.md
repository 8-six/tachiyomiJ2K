---
name: Kotlin
description: >-
  Sets the Kotlin rules for Tachi: naming, file layout, idioms, null safety, preconditions and
  exceptions, on top of what ktlint and detekt enforce. Use whenever you write, edit or review a
  `.kt` or `.kts` file in this repository.
---

# Kotlin

## Status and terminology

This skill is normative. The words **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT** and **MAY** show
the strength of a rule:

- **MUST / MUST NOT**: the rule is required. An exception needs a comment with the reason at the code.
- **SHOULD / SHOULD NOT**: the rule is the default. A deviation needs a concrete reason in review.
- **MAY**: the rule is optional.

Sources: [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html) and
[Kotlin exceptions](https://kotlinlang.org/docs/exceptions.html), as of December 2026.

## What the tools enforce

- Code MUST pass `./gradlew quality`. It runs ktlint (`ktlint_official`, maximum line length 120) and
  detekt with type resolution and `allRules`.
- Authors MUST run `./gradlew ktlintFormat` instead of formatting by hand.
- A `@Suppress` MUST name one detekt rule or compiler warning and MUST have a comment with the reason.
- Authors MUST NOT add a rule to `config/detekt/detekt.yml` to silence one finding. Fix the code, or
  suppress at the declaration.
- The ruleset `tachi` (`tools/ktlint-rules`) enforces the blank-line rules of `AGENTS.md`, section
  "Readability". `ktlintFormat` fixes them. It also reports class members out of order and overloads
  that are not next to each other. Fix those by hand: moving members can change behavior.

## Files and declarations

- A file with one class MUST have the class name, for example `StartViewModel.kt`.
- A file with only top-level functions MUST have a name that says what they do, for example
  `ChapterSorting.kt`. It MUST NOT be named `Utils.kt`, `Helpers.kt` or `Extensions.kt`.
- A file SHOULD have 400 lines or fewer. Split it by responsibility when it grows past that.
- Class members MUST be in this order: properties and `init` blocks, secondary constructors, functions,
  `companion object` (`tachi:class-member-order`). Nested classes may sit anywhere.
- Overloads of one function MUST be next to each other (`tachi:overloads-adjacent`).
- Related functions MUST stay next to each other. Do not sort functions by name or visibility.
- An implementation of an interface SHOULD keep the member order of the interface.
- Several related declarations MAY share a file. A file SHOULD still read top to bottom: the main
  declaration first, then what it uses.
- An extension function used by one class MUST be `private` in that class's file.
- Declarations MUST have the smallest visibility that works: `private`, then `internal`, then public.

## Naming

- Packages MUST be lowercase with no underscores: `eu.kanade.tachiyomi.feature.library`.
- Classes and objects MUST use `UpperCamelCase`. Functions, properties and local variables MUST use
  `lowerCamelCase`.
- `@Composable` functions that return `Unit` MUST use `UpperCamelCase`.
- `const val` and top-level or `object` `val`s that hold deeply immutable data MUST use
  `SCREAMING_SNAKE_CASE`.
- A private mutable backing property MUST use the `_` prefix: `_state` behind `state`.
- Acronyms of three letters or more MUST capitalize only the first letter: `HttpClient`, `XmlParser`.
  Two-letter acronyms stay upper case: `IOStream`.
- Names MUST NOT use `Manager`, `Helper`, `Util` or `Wrapper`. Name the responsibility instead.
- A function that returns a changed copy MUST use a past participle or adjective (`sorted`), and a
  function that mutates MUST use a verb (`sort`).
- An implementation of an interface MUST be named after what makes it different
  (`SqlDelightLibraryRepository`, `FakeLibraryRepository`). Use the `Default` prefix only when nothing
  else differs.
- Test functions in `src/test` MUST use backtick sentences: ``fun `clicking a section selects it`()``.
  Code in `src/androidTest` MUST NOT use backtick names. Android runs them only on API 30 and later.

## Idioms

- Code MUST use `val` unless the value changes after initialization.
- Read-only collections MUST use the read-only types (`List`, `Set`, `Map`) and `listOf`, `setOf`,
  `mapOf`, `buildList`.
- Functions SHOULD use default parameter values instead of overloads.
- A call with a `Boolean` argument, or with several arguments of the same type, MUST use named arguments.
- Code SHOULD use `if`, `when` and `try` as expressions instead of assigning a `var` in each branch.
- Code MUST use `if` for two branches and `when` for three or more.
- A `when` on a sealed type or enum MUST list every case and MUST NOT have an `else` branch. Then the
  compiler reports a new case.
- A no-argument function that is cheap, does not throw and returns the same value for the same state
  SHOULD be a property.
- Ranges MUST use `0..<n`, not `0..n - 1`.
- Code MUST use string templates instead of `+` concatenation. User-visible text comes from
  `strings.xml` and MUST NOT be built from parts.
- A lambda MUST name its parameter when it is nested or longer than one line. `it` is for short,
  non-nested lambdas.
- A function MUST NOT end with a labeled `return@label`. Restructure the lambda.
- `infix` MUST be used only for symmetric, non-mutating operations.
- Code SHOULD use a `for` loop instead of `forEach` unless the receiver is nullable or the call is in
  the middle of a chain.

## Null safety

- Code MUST NOT use `!!`. Use `?.`, `?:`, a smart cast, `requireNotNull` or `checkNotNull`.
- Code MUST use the `OrNull` functions when absence is a normal case: `firstOrNull`, `getOrNull`,
  `toIntOrNull`, `singleOrNull`.
- A value from a Java API (platform type) that leaves a function or property MUST get an explicit
  Kotlin type.
- A nullable `Boolean` MUST be compared explicitly: `if (enabled == true)`.
- Code MUST NOT use `lateinit` for a value that the constructor can receive.

## Preconditions and exceptions

The precondition functions MUST be used for these cases:

- `require(condition) { message }` checks an argument. It throws `IllegalArgumentException`.
- `requireNotNull(value) { message }` checks a nullable argument and returns it.
- `check(condition) { message }` checks object state. It throws `IllegalStateException`.
- `checkNotNull(value) { message }` checks nullable state and returns it.
- `error(message)` marks a branch that must never run, for example an impossible `when` case.

Rules for preconditions and exceptions:

- The message lambda MUST include the bad value: `require(count >= 0) { "count must be >= 0, was $count" }`.
- A precondition MUST be used only when the function cannot continue. Expected failures, such as a
  network error or a missing file, MUST be values: a sealed result type or `Result`.
- A function that always throws MUST declare the return type `Nothing`.
- Code MUST catch the most specific exception type (`IOException`), not `Exception` or `Throwable`.
  detekt `TooGenericExceptionCaught` reports this.
- Code MUST NOT catch `Error` subclasses such as `OutOfMemoryError`.
- A rethrown or wrapped exception MUST keep the cause: `ParseException("Bad chapter list", e)`.
- An unused caught exception MUST be named `_`: `catch (_: NumberFormatException)`.
- A custom exception MUST be a class, never an `object`. An exception carries its own stack trace.
- A family of errors SHOULD extend one `sealed class` that extends `Exception`.
- A custom exception MUST NOT extend `CancellationException`. The coroutines skill explains why.
- Code MUST close an `AutoCloseable` with `use { }`, not with `try`/`finally`.
- `TODO("reason")` MUST NOT reach `next`. It throws `NotImplementedError` at run time.

## Comments and KDoc

- Comments MUST follow `AGENTS.md`, section "Anti-slop policy": explain why, never what.
- KDoc MUST reference parameters inline as `[name]`. It MUST NOT use `@param` or `@return` to repeat
  the signature.

## Checklist

- [ ] `./gradlew ktlintFormat` and `./gradlew quality` pass.
- [ ] No `!!`, no `lateinit` that the constructor can replace.
- [ ] No `else` branch in a `when` over a sealed type or enum.
- [ ] Named arguments for `Boolean` parameters.
- [ ] Preconditions carry the bad value in their message.
- [ ] Specific exception types only; causes kept; no custom `CancellationException`.
- [ ] No `Utils`, `Helper` or `Manager` names.
- [ ] Blank lines follow `AGENTS.md`, section "Readability".