# Tachi: agent and contributor rules

Tachi is an Android manga reader, rebuilt from an empty project on the `next` branch of
`8-six/tachiyomiJ2K`. It keeps the Tachiyomi identity (application id `eu.kanade.tachiyomi`,
launcher activity `eu.kanade.tachiyomi.ui.main.MainActivity`, launcher icons) so that icon packs and
extensions keep working. `CLAUDE.md` is a symlink to this file. Edit this file only.

## Subagent workflow (mandatory)

Work MUST be split across subagents with clean context. The main session is the orchestrator and
does not do all implementation itself.

- **Orchestrator (main session):** slices the work, writes self-contained briefs, owns git commits
  and pushes, updates `CHANGELOG.md`, `.agents/docs/TODO.md` and journals, resolves review findings,
  runs the final gate and owns device leases.
- **Implementer (`general`):** one fresh agent per coherent code change. It reads `AGENTS.md` and
  the matching skills, implements code and tests in its assigned files, runs targeted verification,
  and reports changed files, commands, results and open risks. It MUST NOT commit or push.
- **Reviewer (`Review`):** one fresh read-only agent per change before commit. It reviews the diff
  against `AGENTS.md`, the specs and the tests, and returns findings ordered by severity with file
  and line references and a verdict. It MUST NOT edit files.
- **Device verifier (`general`):** one fresh agent for device-only validation. It uses only the
  assigned device, follows the device rules, records commands and evidence, and MUST NOT edit code
  or commit.

Rules:

- Every brief MUST include the goal, worktree path, file scope, relevant rules and skills, exact
  verification commands and the expected output. Never pass the main conversation transcript.
- One writer per worktree at a time. Read-only reviews and the final gate or device run MAY overlap
  only when they do not edit the same files or use the same device or build lock.
- A code change MUST pass a clean-context Reviewer before commit. Fix findings or record why they
  are rejected.
- The orchestrator verifies the final state, runs the full gate, kills its own build daemons and
  updates `TODO.md` before ending the turn.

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

