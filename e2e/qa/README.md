# QA on an emulator or a phone

Scripts that drive a running Tachi, capture it and measure it, with synthetic series only. Pictures
of a screen without a device come from [screenshots](../../docs/screenshots.md); the rules for a
phone are in [device-test](../../.agents/skills/device-test/SKILL.md).

No account signs in here, and no capture shows a real source's pages, covers or titles: the
repository and its artifacts are public.

## On GitHub, without a device

Each workflow starts by hand, in the Actions tab or with `gh api`:

```bash
gh api -X POST repos/8-six/tachiyomiJ2K/actions/workflows/qa-emulator.yml/dispatches \
  -f ref=next -f 'inputs[only]=perf_screens perf_reader'
```

| Workflow             | What it does                                             | Inputs                  |
| -------------------- | -------------------------------------------------------- | ----------------------- |
| `qa-emulator`        | Runs the scenarios; captures and films in an artifact    | `only`, `target`, `api` |
| `qa-frames`          | Frame and trace figures of the published nightly, in log | `script`                |
| `qa-compare-commits` | Builds each commit and compares their frames, in the log | `commits`, `script`     |
| `qa-baseline`        | Generates the baseline and startup profiles              | `journey`               |

`target` needs the debug APK that `ci.yml` keeps for each commit of `next`. To ship new profiles,
copy the two files of the `baseline-profile` artifact to `app/src/main/generated/baselineProfiles`.

The `qa-captures` artifact holds one folder per scenario and:

| File                    | What it holds                                                         |
| ----------------------- | --------------------------------------------------------------------- |
| `summary.tsv`           | Result, crash and time of each scenario                               |
| `perf.tsv`              | FPS, janky frames, frame time percentiles, memory, CPU and cold start |
| `motion.tsv`            | Moments of the recordings marked as blank, flash or cut               |
| `*.mp4`, `*.frames.png` | Each recording and the sheet of its frames                            |

## On an emulator here

With one `google_apis` emulator connected, from the root of the repository:

```bash
pip install pillow numpy
python3 e2e/qa/run.py --apk <folder of the debug APK> --nightly <folder of the nightly APK> \
  --out <folder outside the repository> --only perf_screens
python3 e2e/qa/motion.py <the same folder>   # sheets of the films, needs ffmpeg
```

It erases the data of both builds. The first scenario adds the series by hand, which takes minutes;
the next ones unpack the copy kept on the device (`seed.py`).

A scenario is a file of `scenarios/` with `run(device)`. One named `perf_*` runs on the nightly, the
others on the debug build. `fixtures.step` notes a step that fails and goes on. `device.motion`
films an action, `device.measure` reads its figures: never both at once, since filming costs frames.

## On a rooted phone

The phone scripts tap by position on a 720x1600 screen. `phone/adb` stands in for `adb` and runs
shell commands as root:

```bash
export QA_ADB=$(command -v adb) QA_SERIAL=<serial> QA_OUT=<folder outside the repository>
export PATH="$PWD/e2e/qa/phone:$PATH"
```

| Command, after `e2e/qa/phone/`                | What it does                                                      |
| --------------------------------------------- | ----------------------------------------------------------------- |
| `install_latest.sh <serial>`                  | Installs the published nightly with its profile; keeps the data   |
| `restore.py`                                  | Erases the app's data and puts the synthetic library back         |
| `ui.py start 'tap:^Library$' shot:library ls` | Loose steps; `ls` prints what is on screen                        |
| `run_phone.py <out> perf_reader`              | Scenarios of the emulator on the phone                            |
| `measure.py`                                  | Frames of six journeys, five times each; `ONLY=bc` picks some     |
| `trace.py`                                    | Perfetto and simpleperf of two journeys, in the current folder    |
| `worst_frames.py <folder> b c`                | Worst frames of those traces; `TRACE_PROCESSOR` is Perfetto's     |
| `jumps.py <film> <temporary folder>`          | How far the page is from its last place in each frame of a film   |
| `tunnel.py`                                   | Reaches a phone on a tailnet from a machine without a network one |

`tour/tour.sh <serial> e2e/qa/tour/main.steps <out>` walks through the whole app inside the phone in
one go, captures each page and lists small targets, missing labels, weak contrast and overlaps in
`log.txt`. It needs `ANDROID_JAR` (platform 34) and `R8_JAR`, and no root. See the images with
`tools/screenshots/contact_sheet.py`.

## Figures that count

- An emulator draws in software: compare builds and screens there, never with a phone.
- On a phone, install with the profile. `dumpsys package dexopt` must say `speed-profile`; after a
  plain `adb install` it says `verify`, and the figures are far worse.
- Note the commit, refresh rate, temperature and thermal status, off the charger, and read the first
  repetition after a `force-stop` apart from the others.
- Do not dump the screen (`ls`, `find`) or record a trace while frames are measured.
