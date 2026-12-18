---
id: kotlin-style
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Kotlin style

Load the [kotlin](../../.agents/skills/kotlin/SKILL.md) skill before you write or review a `.kt` or
`.kts` file, and [kotlin-coroutines](../../.agents/skills/kotlin-coroutines/SKILL.md) before you use
`suspend`, `Flow`, `StateFlow`, `Channel` or a `CoroutineScope`. Blank-line rules are in
[readability.md](readability.md); comment rules in [anti-slop.md](anti-slop.md).

## Style

- ktlint, `ktlint_official` code style, maximum line length 120. Run `./gradlew ktlintFormat`.
- Prefer `val`. Prefer expressions (`when`, `if`) to mutable temporaries.
- No `!!`. Handle null explicitly or use `checkNotNull` with a message.
- Kotlin warnings are errors. Do not suppress a warning without a comment that says why.
- Comments and KDoc follow the anti-slop policy: explain why, never what. A KDoc followed directly
  by a `//` comment fails ktlint (`no-consecutive-comments`).
- ktlint `standard:mixed-condition-operators`: no `a || b && c` without parentheses.
- minSdk is 29. Never call an API above it: Android Lint `NewApi` fails CI.

## Naming

| Kind              | Pattern                     | Example                     |
| ----------------- | --------------------------- | --------------------------- |
| Stateful screen   | `XScreen`                   | `StartScreen`               |
| Stateless content | `XContent`                  | `StartContent`              |
| ViewModel         | `XViewModel`                | `StartViewModel`            |
| UI state          | `XUiState`                  | `StartUiState`              |
| Events            | `XEvent` (sealed interface) | `StartEvent.SectionClicked` |
| Navigation key    | `XRoute`                    | `StartRoute`                |
| Test tag          | `X_TAG` constant            | `START_LIST_TAG`            |

One top-level class per file. The file name matches the class name.

## Errors

- Model expected failures as values (a sealed result type or `Result`). Throw only for programmer
  errors.
- Never swallow an exception. Log it, or map it to an error state that the UI shows.
- Error messages say what failed and what the user can do.

## Coroutines

- `viewModelScope` in ViewModels. No `GlobalScope`.
- Inject dispatchers. Never hard-code `Dispatchers.IO` inside a class that tests need to control.
- Use `kotlinx-coroutines-test` (`runTest`) in tests.
- Never block the main thread. Disk and network work runs on an injected IO dispatcher.

## Detekt rules that often fail

detekt runs strict (`config/detekt/detekt.yml`, plus compose-rules in Compose modules). These rules
fail most often in this codebase:

- `OneTopLevelClassOrObjectPerFile`, `UseDataClass`.
- `LongParameterList` (more than 5 parameters), `ReturnCount` (at most 2).
- `NamedArguments` and `UnnamedParameterUse`: name the arguments of calls with more than 3
  arguments, and of `replace()`.
- `BooleanPropertyNaming`: an `is`, `has` or similar prefix, also for `Boolean?`.
- `MultilineLambdaItParameter`: name the parameter of a multi-line lambda.
- `ReplaceSafeCallChainWithRun`, `CascadingCallWrapping`, `UnnecessaryParentheses`,
  `UnnecessaryLet`, `UseOrEmpty`, `CouldBeSequence`, `MissingUseCall`.
- `ElseCaseInsteadOfExhaustiveWhen`, `MaxLineLength` (120).
- Typed rules such as `InjectDispatcher` and `SuspendFunSwallowedCancellation` run only in the typed
  tasks (`detektDebug`, `detektMain`), which `quality` runs. See [gradle-build.md](gradle-build.md).
