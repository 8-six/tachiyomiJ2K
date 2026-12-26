"""Traces the moments right after a cold start in J2K and the published Tachi nightly, on the standard library.

Each moment runs twice: as installed, with nothing compiled, and after compiling from the baseline profile.
Argument: the folder holding the Tachi nightly's x86_64 APK.
"""

import collections
import re
import shutil
import sys
import time
from pathlib import Path

sys.path.insert(0, "e2e/qa")
sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
import library_seed  # noqa: E402
import runs  # noqa: E402
import scroll_bisect  # noqa: E402
from bridge import adb, shell  # noqa: E402
from device import Device  # noqa: E402
from perfetto.trace_processor import TraceProcessor  # noqa: E402

TRACE = "/data/misc/perfetto-traces/cold.pftrace"


def library_tab(device) -> None:
    time.sleep(6)


def details(device) -> None:
    time.sleep(6)
    device.tap(f"^{library_seed.FIRST}($|,)", wait=8)


def tabs(device) -> None:
    time.sleep(6)
    device.tap("^Recents$", wait=4)
    device.tap("^Browse$", wait=4)


def figures(label: str, mode: str, moment: str, trace: Path, package: str, start: str, stats: str) -> None:
    number = runs.perf.summary_number
    total = number(stats, r"Total frames rendered: (\d+)")
    janky = number(stats, r"Janky frames: (\d+)")
    missed = number(stats, r"Number Missed Vsync: (\d+)")
    print(f"COLD\t{label}\t{mode}\t{moment}\tam start TotalTime={start} ms\tframes={total}\tjanky={janky}"
          f"\tmissed_vsync={missed}", flush=True)
    query = TraceProcessor(trace=str(trace)).query
    rows = list(query(f"""select s.name name, s.dur dur,
        s.dur - coalesce((select sum(c.dur) from slice c where c.parent_id = s.id), 0) own
        from slice s join thread_track tt on s.track_id = tt.id join thread t using (utid)
        join process p using (upid) where p.name = '{package}' and t.tid = p.pid and s.name != 'postAndWait'"""))
    longest = sorted(rows, key=lambda r: -r.own)[:5]
    print(f"SELF\t{label}\t{mode}\t{moment}\t" + " | ".join(f"{r.name[:60]} {r.own / 1e6:.0f} ms" for r in longest))
    frames = sorted((r for r in rows if r.name.startswith("Choreographer#doFrame")), key=lambda r: -r.dur)[:6]
    print(f"FRAME\t{label}\t{mode}\t{moment}\tlongest frames ms: {[round(r.dur / 1e6) for r in frames]}")
    total_of = collections.Counter()
    for row in rows:
        total_of[re.sub(r"[ :#]*-?\d[\d ]*$", "", row.name)[:50]] += row.own
    print(f"SUM\t{label}\t{mode}\t{moment}\t"
          + " | ".join(f"{name} {own / 1e6:.0f}" for name, own in total_of.most_common(7)), flush=True)


def trace_moment(label: str, mode: str, moment: str, device, action) -> None:
    shell(f"am force-stop {device.package}")
    time.sleep(3)
    shell(f"perfetto --background -o {TRACE} -t 30s -b 96mb -a {device.package} "
          "sched gfx view input wm am dalvik binder_driver")
    begun = time.time()
    time.sleep(1)
    started = shell(f"am start -W -n {device.activity}")
    start = runs.perf.summary_number(started, r"TotalTime: (\d+)")
    action(device)
    stats = shell(f"dumpsys gfxinfo {device.package}")
    # The file is whole only once the recording has ended.
    time.sleep(max(0, 34 - (time.time() - begun)))
    out = compare.OUT / f"{label}-{mode}-{moment}.pftrace"
    adb("pull", TRACE, str(out), timeout=120)
    figures(label, mode, moment, out, device.package, start, stats)


def main() -> None:
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")
    series = compare.OUT / "local"
    library_seed.build(series)
    for chapter in range(2, 101):
        folder = series / library_seed.FIRST
        shutil.copy(folder / "Chapter 1.cbz", folder / f"Chapter {chapter}.cbz")
    j2k = compare.OUT / "j2k.apk"
    compare.urllib.request.urlretrieve(compare.J2K_APK, j2k)
    targets = (
        ("J2K", compare.J2K, "/sdcard/TachiyomiJ2K/local", j2k),
        ("Tachi", compare.TACHI, f"/data/data/{compare.TACHI}/files/local",
         next(Path(sys.argv[1]).rglob("*.apk"))),
    )
    for label, package, folder, apk in targets:
        device = scroll_bisect.prepare(label, package, folder, apk, series)
        for mode in ("uncompiled", "speed-profile"):
            shell(f"cmd package compile --reset {package}", timeout=300)
            if mode == "speed-profile":
                if package == compare.TACHI:
                    compare.restart(device)
                    shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {package}"
                          "/androidx.profileinstaller.ProfileInstallReceiver")
                    time.sleep(3)
                shell(f"cmd package compile -m speed-profile -f {package}", timeout=900)
            time.sleep(20)
            for moment, action in (("start", library_tab), ("details", details), ("tabs", tabs)):
                try:
                    trace_moment(label, mode, moment, device, action)
                except Exception as error:
                    print(f"COLD\t{label}\t{mode}\t{moment}\tfailed: {error}", flush=True)


if __name__ == "__main__":
    main()
