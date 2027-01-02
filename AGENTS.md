# Tachi

An Android manga and novel reader: TachiyomiJ2K rebuilt with Compose, Material 3 and Metro. The original, on `master`,
is the reference for behavior and layout. Port what it does, not how it is built: `git show origin/master:<path>`.

Read [the handoff](.agents/docs/HANDOFF.md) first, and update it before you stop: it holds the state, what is missing
and what the owner decided. The designs that wait to be built are in [docs/mocks](docs/mocks/README.md).

Skills live in `.agents/skills`. Load `kotlin` before touching Kotlin, Gradle scripts included, `compose` as well before
touching a screen, `device-qa` before running the app on a device, and `anti-slop` before writing anything, this file
included. Ask before adding a dependency.

## Build and check

Needs JDK 21 and `ANDROID_HOME`. `./gradlew :app:assembleDebug` builds the app.

Run one test while you work. The task depends on the module: `test` in those with the `tachi.kotlin.jvm` plugin,
`testDebugUnitTest` in the Android ones.

```sh
./gradlew :core:database:test --tests '*LibraryMigrationTest'
./gradlew :feature:webview:testDebugUnitTest --tests '*WebViewHostTest'
```

While you work, name the modules you changed. The script tests and lints them, compiles `:app`, and prints only the
failures. `dprint fmt` and `./gradlew ktlintFormat` fix formatting.

```sh
tools/check.sh :feature:library :core:ui
```

The hooks of `scripts/hooks` check what is staged, in a copy in `build/check/copy`, so a commit cannot lean on a file
you left out of it. `tools/cloud/setup.sh --accept-licenses` prepares a cloud container and turns them on. Anywhere
else, `git config core.hooksPath scripts/hooks` does.

| When             | Mode    | What runs                                                                                   |
| ---------------- | ------- | ------------------------------------------------------------------------------------------- |
| Commit of text   | `text`  | Docs, formatting, shell scripts, secrets                                                    |
| Any other commit | `quick` | `text`, then tests and linters of every module that the change hits; `:app` only compiles   |
| Push to `next`   | `full`  | `quick`, tests and linters of `:app`, Compose stability, release, APK size, extension names |

A commit that changes `app/` itself needs `tools/check.sh :app` before you push your branch, since the hook only
compiles that module.

A failure is yours to fix, even in a file you did not touch: a new parameter in `:source-api` breaks the tests of the
reader. Never go around it with `--no-verify`. `tools/check-commit.sh full` runs the last one by hand.

The tests compare each screen with the images in `src/test/screenshots`. After an intended change, run
`tools/screenshots/record.sh :feature:library` and look at the new ones. A change in `:core:ui` or `:core:designsystem`
shows in every feature: run it without a module to record them all.

An image does not show an animation. `tools/motion/record.sh Recents` plays `RecentsMotionTest` on the whole app and
makes `build/motion/recentes.gif`. Without a name it records every page, in about six minutes. A page that changes its
buttons or its order needs its script in `app/src/test/.../motion` changed too: CI does not run them.

## Architecture

**Modules.** `:app` holds the shell, the navigation, the Android services and the wiring. Each `:feature:*` holds
screens, and `:core:*` the data and logic, mostly without Android. A feature imports `:core:*`, never `:app` or another
feature. The exception is `:feature:reader:shared`, for the two readers.

**Ports.** What a feature needs from extensions, downloads or `:app` it declares as an interface, and `:app` implements
it: `BrowseSources` in `:feature:browse` is `ExtensionBrowseSources` in `app/.../data/browse`. To give a feature
something new, add to its interface first.

**Injection.** Metro builds one `AppGraph`. An implementation joins it with `@ContributesBinding(AppScope::class)`, or
with a provider in `app/.../di`. Each feature contributes a `XGraph` interface that exposes its ViewModels. Injekt
exists only to serve extensions, which `ExtensionStartup` fills before loading them.

**Screens.** `XScreen` reads an `XViewModel` and hands `XContent` its `XUiState`. The user's actions go back as `XEvent`
through `onEvent`, and a pure `reduce` changes the state. New screens follow this; about half of the ViewModels have no
`reduce` yet. A screen reports navigation through callbacks: the routes and what each callback opens are in
`app/.../ui/navigation`.

**Sources.** Manga comes from Tachiyomi extensions, APKs that link to `:source-api`. Novels come from LNReader plugins,
JavaScript that `:source-novel-plugins` runs in QuickJS. `:core:extension` loads both, and `:source-local` reads
folders. A work is known everywhere by its `WorkKey`: source id and path.

## Compatibility

J2K users bring their library, backups and extensions, so these keep their names and values:

- The application id `eu.kanade.tachiyomi`, and `eu.kanade.tachiyomi.ui.main.MainActivity`.
- Every public name in `:source-api`. Extensions are compiled against it, and reach some private members by reflection.
- Preference keys, their types and defaults, and the `@ProtoNumber` of each backup field. A new setting gets a new key.

A change to the database schema comes with a `.sqm` migration and a test of it.

## Text

Every new string goes in `values` and `values-pt-rBR` together.

## Commits

Work on a branch of your own. Each finished item goes to `next` at once, reviewed, without waiting for the CI of the
last one. A red CI comes before any new item. A change to the CI, the release or a lint rule needs the owner's yes
first. Conventional commit with only a subject, unsigned, without trailers; `scripts/hooks/commit-msg` refuses any
other. A push to `next` that touches more than Markdown publishes the `tachi-nightly` prerelease.
