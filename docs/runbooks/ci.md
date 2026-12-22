---
id: ci
type: runbook
status: active
scope: .github
updated: 2026-12-18
---

# Continuous integration

What each workflow in `.github/workflows` runs, and how to reproduce a failure locally. Actions are
pinned by commit SHA with a version comment; every job has `timeout-minutes`, least-privilege
`permissions` and a concurrency group. The composite action `.github/actions/setup` installs JDK 21,
the Android SDK (platform 37.1, build-tools 37.0.0) and Gradle with the build and configuration
caches.

## `ci.yml`

Trigger: push and pull request to `next`, and manual dispatch. A new push cancels the running pull
request run. The Gradle cache is read-only except on `next`; the configuration cache is encrypted
with the secret `GRADLE_ENCRYPTION_KEY`.

| Job                             | Runs                                                                                                                        | Reproduce locally                                                              |
| ------------------------------- | --------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| Format and secrets              | `dprint check`, gitleaks over the full history of `HEAD`, `./gradlew ktlintCheck`                                           | `dprint check`, `gitleaks git --redact .`, `./gradlew ktlintCheck`             |
| Shell scripts                   | ShellCheck and shfmt (4-space indent) on every tracked `*.sh`, bats tests in `.github/scripts/test`                         | `shellcheck`, `shfmt --diff --indent 4`, `bats .github/scripts/test`           |
| detekt                          | `./gradlew typedDetekt --continue`                                                                                          | same command; uploads `**/build/reports/` on failure                           |
| Android Lint, Compose stability | `./gradlew lintDebug checkComposeStability -Ptachi.composeReports=true --continue`                                          | same command; uploads `**/build/reports/` on failure                           |
| JVM tests and screenshots       | `./gradlew unitTest --continue` (JUnit, Robolectric, Roborazzi verification)                                                | same command; uploads test results and Roborazzi diffs on failure              |
| Assemble and APK size           | `:app:assembleDebug :app:assembleRelease :app:checkReleaseApkSize :benchmark:assembleBenchmarkRelease`, with the commit SHA | same command; uploads the universal debug APK as `app-debug-<sha>` for 14 days |

The docs and agents contract adds `check_docs.py` (skill `validate-docs`) as its own step: it fails
on missing or invalid frontmatter, bad file names, broken relative links, absolute paths, private IP
addresses, secrets and CRLF in `AGENTS.md`, `.agents/` and `docs/`. Run it locally before you push a
docs change.

Notes:

- `quality` runs detekt with type resolution (`detektDebug`, `detektDebugUnitTest`, or `detektMain`
  and `detektTest` in JVM modules) and Android Lint. A local `quality` on a single module can miss
  what the app-level detekt and `lintDebug` find; run them on `:app` before a push.
- Roborazzi baselines live next to the tests. A failing screenshot uploads the diff; re-record only
  when the change is intended (`recordRoborazziDebug`), and look at the PNGs before committing.
- The APK budget is 64 MiB ([ADR 0004](../adr/0004-cap-apk-size-at-64-mib.md)).

## `nightly.yml` and `release.yml`

`release.yml` runs only when the repository variable `RELEASES_ENABLED` is `true`, which stays off
here ([ADR 0009](../adr/0009-keep-releases-disabled.md)). `nightly.yml` publishes `tachi-nightly` on
every push to `next` ([ADR 0015](../adr/0015-publish-tachi-nightlies-under-their-own-tag.md)). Steps
are in [release-apk.md](release-apk.md).

## Reading a run

- `gh pr checks <pr>` lists the jobs of the pull request; `gh run view <run-id> --log-failed` shows
  the failing steps.
- `gh run download <run-id> -n app-debug-<sha>` gets the APK for a phone test
  ([device-testing.md](device-testing.md)).
- A block of the active plan is done only when CI is green on the commit that closes it
  ([ADR 0006](../adr/0006-close-blocks-on-green-ci.md)).

## Local hooks

`prek install` sets up `.pre-commit-config.yaml`: whitespace and end-of-file fixes, merge conflict
markers, gitleaks, dprint and ktlint format on staged files before a commit, Conventional Commits on
the message, and `./gradlew quality unitTest` before a push.