| Path                                                                                       | Gradle path              | Content                                                                              |
| ------------------------------------------------------------------------------------------ | ------------------------ | ------------------------------------------------------------------------------------ |
| `app`                                                                                      | `:app`                   | `App` (Application), `MainActivity`, Metro graph, Navigation 3 display, start screen |
| `core/designsystem`                                                                        | `:core:designsystem`     | `TachiTheme`: dynamic color, typography, shapes                                      |
| `benchmark`                                                                                | `:benchmark`             | Macrobenchmarks and the baseline profile generator (device only)                     |
| `tools/ktlint-rules`                                                                       | `:tools:ktlint-rules`    | Custom ktlint ruleset `tachi`: blank-line, class-member-order and overload rules     |
| `microbenchmark`                                                                           | `:microbenchmark`        | JVM microbenchmark sample (kotlinx-benchmark)                                        |
| `build-logic`                                                                              | included build           | Convention plugins                                                                   |
| `core/network`                                                                             | `:core:network`          | OkHttp client, DNS-over-HTTPS, cookies, Cloudflare handling                          |
| `core/backup`                                                                              | `:core:backup`           | Legacy J2K backup codec and library backup snapshots                                 |
| `core/data`                                                                                | `:core:data`             | SQLDelight repositories, file preferences, reading progress and restore              |
| `core/database`                                                                            | `:core:database`         | SQLDelight schema, migrations and queries                                            |
| `core/domain`                                                                              | `:core:domain`           | Domain models and library, catalog, session and migration logic                      |
| `core/preferences`                                                                         | `:core:preferences`      | Typed preferences, J2K keys and defaults, source preferences, typed snapshots        |
| `core/ui`                                                                                  | `:core:ui`               | Shared Compose components, cover images, cover palette and UI states                 |
| `core/common`                                                                              | none yet                 | Placeholder                                                                          |
| `core/testing`                                                                             | `:core:testing`          | JUnit Jupiter main dispatcher extension for coroutine tests                          |
| `core/novel`                                                                               | none yet                 | Novel document model and EPUB parsing, shared by the novel reader and novel sources  |
| `core/extension`                                                                           | `:core:extension`        | Extension loading, installing and trust                                              |
| `core/download`                                                                            | `:core:download`         | Download layout, index, queue, downloader and offline reading for manga and novel    |
| `core/track`                                                                               | none yet                 | Trackers: AniList, MyAnimeList, Kitsu, MangaUpdates                                  |
| `feature/library`                                                                          | `:feature:library`       | Library list and backup import                                                       |
| `feature/updates`, `feature/history`, `feature/browse`, `feature/settings`, `feature/more` | none yet                 | Placeholders                                                                         |
| `feature/manga`                                                                            | `:feature:manga`         | Entry details and chapter list                                                       |
| `feature/reader/manga`                                                                     | `:feature:reader:manga`  | Manga reader: paged viewer over local pages                                          |
| `feature/reader/novel`                                                                     | `:feature:reader:novel`  | Novel reader: text view over local EPUB content                                      |
| `feature/reader/shared`                                                                    | `:feature:reader:shared` | Shared reader contracts: content loader, errors, chapter bar                         |
| `feature/extensions`                                                                       | none yet                 | Extension list, install, update, trust UI                                            |
| `feature/downloads`                                                                        | none yet                 | Download queue screen                                                                |
| `feature/migration`                                                                        | `:feature:migration`     | Move entries between sources                                                         |
| `feature/webview`                                                                          | `:feature:webview`       | WebView for source login and Cloudflare challenges                                   |
| `source-api`                                                                               | `:source-api`            | Extension API host side. Keeps the `eu.kanade.tachiyomi.source` ABI                  |
| `source-local`                                                                             | `:source-local`          | Local source: folders, CBZ, ZIP, EPUB                                                |
| `source-novel-plugins`                                                                     | `:source-novel-plugins`  | LNReader-compatible novel plugins (JavaScript runtime)                               |
| `updater`                                                                                  | none yet                 | Notify-and-download updater                                                          |
| `e2e/maestro`                                                                              | none                     | Maestro flows                                                                        |
| `docs`                                                                                     | none                     | Project documents, such as `docs/performance.md`                                     |

Rule: **add a module to `settings.gradle.kts` only when its folder has code.** An empty folder holds
a `.gitkeep` and nothing else. An empty module still costs configuration time in every build.

To add a module:

1. Create `build.gradle.kts` with one convention plugin: `tachi.android.library`,
   `tachi.kotlin.jvm`, plus `tachi.android.compose` for Compose code.
2. Add it to `include(...)` in `settings.gradle.kts`, in alphabetical order.
3. Remove the `.gitkeep`.
4. Update the table above in the same commit.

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

## Feature module layout

Each feature module uses the same package layout. `feature/library`, `feature/reader/manga` and
`feature/reader/novel` hold the template. Nested folders such as `feature/reader/manga` become
Gradle paths such as `:feature:reader:manga`.

```text
feature/<name>/src/main/kotlin/eu/kanade/tachiyomi/feature/<name>/
  screens/     XScreen (stateful) and XContent (stateless) for each screen
  components/  composables that the screens share
  overlays/    bottom sheets, dialogs, menus
  state/       ViewModels, UI state, events, reducers
```

## Code standards

### Kotlin style

- ktlint, `ktlint_official` code style, maximum line length 120. Run `./gradlew ktlintFormat`.
- Prefer `val`. Prefer expressions (`when`, `if`) to mutable temporaries.
- No `!!`. Handle null explicitly or use `checkNotNull` with a message.
- Kotlin warnings are errors. Do not suppress a warning without a comment that says why.
- Comments and KDoc follow the anti-slop policy below: explain why, never what.

### Naming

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

### State, UDF and ViewModels

- The UI state is one immutable `data class` per screen, annotated `@Immutable` when it holds
  collections.
