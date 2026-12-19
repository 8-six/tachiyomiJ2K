---
name: device-test
description: >-
  Tests a Tachi build on an Android phone or emulator over adb: connect, install, launch, catch
  crashes, take screenshots, run the light, dark, font scale 1.3, 720x1600 and landscape matrix,
  restore every setting, and compare each screen with TachiyomiJ2K 1.8.1 side by side. Use when a
  block or UI change needs device evidence, when checking a CI APK on a phone, or when a device
  finding must be reproduced.
---

# Test on a device

The full procedure, the device list and where results go are in `docs/runbooks/device-testing.md`.
This skill is the short form. Open findings wait in the device-testing queue of
`docs/exec-plans/tech-debt.md`.

## Rules

- Never use real accounts, tokens or someone's own library. Use test data: the local source with
  sample CBZ or EPUB files, or public sources without a sign-in. Never sign in to a tracker with a
  personal account.
- On a phone whose J2K holds the owner's library, J2K is a read-only reference: look and take
  screenshots, do not change its data or settings, and do not commit screenshots that show
  personal data.
- Never write a device address into the repository. Use placeholders such as `<phone-ip>:<port>`
  and `<serial>`.
- Record every setting before you change it and restore it when you finish, also after a failure.
- One session per device at a time. With more than one device attached, pass `-s <serial>` to every
  `adb` command.

## Connect

```bash
adb devices -l                          # USB: the device must show as "device", not "unauthorized"
adb pair <phone-ip>:<pair-port>         # Wireless debugging, once per phone, with the pairing code
adb connect <phone-ip>:<port>
adb -s <serial> shell getprop ro.product.cpu.abi
adb -s <serial> shell wm size           # real size; screenshots you look at may be scaled
```

Without a phone, use an emulator (system image `android-35`, `google_apis`, `x86_64`). Do not run a
Gradle build and an emulator together on a machine with less than about 8 GB free.

## Build, install, launch

| Build | Package | APK |
| --- | --- | --- |
| debug | `eu.kanade.tachiyomi.debug` | `./gradlew :app:assembleDebug`, then `app/build/outputs/apk/debug/` |
| nightly | `eu.kanade.tachiyomi.nightly` | `./gradlew :app:assembleNightly`, or the CI artifact |
| release | `eu.kanade.tachiyomi` | `./gradlew :app:assembleRelease` (unsigned without the signing env vars) |
| J2K 1.8.1 reference | `eu.kanade.tachiyomi.j2k` | the J2K 1.8.1 release APK |

Each build makes one APK per ABI and a universal APK. Install the one that matches
`ro.product.cpu.abi`, or the universal one. The three Tachi builds install side by side.

```bash
adb -s <serial> install -r <apk>
adb -s <serial> logcat -c
adb -s <serial> shell am start -W -n eu.kanade.tachiyomi.debug/eu.kanade.tachiyomi.ui.main.MainActivity
adb -s <serial> logcat -d -b crash                       # empty when nothing crashed
adb -s <serial> logcat -d | grep -A 40 "FATAL EXCEPTION"
```

About shows the commit of the build: check it before you test, so a finding names the right build.

## Drive and capture

```bash
adb -s <serial> shell input tap <x> <y>                  # real pixels, from wm size
adb -s <serial> shell input swipe <x1> <y1> <x2> <y2> 300
adb -s <serial> shell input keyevent KEYCODE_BACK
adb -s <serial> shell uiautomator dump /sdcard/ui.xml && adb -s <serial> pull /sdcard/ui.xml <out-dir>/
adb -s <serial> exec-out screencap -p > <out-dir>/<screen>-<variant>.png
```

`exec-out` keeps the PNG bytes intact on every OS. Keep screenshots outside the repository unless a
document needs one; never commit one with personal data. Look at each screenshot you take.

For repeatable flows, Maestro runs `e2e/maestro` (`maestro test e2e/maestro/launch.yaml`).

## The matrix

Read the current values first, then test each screen in every variant:

```bash
adb -s <serial> shell cmd uimode night                   # prints the current night mode
adb -s <serial> shell settings get system font_scale
adb -s <serial> shell settings get system accelerometer_rotation
adb -s <serial> shell settings get system user_rotation
```

Each command in the table runs as `adb -s <serial> shell <command>`.

| Variant | Set | Restore |
| --- | --- | --- |
| Light | `cmd uimode night no` | the recorded mode |
| Dark | `cmd uimode night yes` | the recorded mode |
| Font scale 1.3 | `settings put system font_scale 1.3` | `settings put system font_scale <old>` |
| 720x1600 | `wm size 720x1600` | `wm size reset` |
| Landscape | `settings put system accelerometer_rotation 0`, then `settings put system user_rotation 1` | the recorded `accelerometer_rotation` and `user_rotation` |

Check in every variant: text is not cut or overlapping, touch targets are at least 48 dp, icons
have content descriptions (`uiautomator dump`), colors follow the theme, nothing jumps on rotation,
and state survives rotation and Back. When done, run the restore column and read the values again to
confirm.

## Compare with J2K 1.8.1

1. Bring both apps to the same screen with the same kind of data and the same settings.
2. Take a screenshot of each in the same variant, named `<screen>-<variant>-tachi.png` and
   `<screen>-<variant>-j2k.png`.
3. Compare layout, order of actions and menu items, labels, defaults, empty and error states, and
   motion (open, close, Back, rotation).
4. Every difference is a bug to fix or a divergence to record: load the `j2k-parity` skill.

## Report

For each screen: device, Android version, build package and commit, the variants run, the result,
the screenshot names, and each finding with steps to reproduce. Findings that are not fixed at once
go to the device-testing queue in `docs/exec-plans/tech-debt.md`. Say which variants or screens you
did not run.
