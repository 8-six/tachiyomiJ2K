# TachiyomiJ2K (8-six fork): agent rules

**8-six/tachiyomiJ2K** is a personal fork of **TachiyomiJ2K** (`Jays2Kings/tachiyomiJ2K`), an Android
manga reader (Conductor + XML views, with Compose and Material 3 added step by step) derived from
Tachiyomi and Mihon. The in-app updater, About links and tracker User-Agents point to this fork.
`CLAUDE.md` is a symlink to this file; edit this one.

- **Direct upstream:** `Jays2Kings/tachiyomiJ2K`. Port its commits with `git cherry-pick -x`.
- **Feature reference:** `xkana-shii/komikku` (a Komikku fork; Komikku derives from Mihon and TachiyomiSY).
  Komikku uses another architecture (Metro DI, AndroidX ViewModels, Voyager, SQLDelight). Do not copy its
  files. Re-implement the behavior on this codebase and name the Komikku commit or feature in the commit
  message. Its `features.md` is a behavior spec, not code that exists here.

## Read first

- **Skills:** `.agents/skills/` holds the Material 3 for Android skills (theming, color, typography,
  shape, elevation, icons, motion, interaction, layout, components, accessibility, content design). Load
  the matching skill before you design or review any UI, Compose or XML.
- **Port status:** `docs/komikku-port-progress.md` (feature, status, reason).

## Git

| Rule | Required behavior |
| --- | --- |
| Identity | Author and committer are `anonymous <anonymous@users.noreply.github.com>`. Set `user.name` and `user.email` in the repo-local config and check with `git log -1 --format='%an <%ae> / %cn <%ce>'`. Never add `Co-authored-by` trailers or a real name or email. |
| Branch | Work on a feature branch (`git checkout -b <type>/<short-description>`). Never commit to `master` unless the user asks. |
| Push | Never push until the user asks. |
| Commits | One coherent change per commit, imperative subject. Commit unsigned: `git -c commit.gpgsign=false commit`. Never rewrite or force-push shared history. |
| Unknown changes | Treat unexpected uncommitted files as the user's work. Look before you delete or overwrite. |

## Toolchain

JDK 21 to build (Java 17 bytecode), Kotlin 2.3.x, Gradle wrapper, one `:app` module. Flavors:
`standard` (updater + Firebase) and `dev`. Build types: `debug`, `release`, `beta`. Versions live in
`buildSrc/src/main/kotlin/Dependencies.kt`. minSdk 26, compileSdk 37, targetSdk 37.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk   # JDK 17 here has no javac
export ANDROID_HOME=~/Android/Sdk               # also in local.properties (git-ignored, never commit)
```

- Always pass `--build-cache`. Never use `--configuration-cache` (the oss-licenses plugin breaks).
- Keep the Gradle daemon alive. Do not use `--no-daemon` or `clean`, and do not delete `~/.gradle`,
  `.gradle/`, `.kotlin/` or `app/build/`, unless the build is provably corrupt. Try `./gradlew --stop` and
  a targeted rerun first.
- Gradle out of memory: raise `org.gradle.jvmargs` in `gradle.properties`, run `./gradlew --stop`, retry.
- The `standard` flavor needs `google-services.json`. Use the `dev` flavor when it is missing.

## Commands

```bash
./gradlew formatKotlin     # fix formatting (kotlinter); run before every commit
./gradlew lintKotlin       # must pass
scripts/check.sh           # lintKotlin + assembleDevDebug + testDevDebugUnitTest
./gradlew :app:assembleDevRelease --build-cache   # signed with keystore.properties
```

Run `./gradlew formatKotlin` and `scripts/check.sh` before every commit. Commit only when the exit code
is 0: store `rc=$?` and test `[ $rc -eq 0 ]`; never write `if [ $? ]`. Check the task names with
`./gradlew tasks --all` if a variant rename breaks them. Never report a task as tested when it did not
run. Say what you did not verify.

## Tech stack

- **UI:** XML views with [Conductor](https://github.com/bluelinelabs/Conductor) controllers. Jetpack
  Compose and Material 3 for new screens. Material Components for views.
- **DI:** Injekt (`by injectLazy()`, `Injekt.get()`). Not Hilt, Koin or Metro.
- **Database:** storio + SQLite (`eu.kanade.tachiyomi.data.database`). A schema change needs a migration
  in the DB helper plus backup and restore updates.
- **Network:** OkHttp 5 with DNS-over-HTTPS. **Serialization:** Kotlinx Serialization.
- **Async:** coroutines and Flow for new code. RxJava 1 stays only for extension compatibility.
- **Images:** Coil 2. The reader uses a patched subsampling-scale-image-view.

## Layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/eu/kanade/tachiyomi/ui/` | Controllers and presenters per area (`library`, `manga`, `reader`, `source`, `setting`) |
| `app/src/main/java/eu/kanade/tachiyomi/data/` | DB, backup, download, track, updater, preferences |
| `app/src/main/java/eu/kanade/tachiyomi/source/` | Extension `Source` API. Do not break the extension ABI |
| `app/src/main/java/eu/kanade/presentation/` | Compose UI |
| `app/src/main/res/` | Layouts, menus, strings, themes |
| `app/src/test/` | JVM unit tests (JUnit 4, MockWebServer) |
| `buildSrc/` | Versions and build helpers |