- The UI sends events (`onEvent(XEvent)`). The ViewModel applies them with a pure reducer
  (`XUiState.reduce(event)`). Test the reducer with plain JUnit tests.
- The ViewModel exposes `StateFlow<XUiState>`, never a `MutableStateFlow`.
- `XScreen` reads the ViewModel with `collectAsStateWithLifecycle()` and calls `XContent(state,
  onEvent)`.
- `XContent` has no ViewModel, no flows and no side effects. Tests and previews call it directly.
- No business logic in composables. A ViewModel, use case or repository owns it.

### Compose

- Every public composable that emits UI takes `modifier: Modifier = Modifier` as its first optional
  parameter, and applies it to the root only.
- Add a `@Preview` for each `XContent`. Previews call `TachiTheme(dynamicColor = false)`.
- Screen-level composables (`*Screen`, `*Content`) take only stable parameters. CI checks this from
  the Compose compiler reports. Add a type to `config/compose-stability.conf` only when it is
  immutable.
- Touch targets are at least 48 dp. Every icon button and image has a content description, or
  `contentDescription = null` when it is decorative.
- Use Material 3 components and theme tokens. No hard-coded colors outside `core/designsystem`.
- Load the matching skill in `.agents/skills/` before you design or review UI.

### Dependency injection

- Metro. The graph is `AppGraph` in `:app`, scoped to `AppScope`.
- Constructor injection with `@Inject`. Feature modules contribute bindings with
  `@ContributesBinding(AppScope::class)` and similar annotations.
- No service locator calls inside classes. Pass dependencies through constructors.

### Database

- SQLDelight in `core/database` when it gets code. Put the schema in `.sq` files.
- Every schema change needs a migration (`.sqm`) and a migration test. `verifyMigrations` is on.
- Backup and restore must cover every table that holds user data.

### Errors

- Model expected failures as values (a sealed result type or `Result`). Throw only for programmer
  errors.
- Never swallow an exception. Log it, or map it to an error state that the UI shows.
- Error messages say what failed and what the user can do.

### Coroutines

- `viewModelScope` in ViewModels. No `GlobalScope`.
- Inject dispatchers. Never hard-code `Dispatchers.IO` inside a class that tests need to control.
- Use `kotlinx-coroutines-test` (`runTest`) in tests.
- Never block the main thread. Disk and network work runs on an injected IO dispatcher.

### Strings and localization

- Every user-visible string goes in `res/values/strings.xml`. No literals in composables.
- Translators own the other locales. Do not edit them by hand.
- Use plurals and format arguments, never string concatenation.

### Accessibility

- Test with TalkBack, font scale 1.3 and 2.0, and both themes.
- Use semantic roles (`Role.Button`, `selectable`, `toggleable`) so the screen reader announces
  state.
- Contrast follows the Material 3 color roles. Do not lower it.

## Readability

Code must not be cramped. Add the blank lines that a human reader would add to separate ideas.

### Enforced by tools

| Rule                                                                                          | Tool                                                                              |
| --------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------- |
| Maximum line length 120                                                                       | ktlint, `.editorconfig`                                                           |
| At most one consecutive blank line                                                            | ktlint `no-consecutive-blank-lines`                                               |
| No blank line before `}`                                                                      | ktlint `no-blank-line-before-rbrace`                                              |
| No blank line after `{` of a function or class body                                           | ktlint `no-empty-first-line-in-method-block`, `no-empty-first-line-in-class-body` |
| Blank line before `if`, `when`, `for`, `while`, `do`, `try`, `return`, `throw` (rule 1 below) | `tachi:blank-line-before-statement` (autocorrects)                                |
| Blank line after a multi-line block (rule 2 below)                                            | `tachi:blank-line-after-block` (autocorrects)                                     |
| Blank line between declarations and the code after them (rule 3 below)                        | `tachi:blank-line-after-declarations` (autocorrects)                              |
| Class members in order: properties and `init`, secondary constructors, functions, companion   | `tachi:class-member-order` (reports only)                                         |
| Overloads of a function next to each other                                                    | `tachi:overloads-adjacent` (reports only)                                         |
| JSON, YAML, TOML, Markdown layout, 2-space indent, no trailing commas in JSON                 | dprint                                                                            |

