---
id: module-map
type: reference
status: active
scope: repo
updated: 2026-12-18
---

# Module map

The Gradle modules are listed in `settings.gradle.kts`. The import rules between them are in the
root `AGENTS.md`; how to add a module is in [architecture.md](../rules/architecture.md). Update this
table in the same commit as a module change.

## Modules

| Path                    | Gradle path              | Plugin                  | Content                                                                              |
| ----------------------- | ------------------------ | ----------------------- | ------------------------------------------------------------------------------------ |
| `app`                   | `:app`                   | application, compose    | `App` (Application), `MainActivity`, Metro graph, Navigation 3 shell, main ViewModel |
| `core/backup`           | `:core:backup`           | JVM                     | Legacy J2K backup codec and library backup snapshots                                 |
| `core/data`             | `:core:data`             | JVM                     | SQLDelight repositories, file preferences, reading progress and restore              |
| `core/database`         | `:core:database`         | JVM, sqldelight         | SQLDelight schema, migrations and queries                                            |
| `core/designsystem`     | `:core:designsystem`     | library, compose        | `TachiTheme`: dynamic color, typography, shapes                                      |
| `core/domain`           | `:core:domain`           | JVM                     | Domain models and library, catalog, session and migration logic                      |
| `core/download`         | `:core:download`         | JVM                     | Download layout, index, queue, downloader and offline reading for manga and novel    |
| `core/extension`        | `:core:extension`        | library                 | Extension loading, installing and trust                                              |
| `core/network`          | `:core:network`          | library                 | OkHttp client, DNS-over-HTTPS, cookies, Cloudflare handling                          |
| `core/novel`            | `:core:novel`            | JVM                     | Novel document model and EPUB parsing, shared by the novel reader and novel sources  |
| `core/preferences`      | `:core:preferences`      | library                 | Typed preferences, J2K keys and defaults, source preferences, typed snapshots        |
| `core/testing`          | `:core:testing`          | JVM                     | JUnit Jupiter main dispatcher extension for coroutine tests                          |
| `core/track`            | `:core:track`            | JVM                     | Tracker clients, OAuth and sync of the nine J2K trackers                             |
| `core/ui`               | `:core:ui`               | library, compose        | Shared Compose components, cover images, cover palette and UI states                 |
| `core/common`           | none yet                 | none                    | Placeholder (`.gitkeep` only)                                                        |
| `feature/browse`        | `:feature:browse`        | library, compose, Metro | Browse source list and sources filter                                                |
| `feature/downloads`     | `:feature:downloads`     | library, compose, Metro | Download queue and download storage screens                                          |
| `feature/extensions`    | `:feature:extensions`    | library, compose, Metro | Extension list, install, update, trust UI                                            |
| `feature/library`       | `:feature:library`       | library, compose, Metro | Library list and backup import                                                       |
| `feature/manga`         | `:feature:manga`         | library, compose, Metro | Entry details and chapter list                                                       |
| `feature/migration`     | `:feature:migration`     | library, compose, Metro | Move entries between sources                                                         |
| `feature/more`          | `:feature:more`          | library, compose, Metro | More menu, About and Statistics                                                      |
| `feature/reader/manga`  | `:feature:reader:manga`  | library, compose, Metro | Manga reader: paged viewer over local pages                                          |
| `feature/reader/novel`  | `:feature:reader:novel`  | library, compose, Metro | Novel reader: text view over local EPUB content                                      |
| `feature/reader/shared` | `:feature:reader:shared` | library, compose, Metro | Shared reader contracts: content loader, errors, chapter bar                         |
| `feature/recents`       | `:feature:recents`       | library, compose, Metro | Recents, History and Updates tabs                                                    |
| `feature/settings`      | `:feature:settings`      | library, compose, Metro | Settings shell: General and Appearance screens                                       |
| `feature/tracking`      | `:feature:tracking`      | library, compose, Metro | Tracking sheet of an entry, tracker login and the Tracking settings screen           |
| `feature/webview`       | `:feature:webview`       | library, compose, Metro | WebView for source login and Cloudflare challenges                                   |
| `source-api`            | `:source-api`            | library                 | Extension API host side. Keeps the `eu.kanade.tachiyomi.source` ABI                  |
| `source-local`          | `:source-local`          | library                 | Local source: folders, CBZ, ZIP, EPUB                                                |
| `source-novel-plugins`  | `:source-novel-plugins`  | library                 | LNReader-compatible novel plugins (JavaScript runtime)                               |
| `updater`               | `:updater`               | JVM                     | GitHub release check, APK pick by ABI and verified download                          |
| `benchmark`             | `:benchmark`             | android benchmark       | Macrobenchmarks and the baseline profile generator (device only)                     |
| `microbenchmark`        | `:microbenchmark`        | JVM, JVM benchmark      | JVM microbenchmark sample (kotlinx-benchmark)                                        |
| `tools/ktlint-rules`    | `:tools:ktlint-rules`    | JVM                     | Custom ktlint ruleset `tachi`: blank-line, class-member-order and overload rules     |
| `build-logic`           | included build           | none                    | Convention plugins                                                                   |
| `e2e/maestro`           | none                     | none                    | Maestro flows                                                                        |
| `docs`                  | none                     | none                    | Project documents; index in [README.md](../README.md)                                |