## Code and UI

- New strings go in `app/src/main/res/values/strings.xml`. Reuse existing entries. Do not hand-edit other
  locales (Weblate owns them), except to add a translation you are sure about next to a new base string.
- New surfaces use Compose and Material 3, matching the current theme (dynamic color, cover-based
  theming). Small changes on a Conductor/XML screen stay in XML.
- Touch targets are at least 48dp. Every icon button has a content description.
- No business logic in composables or controllers that a presenter or repository can own.
- Add tests for the acceptance cases of each change.

## Porting a Komikku feature

1. Read the feature in Komikku's `features.md` and check what this app already does. Do not duplicate
   or downgrade existing behavior.
2. Pick the UI layer (Compose M3 for new screens, XML for small edits).
3. Persistence: preference, DB migration, backup and restore, sync, where the feature owns user data.
4. Strings in the base `strings.xml`. Tests. Run the commands above.
5. Update `CHANGELOG.md` and `docs/komikku-port-progress.md` in the same commit.

## CHANGELOG.md

Keep `CHANGELOG.md` at the repo root, with an `Unreleased` section grouped as **Added**, **Changed**,
**Fixed**, **Removed**, **Technical** (migrations, backup compatibility, build, CI, tests). Describe what
changed and why, in plain words. Record DB migrations and backup format changes. Do not list existing
J2K or Mihon behavior as new. Do not claim tests or gains that did not happen. Do not rewrite past
releases. Commit the changelog with the change it describes.

Workflow per batch: implement, test, run the commands, update the changelog, commit, update
`docs/komikku-port-progress.md`. Before you call a task done, compare the new commits with the changelog.

## Emulator (read before you start it)

A careless emulator run can crash the machine when Gradle daemons hold most of the RAM. Always use
`scripts/emulator.sh`. It refuses to start on low memory and caps the emulator with a cgroup limit.

```bash
./gradlew --stop                          # free the Gradle and Kotlin daemons first
scripts/emulator.sh start                 # AVD "tachi-test", headless, 2 cores, 2 GB; about 30 s
./gradlew :app:assembleDevDebug --build-cache   # build with the emulator STOPPED if less than about 8 GB is free
scripts/emulator.sh install && scripts/emulator.sh launch   # launch prints any FATAL EXCEPTION
scripts/emulator.sh shot /tmp/screen.png  # then read the image
scripts/emulator.sh stop                  # always stop when done
```

- The debug package id is `eu.kanade.tachiyomi.debugJ2K`. Tap with `adb shell input tap X Y`. A screenshot
  shown to you can be scaled; check the real size with `adb shell wm size`.
- Do not run Gradle and the emulator together when less than about 8 GB is free (`scripts/emulator.sh status`).
- Do not use `pkill -f` with a pattern that appears in your own command line. Use `[q]emu`-style patterns.
- Other sessions can share this Android SDK. Run `scripts/emulator.sh status` before you start.
- Create the AVD once if it is missing: install `system-images;android-35;google_apis;x86_64` with
  `sdkmanager`, then `avdmanager create avd -n tachi-test -k "system-images;android-35;google_apis;x86_64"`.
- Test UI in light and dark, at font scale 1.3 (`adb shell settings put system font_scale 1.3`), at
  720x1600 (`adb shell wm size 720x1600`) and in landscape. Restore every system setting afterwards.
- Never use real accounts, tokens or the user's library for tests.

## Signing and secrets

- Never print, commit or push keystores, `keystore.properties`, `google-services.json`, tokens or passwords.
  They are git-ignored; keep them so.
- Release and beta builds sign with the key from `keystore.properties` or the matching env vars (see the
  signing block in `app/build.gradle.kts`). Keep the same key across releases: the updater and Play
  Integrity depend on a stable certificate.
- Sideloaded builds cannot get a `MEETS_*` or `PLAY_RECOGNIZED` verdict. A stable key and an unchanged
  `applicationId` are the most a fork can do.