### Blank line rules

The custom ktlint ruleset `tachi` (`tools/ktlint-rules`) enforces rules 1 to 3, and `ktlintFormat`
fixes them. Run `./gradlew ktlintFormat` instead of spacing code by hand. Rule 4 comes from the
standard ktlint rules, except a blank line after `{` of a lambda, which reviewers check.

1. A blank line before `if`, `when`, `for`, `while`, `do`, `try`, `return` and `throw` when the
   statement is not the first statement in its block.
2. A blank line after the closing `}` of a multi-line block when another statement follows in the
   same block.
3. A blank line between a group of `val`/`var` declarations and the logic that follows.
4. At most one consecutive blank line. No blank line right after `{` or right before `}`.

The rules apply to statements in function bodies, lambdas and blocks. They do not apply to class
members, to the first statement of a block, or to a one-line expression such as `if (x) return y`.
`else`, `else if`, `catch` and `finally` continue their statement: never put a blank line before
them.

Before:

```kotlin
fun progress(chapters: List<Chapter>): Float {

    val read = chapters.count { it.read }
    val total = chapters.size
    if (total == 0) {
        return 0f
    }
    chapters.forEach {
        log(it)
    }
    return read.toFloat() / total
}
```

After:

```kotlin
fun progress(chapters: List<Chapter>): Float {
    val read = chapters.count { it.read }
    val total = chapters.size

    if (total == 0) {
        return 0f
    }

    chapters.forEach {
        log(it)
    }

    return read.toFloat() / total
}
```

### YAML, JSON and TOML

- 2-space indent everywhere (dprint).
- YAML: a blank line between top-level keys, between jobs, and between steps. dprint keeps these
  blank lines but does not add them, so add them by hand.
- JSON: no trailing commas, 2 spaces (dprint).
- TOML: a blank line between tables. Group related keys and separate the groups with one blank line.

Before:

```yaml
on:
  push:
jobs:
  test:
    steps:
      - uses: actions/checkout@<sha> # v7.0.1
      - run: ./gradlew unitTest
```

After:

```yaml
on:
  push:

jobs:
  test:
    steps:
      - uses: actions/checkout@<sha> # v7.0.1

      - run: ./gradlew unitTest
```

## Anti-slop policy

Slop is content that looks finished but carries no information: filler comments, boilerplate docs,
speculative code, vague commit messages, inflated reports. It costs every future reader time. Remove
it on sight, in your own changes and in the code you touch.

### Code

- Write the smallest change that fully solves the task. No unrequested features, options, flags or
  abstractions "for later".
- No interface with one implementation, no wrapper that only forwards, no helper used once, unless a
  test or a module boundary needs it.
- No dead code, commented-out code, unused parameters or `TODO` without an issue link.
- No defensive checks for states that cannot happen. Fail loudly on programmer errors.
- Do not add a dependency for something a few lines of code or the standard library already do.

### Comments

- Default to no comment. Good names and small functions explain what the code does.
- A comment explains **why**: a constraint, a workaround, a non-obvious decision, a link to a bug.
  Never what the next line does, never the history of the change ("now uses", "changed to").
- No KDoc that repeats the signature (`/** The start screen. */` on `StartScreen`). Write KDoc only
  for a public API whose contract is not obvious from its name and types: units, threading,
  nullability, side effects, errors.
- No section-banner comments (`// Gradle`, `# IDE`) in config files. Blank lines group the content.
- No comment that repeats AGENTS.md. Link to the section when the rule is easy to break at that
  spot.

### Documentation and reports

- State facts. No marketing words ("robust", "seamless", "blazing fast", "powerful",
  "comprehensive").
