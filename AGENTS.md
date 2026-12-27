# Tachi

An Android manga and novel reader: TachiyomiJ2K rebuilt with Compose, Material 3 and Metro. The
original, on `master`, is the reference for behavior and layout. Port what it does, not how it is
built: `git show origin/master:<path>`.

Load the `anti-slop` skill, in `.agents/skills`, before writing anything, this file included. Ask
before adding a dependency.

## Check

Name every module you changed. The script tests and lints them, compiles `:app`, and prints only the
failures:

```sh
tools/check.sh :feature:library :core:ui && dprint check
```

`dprint fmt` and `./gradlew ktlintFormat` fix formatting. CI adds Android Lint, Compose stability,
the release build and the APK size.

After an intended change to a screen, run `tools/screenshots/record.sh :feature:library` and look at
the new images: the tests compare against them.

## Modules

A feature imports `:core:*`, never `:app` or another feature. The exception is
`:feature:reader:shared`, for the two readers.

## Compatibility

J2K users bring their library, backups and extensions, so these keep their names and values:

- The application id `eu.kanade.tachiyomi`, and `eu.kanade.tachiyomi.ui.main.MainActivity`.
- Every public name in `:source-api`. Extensions are compiled against it, and reach some private
  members by reflection.
- Preference keys, their types and defaults, and the `@ProtoNumber` of each backup field. A new
  setting gets a new key.

A change to the database schema comes with a `.sqm` migration and a test of it.

## Text

Every new string goes in `values` and `values-pt-rBR` together.

## Commits

Commit to `next` once the check passes. Conventional commit with only a subject, unsigned, without
trailers. A push that touches more than Markdown publishes the `tachi-nightly` prerelease.