"JVM" is `tachi.kotlin.jvm`: these modules have no Android dependency. "library" is
`tachi.android.library`, "compose" adds `tachi.android.compose`, "Metro" applies the Metro compiler
plugin.

## Project dependencies

Taken from each `build.gradle.kts` (2026-12-18). `api` dependencies are marked; the rest are
`implementation`. Every module also uses `:tools:ktlint-rules` as its ktlint ruleset, and most
modules with tests use `:core:testing` as `testImplementation`.

| Module                                                                                                                        | Depends on                                                                                                                                                                                                                                      |
| ----------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `:app`                                                                                                                        | every `:feature:*` except `:feature:reader:shared` (reached through the readers), `:core:designsystem`, `ui`, `download`, `extension`, `network`, `novel`, `preferences`, `ui`, `:source-local`, `:updater`; baseline profile from `:benchmark` |
| `:core:backup`                                                                                                                | `:core:data` (api)                                                                                                                                                                                                                              |
| `:core:data`                                                                                                                  | `:core:domain`, `:core:database` (api)                                                                                                                                                                                                          |
| `:core:track`                                                                                                                 | `:core:data`, `:core:domain` (api)                                                                                                                                                                                                              |
| `:core:ui`                                                                                                                    | `:core:designsystem`, `:core:domain` (api)                                                                                                                                                                                                      |
| `:core:network`                                                                                                               | `:source-api` (api)                                                                                                                                                                                                                             |
| `:core:extension`                                                                                                             | `:core:domain`, `:source-api`, `:source-novel-plugins` (api)                                                                                                                                                                                    |
| `:core:database`, `:core:designsystem`, `:core:domain`, `:core:download`, `:core:novel`, `:core:preferences`, `:core:testing` | no project module                                                                                                                                                                                                                               |
| `:feature:browse`, `:feature:more`, `:feature:recents`                                                                        | `:core:data`, `designsystem`, `domain`, `preferences`, `ui`                                                                                                                                                                                     |
| `:feature:library`                                                                                                            | `:core:backup` (api), `:core:data`, `designsystem`, `domain`, `preferences`, `ui`                                                                                                                                                               |
| `:feature:manga`, `:feature:migration`                                                                                        | `:core:data` (api), `designsystem`, `preferences`, `ui`                                                                                                                                                                                         |
| `:feature:tracking`                                                                                                           | `:core:data`, `:core:track` (api), `designsystem`, `preferences`, `ui`                                                                                                                                                                          |
| `:feature:downloads`, `:feature:extensions`                                                                                   | `:core:designsystem`, `preferences`, `ui`                                                                                                                                                                                                       |
| `:feature:settings`                                                                                                           | `:core:designsystem`, `backup`, `preferences`, `ui`                                                                                                                                                                                             |
| `:feature:webview`                                                                                                            | `:core:designsystem`                                                                                                                                                                                                                            |
| `:feature:reader:shared`                                                                                                      | `:core:data` (api)                                                                                                                                                                                                                              |
| `:feature:reader:manga`                                                                                                       | `:feature:reader:shared` (api), `:core:designsystem`, `preferences`, `ui`                                                                                                                                                                       |
| `:feature:reader:novel`                                                                                                       | `:feature:reader:shared` (api), `:core:designsystem`, `novel`, `preferences`, `ui`                                                                                                                                                              |
| `:source-local`                                                                                                               | `:source-api` (api); `:core:novel` in tests only                                                                                                                                                                                                |
| `:source-api`, `:source-novel-plugins`, `:updater`, `:tools:ktlint-rules`, `:microbenchmark`                                  | no project module                                                                                                                                                                                                                               |
| `:benchmark`                                                                                                                  | targets `:app` (`com.android.test`)                                                                                                                                                                                                             |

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