- No filler openings or closings ("Great question", "In summary", "I hope this helps").
- Every number has a source: a command, a date and a machine. Never claim a test, a measurement or a
  speed-up that did not happen. Say what you did not verify.
- One fact in one place. Link to it instead of copying it.

### UI copy

- Short, concrete labels. No exclamation marks, emoji or decorative text in the UI.
- Error messages say what failed and what the user can do, not "Something went wrong".
- Load `.agents/skills/m3-content-design` before you write or review UI strings.

### Commits and pull requests

- The subject says what changed. No body. No "various fixes", "update files" or "WIP".
- No generated summaries that list every touched file. Reviewers read the diff.

### Review

Reviewers, human or agent, reject slop the same way they reject a bug. When you delete slop in a
file you touch, do it in a separate `style` or `refactor` commit if the change is large.

## Tests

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

- JUnit Jupiter for plain tests. Robolectric and Compose UI tests use JUnit 4 rules; the vintage
  engine runs them on the JUnit Platform.
- Every unit test run compares screenshots (`roborazzi.test.verify=true`). After an intended UI
  change, record new baselines and commit them with the change: `./gradlew :app:recordRoborazziDebug
  -Proborazzi.test.verify=false -Proborazzi.test.record=true`.
- Robolectric runs SDK 36 (`src/test/resources/robolectric.properties`) until it supports 37.

## Performance

Four layers. The first two run on every push and are cheap. The last two need time or a device.

| Layer             | What                                                                                   | When                                                | Command                                                                                |
| ----------------- | -------------------------------------------------------------------------------------- | --------------------------------------------------- | -------------------------------------------------------------------------------------- |
| Compose stability | Fails when a `*Screen` or `*Content` composable has an unstable parameter              | CI, every push                                      | `./gradlew checkComposeStability -Ptachi.composeReports=true`                          |
| APK size budget   | Fails when a release APK is larger than `tachi.apkSizeBudgetKiB` (`gradle.properties`) | CI, every push                                      | `./gradlew :app:assembleRelease :app:checkReleaseApkSize`                              |
| Microbenchmarks   | JMH benchmarks of pure Kotlin logic                                                    | On demand, when you change hot logic                | `./gradlew :microbenchmark:smokeBenchmark` (short), `:microbenchmark:benchmark` (full) |
| Macrobenchmarks   | Cold and warm startup, start list frame timing                                         | Before each release, and on demand on a real device | `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest`                            |
| Baseline profile  | Generates `app/src/main/generated/baselineProfiles/*.txt`                              | Before each release, on a real device               | `./gradlew :app:generateBaselineProfile`                                               |

- Compose reports are off in normal builds. The property `tachi.composeReports=true` turns them on,
  with full (non-incremental) compilation, so the report covers every file.
- None of these run in `quality`, `unitTest`, `assembleDebug` or the git hooks.
- Macrobenchmarks need a physical device with `adb` access, the screen unlocked, and no other heavy
  apps. Never run them on an emulator: the numbers are meaningless.
- Commit the regenerated baseline profile files with a `perf(app):` commit.

Regression procedure:

1. Run the layer on the same device (or JVM) as the previous entry in `docs/performance.md`.
2. Compare with the previous numbers. Startup median or P90 frame time worse by more than 10 %, or
   throughput worse by more than 10 %, is a regression.
3. Record the new numbers, the device, the commit and the date in `docs/performance.md`.
4. If it is a regression, fix it before the release, or record why it is accepted.
5. To raise the APK size budget, record the reason in `docs/performance.md` in the same commit.

## Commands

Set these first (CI sets them in the composite action):

```bash
export JAVA_HOME=<JDK 21>
export ANDROID_HOME=<Android SDK>   # also sdk.dir in local.properties, which is git-ignored
```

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
`check`. `quality` runs detekt with type resolution (`detektDebug` and `detektDebugUnitTest` in
Android modules, `detektMain` and `detektTest` in JVM modules). Do not replace it with the plain
`detekt` task: that task skips every rule that needs types, such as `InjectDispatcher` and
`SuspendFunSwallowedCancellation`.

