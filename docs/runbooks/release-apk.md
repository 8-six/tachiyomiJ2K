---
id: release-apk
type: runbook
status: active
scope: repo
updated: 2026-12-18
---

# Build and release an APK

How Tachi APKs are built, signed, checked for size and published. Releases are disabled in this
repository ([ADR 0009](../adr/0009-keep-releases-disabled.md)); the publishing steps apply only
after Tachi moves to its own repository and the owner asks to enable them.

## Build types

| Build type | Application id                | Minify | Signing                                   | Command                          |
| ---------- | ----------------------------- | ------ | ----------------------------------------- | -------------------------------- |
| `debug`    | `eu.kanade.tachiyomi.debug`   | no     | debug key                                 | `./gradlew :app:assembleDebug`   |
| `nightly`  | `eu.kanade.tachiyomi.nightly` | R8     | release key from env vars, else debug key | `./gradlew :app:assembleNightly` |
| `release`  | `eu.kanade.tachiyomi`         | R8     | release key from env vars, else unsigned  | `./gradlew :app:assembleRelease` |

Each build makes one APK per ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) and one universal
APK, under `app/build/outputs/apk/<build type>/`.

## Signing

Gradle reads the release key only from environment variables (see `signingConfigs` in
`app/build.gradle.kts`):

| Variable                    | Meaning                     |
| --------------------------- | --------------------------- |
| `ANDROID_KEYSTORE_PATH`     | Path to the `.jks` keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password           |
| `ANDROID_KEY_ALIAS`         | Key alias                   |
| `ANDROID_KEY_PASSWORD`      | Key password                |

Without `ANDROID_KEYSTORE_PATH`, `release` is unsigned and `nightly` falls back to the debug key.

Local signed build:

1. Keep the keystore outside the repository. A local `keystore.properties` is git-ignored and is not
   read by Gradle; if you keep the values there, export them as the variables above before the
   build.
2. `./gradlew :app:assembleRelease :app:checkReleaseApkSize`.
3. Never print, commit or paste the keystore, its passwords or the variables' values. gitleaks runs
   in the pre-commit hook and in CI.

Keep the same key for every release: the in-app updater and Android's update check need a stable
certificate.

In CI the key comes from the repository secrets `ANDROID_KEYSTORE_BASE64`,
`ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.
`.github/scripts/decode-keystore.sh` writes the keystore to the runner's temp folder and exports
`ANDROID_KEYSTORE_PATH`. It fails when a secret is missing for a release; the nightly passes
`--optional` and uses the debug key when no secret is set.

## Version, commit and secrets in the build

| Variable                                  | Effect                                                         |
| ----------------------------------------- | -------------------------------------------------------------- |
| `TACHI_VERSION_CODE`                      | `versionCode` (default 1); CI uses `git rev-list --count HEAD` |
| `TACHI_VERSION_NAME`                      | `versionName` (default `0.1.0`)                                |
| `TACHI_COMMIT_SHA`                        | Commit shown in About, so testers can tell builds apart        |
| `TACHI_BUILD_TIME`                        | Build time on About for release and nightly builds             |
| `TACHI_<TRACKER>_CLIENT_ID` and `_SECRET` | Tracker OAuth clients; empty turns that tracker's login off    |

Tracker secrets exist for Kitsu, Shikimori, Bangumi and Hikka. They come from the build environment,
never from the source.

## APK size budget

`:app:checkReleaseApkSize` fails when any release APK, the universal one included, is larger than
`tachi.apkSizeBudgetKiB` in `gradle.properties`: 65536 KiB (64 MiB), set by the owner
([ADR 0004](../adr/0004-cap-apk-size-at-64-mib.md)). Do not change it without the owner's request;
record any change and its reason in [performance.md](../references/performance.md) in the same
commit. CI runs the check on every push and pull request; the release workflow runs it too.

## Nightly (`nightly.yml`)

- Trigger: push to `next` (docs alone do not count) or manual dispatch
  ([ADR 0015](../adr/0015-publish-tachi-nightlies-under-their-own-tag.md)).
- Steps: version from the commit (`nightly-<yyyymmdd>-<sha>`), keystore (required: the `ANDROID_*`
  secrets, else the J2K nightly's), `:app:assembleNightly`,
  `.github/scripts/check-extension-names.sh` (fails when R8 renamed a member extensions look up by
  name), then `.github/scripts/collect-apks.sh` and a rolling `tachi-nightly` prerelease that
  replaces the previous one. Notes come from `.github/scripts/release-notes.sh`.
- Installs beside the stable app as **Tachi Nightly** (`eu.kanade.tachiyomi.nightly`).

## Release (`release.yml`)

1. Make sure CI is green on the commit in `next`, and that `CHANGELOG.md` is ready.
2. Tag the commit `vX.Y.Z` and push the tag. The workflow refuses a tag that is not on `next`.
3. The workflow decodes the keystore (required), runs `quality`, `unitTest`, `:app:assembleRelease`
   and `:app:checkReleaseApkSize`, collects the APKs and creates the GitHub release with notes from
   the Conventional Commits since the previous tag.
4. With `E2E_ENABLED=true` it also runs the Maestro flows in `e2e/maestro` on an x86_64 emulator.

Assets: `tachi-<version>-<abi>.apk` for each ABI, `tachi-<version>-universal.apk` and `SHA256SUMS`.
The updater picks the APK for the phone's ABI and checks it against `SHA256SUMS`.
`tachi-<version>.dm` is the APKs' baseline profile: from Android 12 the updater hands it to the
installer with the APK, so the app is compiled when it opens (`dumpsys package dexopt` shows
`speed-profile`, `install-dm`). To install by hand the same way, name both files alike and run `adb
install-multiple x.apk x.dm`.

## Before a release

- Regenerate the baseline profile and run the macrobenchmarks on a real phone, and record the
  numbers in [performance.md](../references/performance.md) with a `perf(app):` commit.
- Run the device script of [device-testing.md](device-testing.md) on the release candidate.
