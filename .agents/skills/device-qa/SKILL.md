---
name: device-qa
description: Runs Tachi on an emulator or a phone with the scripts of e2e/qa. Use when a change needs proof on a device, when measuring frames or startup, when comparing with J2K 1.8.1, or when writing or fixing a QA scenario.
---

A screenshot test is faster and needs no device. Use a device for what it cannot show: motion, gestures, system dialogs,
real files, frames and startup.

QA runs on a test phone over adb, or on a local emulator. GitHub Actions has no part in it: do not add a workflow for
it. Without either device, as in a cloud session, say what still needs one.

## Safety

- `run.py`, `restore.py` and `frames/` **erase the nightly or debug app. `frames/` and `perf_measure` erase J2K too, and
  `generate-profile.sh` the stable app.** On a phone they stop unless `QA_ERASE=1` is set. Set it only on a test phone,
  after its owner agreed: a library there is lost.
- The repository is public. Use the synthetic series of `fixtures.py`, sign in to no account, and save no capture or
  screen text of a real source: set `device.private = True` while one is open.
- Keep output outside the repository, and phone addresses and serials out of it.
- The scripts put a phone's settings back when they end. After a killed run or a lost connection, check its theme,
  rotation, navigation bar, animations and clock.

## Prepare

A phone needs root (`su`), except for `tour.sh` and `install_latest.sh`. From the root of the repository:

```sh
export QA_ADB=$(command -v adb) QA_SERIAL=<serial> QA_OUT=<folder outside the repository>
export PATH="$PWD/e2e/qa/phone:$PATH"  # an adb that runs shell commands as root on that phone
e2e/qa/phone/install_latest.sh "$QA_SERIAL"  # the published nightly with its profile; keeps the data
```

An emulator needs only a `google_apis` image, for `adb root`, and to be the one device connected. The scripts that read
traces or draw covers need `pip install pillow numpy perfetto`, and films need `ffmpeg`.

## Run

| Need                                    | Command, after `e2e/qa/`                                                            |
| --------------------------------------- | ----------------------------------------------------------------------------------- |
| Scenarios                               | `run.py --out <folder> --only perf_reader`, then `motion.py <folder>` for the films |
| Loose steps on the nightly              | `phone/ui.py start 'tap:^Library$' shot:library ls`                                 |
| The synthetic library back              | `phone/restore.py`                                                                  |
| Frames of six journeys                  | `phone/measure.py`, after `restore.py`; `ONLY=bc` picks some                        |
| Why b and c are slow                    | `phone/trace.py`, then `phone/worst_frames.py $QA_OUT b c`                          |
| Frames against J2K 1.8.1                | `frames/screens.py <folder of the nightly APK>`                                     |
| Frames of builds against each other     | `frames/runs.py <folder>`, with one folder per build inside                         |
| Main pages, with an accessibility audit | `tour/tour.sh <serial> e2e/qa/tour/main.steps <folder>`                             |
| New baseline profiles                   | `benchmark/generate-profile.sh`, which writes them into `app/src/main/generated`    |

The other scripts of `phone/` and `frames/` say at the top what they measure and what they need.

`run.py` tests the installed builds. To test a change, build it and pass the folder: `--apk` for debug, `--nightly` for
the nightly. **`perf_*` scenarios run on the nightly, the others on debug.**

```sh
./gradlew :app:assembleNightly
python3 e2e/qa/run.py --nightly app/build/outputs/apk/nightly --out "$QA_OUT" --only perf_reader
```

## Read the result

`ok` means that no step raised an error, not that the app did the right thing. The scenarios check only part of what
they show. Before you call something verified:

1. Open the captures, and the `*.frames.png` sheet of each film.
2. Read the lines of the log that start with `#`. They print what was on screen.
3. Treat `motion.tsv` as places to look at: content that loads late is marked too.

## Write a scenario

A file in `scenarios/` with `run(device)`. The name picks the build: `perf_*` runs on the nightly, any other on debug.

- Start with `seed(device)` for a filled library, or `clean_start(device)` for an empty one with the series on disk.
  `clean_start` works on debug only.
- Wrap each part in `fixtures.step`, so that a failure is noted and the rest still runs.
- **Raise when the result is wrong.** A `print` leaves the run green.
- Wait with `device.wait_for`, and find by label. Give positions as fractions, since the screen size varies.
- Reach a tab of the bottom bar with `device.bar_item`: the page can carry the same title.
- Film with `device.motion`. Measure in `phone/` or `frames/` instead, since filming costs frames.

## Figures

- An emulator draws in software. Compare builds or screens on the same one, never with a phone.
- On a phone, `dumpsys package dexopt` must say `speed-profile`. A plain `adb install` leaves `verify`, which is far
  slower; `install_latest.sh` installs the profile too.
- Measure off the charger, and note the commit, refresh rate, temperature and thermal status. Keep the first repetition
  after a `force-stop` apart.
- Do not dump the screen (`ls`, `find`) or record a trace while measuring.

## Report

Name the commit, the build, the device and Android version, what ran and what did not. Give each finding its capture and
the steps to repeat it.