Build speed rules:

- The configuration cache, build cache and parallel execution are on (`gradle.properties`). Keep
  every build script and task compatible with the configuration cache.
- Never use `--no-daemon`, `clean` or `--rerun-tasks` as a habit. Never delete `~/.gradle`.
- Disable every unused Android build feature. Keep the R class non-transitive. No Jetifier.
- Never add KSP or kapt.

Process hygiene (irrevocable):

- Always terminate manually every Gradle daemon, Kotlin daemon, test worker and background build
  process that you started before ending a build or a turn. `./gradlew --stop` and similar commands
  are not reliable in this environment and leave orphan processes holding RAM and CPU indefinitely.
- Find the PIDs that belong to this checkout or build by command line and start time, stop them with
  `kill`, verify they are gone with `ps`, and use `kill -9` if one ignores SIGTERM. Never kill
  processes from other checkouts or sessions.

## Build types and signing

| Build type | Application id                | Minify | Signing                                   |
| ---------- | ----------------------------- | ------ | ----------------------------------------- |
| `debug`    | `eu.kanade.tachiyomi.debug`   | no     | debug key                                 |
| `nightly`  | `eu.kanade.tachiyomi.nightly` | R8     | release key from env vars, else debug key |
| `release`  | `eu.kanade.tachiyomi`         | R8     | release key from env vars, else unsigned  |

The baseline profile plugin also creates `benchmarkRelease` and `nonMinifiedRelease`. They exist for
benchmarks and profile generation only.

Signing env vars: `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`. Version env vars: `TACHI_VERSION_CODE`, `TACHI_VERSION_NAME`.

Each build makes one APK per ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) and one universal
APK.

## Secrets

- Never commit a keystore, `keystore.properties`, `local.properties`, tokens or passwords.
- `.gitignore` excludes them. gitleaks scans every commit (pre-commit hook) and the history (CI).
- Never print a secret in a log, a test or a commit message.

## Git

### Branches

Branch from `next`: `<type>/<short-kebab-description>`, for example `feat/library-grid`.

### Commits

Conventional Commits, checked by the `commit-msg` hook.

| Type       | Use for                                                      |
| ---------- | ------------------------------------------------------------ |
| `feat`     | A new user-visible feature                                   |
| `fix`      | A bug fix                                                    |
| `perf`     | A performance change (with numbers in `docs/performance.md`) |
| `refactor` | A code change that does not change behavior                  |
| `test`     | Tests only                                                   |
| `docs`     | Documentation only                                           |
| `build`    | Gradle, dependencies, build-logic                            |
| `ci`       | GitHub Actions                                               |
| `style`    | Formatting only                                              |
| `chore`    | Other maintenance                                            |
| `revert`   | A revert                                                     |

Scopes (optional, one per module or area): `app`, `designsystem`, `ui`, `common`, `domain`, `data`,
`database`, `network`, `preferences`, `testing`, `library`, `updates`, `history`, `browse`,
`reader`, `settings`, `more`, `manga`, `reader-manga`, `reader-novel`, `reader-shared`,
`extensions`, `downloads`, `migration`, `webview`, `novel`, `extension`, `download`, `track`,
`backup`, `source-api`, `source-local`, `source-novel-plugins`, `updater`, `benchmark`,
`microbenchmark`, `build`, `ci`, `deps`, `docs`, `e2e`, `release`. Add a new scope to
`.pre-commit-config.yaml` when you add a module.

- Subject: imperative mood, lower case first letter, no final period, at most 72 characters.
- No body: the commit message is the subject line only. Put the why in the pull request description
  or the changelog.
- One coherent change per commit. Never mix formatting with logic in one commit.
- Commit when the change builds and its checks pass.
- Author and committer: `Mauricio Braz <165234226+8-six@users.noreply.github.com>` (the 8-six
  identity), set per worktree with `git config --worktree`.
