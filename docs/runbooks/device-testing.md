---
id: device-testing
type: runbook
status: active
scope: repo
updated: 2026-12-18
---

# Test on a phone

How to run Tachi on a real phone with `adb`, compare it with TachiyomiJ2K and record what you find.
Device runs for the PR 1 blocks are gathered in block Q2 of the
[active plan](../exec-plans/active/2026-12-18-pr1-parity.md)
([ADR 0006](../adr/0006-close-blocks-on-green-ci.md)); findings before then go to the queue in
[tech-debt.md](../exec-plans/tech-debt.md).

## Phones

| Phone                   | Android | Role                                                                                     |
| ----------------------- | ------- | ---------------------------------------------------------------------------------------- |
| Moto G53 5G (`penang`)  | 14      | Main test phone: 720x1600 at 280 dpi, arm64-v8a                                          |
| Galaxy A54 (`SM-A546E`) | 16      | Second phone, with a working TachiyomiJ2K 1.8.1 (`eu.kanade.tachiyomi.j2k`) as reference |

Refer to a phone by its name, never by its network address. Addresses, pairing codes and serials
stay out of the repository.

## Connect

1. Turn on Developer options and USB debugging (or Wireless debugging) on the phone.
2. USB: plug it in and accept the prompt. Wireless: `adb pair <address>:<pairing port>` with the
   code the phone shows, then `adb connect <address>:<port>`.
3. `adb devices -l` lists the phones with their model. With more than one, pass `-s <serial>` to
   every command below.
4. Check the real screen size before you read coordinates off a screenshot: `adb shell wm size`.

## Install the build under test

1. Use the universal debug APK of a green CI run: `gh run download <run-id> -n app-debug-<sha>`.
2. `adb install -r <apk>`. The debug package is `eu.kanade.tachiyomi.debug`, so it sits beside J2K
   and any other Tachi build.
3. Start it: `adb shell am start -n
   eu.kanade.tachiyomi.debug/eu.kanade.tachiyomi.ui.main.MainActivity`.
4. Open More > About and check that the commit shown is the one you meant to test. A finding on a
   stale build is not a finding.

## Compare with J2K

For each screen of the block under test:

1. Reach the same screen, with the same kind of content, in J2K 1.8.1 on the Galaxy A54 and in
   Tachi.
2. Capture both: `adb exec-out screencap -p > <block>-<screen>-<variant>-tachi.png` and the same
   with `-j2k`.
3. Compare layout, order of items, labels, menus (⋮ entries), gestures, empty and error states and
   what each action does. A difference is either a bug, a recorded divergence (check
   [j2k-divergences.md](../references/j2k-divergences.md)) or an intended Material 3 Expressive
   change ([m3-expressive-reference.md](../references/m3-expressive-reference.md)).
4. Read crashes with `adb logcat -b crash -d` and clear them with `adb logcat -b crash -c`.

## Variants

Run each screen in these variants, and restore every setting afterwards. Read the original value
first (for example `adb shell settings get system font_scale`).

| Variant        | Set                                                                                                          | Restore                                          |
| -------------- | ------------------------------------------------------------------------------------------------------------ | ------------------------------------------------ |
| Light and dark | `adb shell cmd uimode night no`, then `yes`                                                                  | the phone's original value                       |
| Font scale 1.3 | `adb shell settings put system font_scale 1.3`                                                               | `adb shell settings put system font_scale 1.0`   |
| Landscape      | `adb shell settings put system accelerometer_rotation 0` and `adb shell settings put system user_rotation 1` | `user_rotation 0` and `accelerometer_rotation 1` |
| Narrow screen  | `adb shell wm size 720x1600` (on a larger phone)                                                             | `adb shell wm size reset`                        |

Also check the app's own AMOLED theme and pt-BR language when the block touches themes or strings.
Touch targets must be at least 48 dp, and TalkBack must read every icon button.

## Data and accounts

- Never sign in with real accounts or tokens, and never use a personal library. Use synthetic
  fixtures (seeded databases, local EPUB, CBZ and HTML files), public sources and fake tracker
  servers.
- Uninstall test builds and delete pushed files when the run ends, unless the next run needs them.

## Record the result

- A finding goes to the P1 table of [tech-debt.md](../exec-plans/tech-debt.md): the commit tested,
  the phone, the steps, what Tachi did and what J2K does.
- A Q2 run records, per block, the commit, the phone, the variants covered and pass or fail for each
  step of the block's old "Done when" script in the plan appendix.
- Screenshots stay out of Git unless a doc needs one; never commit a screenshot that shows an
  account, a notification or anything personal.

## Performance runs

Macrobenchmarks and the baseline profile also need a real phone with the screen unlocked and no
other heavy apps. Run them on the same phone as the previous entry in
[performance.md](../references/performance.md) and record the numbers there.