- Commits are unsigned (`commit.gpgsign=false` in the worktree config). A plain `git commit` is
  enough.
- Never add `Co-authored-by` trailers.
- Never push unless the user asks. Never force-push a shared branch.

### Pull requests

- Target `next`. One topic per pull request.
- The description says what changed, why, and how it was tested, with screenshots for UI changes.
- CI must pass. Update `CHANGELOG.md` in the same pull request.

## Git hooks

`prek` runs the hooks in `.pre-commit-config.yaml`. Install them once: `prek install`.

| Stage      | Hooks                                                                                                                          |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------ |
| pre-commit | trailing whitespace, end of file, merge conflict markers, gitleaks, dprint (staged files), ktlint format (staged Kotlin files) |
| commit-msg | Conventional Commits                                                                                                           |
| pre-push   | `./gradlew quality unitTest` (all modules)                                                                                     |

A formatting hook that changes files fails the commit. Stage the changes and commit again.

## CI and release

Workflows in `.github/workflows`, in the style of `8-six/opencode-native`: actions pinned by commit
SHA with a version comment, a composite setup action, least-privilege `permissions`,
`timeout-minutes` and concurrency groups.

| Workflow      | Trigger                         | Jobs                                                                                                                  |
| ------------- | ------------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| `ci.yml`      | push and pull request to `next` | format and secrets, shell (ShellCheck, shfmt, bats), static (detekt, lint, stability), test, assemble (with APK size) |
| `nightly.yml` | push to `next`                  | Signed nightly, rolling `nightly` prerelease                                                                          |
| `release.yml` | tag `vX.Y.Z` on `next`          | Signed release, GitHub release, optional Maestro E2E                                                                  |

- The Gradle cache is read-only except on `next`. The configuration cache is stored encrypted with
  the secret `GRADLE_ENCRYPTION_KEY`.
- **Releases are disabled.** `nightly.yml` and `release.yml` run only when the repository variable
  `RELEASES_ENABLED` is `true`. Do not set it in this repository: its releases feed the updater of
  the existing J2K app. Enable it only after Tachi moves to its own repository. Maestro E2E also
  needs `E2E_ENABLED=true`.
- Release assets: `tachi-<version>-<abi>.apk` per ABI, `tachi-<version>-universal.apk` and
  `SHA256SUMS`. The names let Obtainium and the future updater pick the right APK. Notes come from
  the Conventional Commits since the previous tag.
- Signing secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
  `ANDROID_KEY_PASSWORD`. `.github/scripts/decode-keystore.sh` fails when one is missing for a
  release; nightly passes `--optional` and falls back to the debug key when none is set.

## Changelog

`CHANGELOG.md` has an `Unreleased` section with these groups: **Added**, **Changed**, **Fixed**,
**Removed**, **Technical** (build, CI, tests, migrations, backup format). Describe what changed and
why in plain words. Update it in the same commit as the change. Do not rewrite released sections.

## Skills

`.agents/skills/` holds the skills that agents load before they work on a topic. Load every skill
that matches the task before you write or review code.

| Skill                 | Load before you                                                                           |
| --------------------- | ----------------------------------------------------------------------------------------- |
| `kotlin`              | write or review any `.kt` or `.kts` file                                                  |
| `kotlin-coroutines`   | use `suspend`, `Flow`, `StateFlow`, `Channel` or a `CoroutineScope`                       |
| `tachi-architecture`  | add a screen, ViewModel, repository, use case, module or Metro binding                    |
| `compose-performance` | write a composable, a lazy list or a state-reading modifier                               |
| `tachi-testing`       | write tests in `src/test`, `src/androidTest` or `e2e/maestro`                             |
| `tachi-benchmarking`  | touch `benchmark/` or `src/benchmark`, regenerate profiles, or claim a performance change |
| `m3-*`                | design or review UI with Material 3                                                       |

The `m3-*` skills come from an outside source. Do not edit them. Edit the other skills in the same
commit as the rule change they describe. dprint and the hooks skip `.agents/skills`.
