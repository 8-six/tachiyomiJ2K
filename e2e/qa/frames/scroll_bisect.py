"""Library scroll of several builds on one emulator, to find the change that costs frames.

Argument: a folder holding one folder per build, each named for its label and holding the x86_64 APK.
Every build is compiled fully, so that their differing baseline profiles do not count.
"""

import sys
import time
from pathlib import Path

sys.path.insert(0, "e2e/qa")
sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
import library_seed  # noqa: E402
import runs  # noqa: E402
import trace  # noqa: E402
from bridge import adb, shell  # noqa: E402
from device import Device  # noqa: E402
from perfetto.trace_processor import TraceProcessor  # noqa: E402


def titles(device) -> str:
    """The first and last works on screen."""
    found = sorted(t[:8] for t in runs.shown(device) if t.startswith("Work "))
    return f"{found[0]} .. {found[-1]} ({len(found)} on screen)" if found else "no work on screen"


def down(device) -> None:
    for _ in range(12):
        device.swipe(0.500, 0.750, 0.500, 0.250, ms=200, wait=0.6)


def collections_of_garbage(device, out: Path) -> int:
    path = "/data/misc/perfetto-traces/gc.pftrace"
    shell(f"perfetto --background -o {path} -t 40s -b 64mb -a {device.package} sched gfx view dalvik")
    time.sleep(1)
    compare.scroll(device, 12)
    time.sleep(12)
    adb("pull", path, str(out), timeout=120)
    rows = TraceProcessor(trace=str(out)).query(
        "select count(*) n from slice s join thread_track tt on s.track_id = tt.id join thread t using (utid) "
        f"join process p using (upid) where p.name = '{device.package}' and s.name like '%GC' and s.name like '%concurrent%'")
    return next(iter(rows)).n


def measure(label: str, device) -> None:
    runs.library(device)
    start = titles(device)
    down(device)
    time.sleep(1)
    print(f"# {label}: first {start} | after 12 swipes down {titles(device)}", flush=True)
    for run in (1, 2, 3):
        cache = "warm"
        if run == 1:
            cache = "cold"
            shell(f"am force-stop {device.package}; rm -rf /data/data/{device.package}/cache/*")
        runs.library(device)
        result = runs.figures(device.package, lambda: compare.scroll(device, 12))
        print(f"ROW\t{label}\t{run} {cache}\t" + "\t".join(result[key] for key in runs.COLUMNS), flush=True)
    runs.library(device)
    print(f"# {label}: GC slices in one run: {collections_of_garbage(device, compare.OUT / f'{label}-gc.pftrace')}",
          flush=True)
    if label.startswith(("C0", "C1", "J2K")):
        runs.library(device)
        out = compare.OUT / f"{label}.pftrace"
        trace.record(device, out)
        trace.report(label, out, device.package)


def prepare(label: str, package: str, folder: str, apk: Path, series: Path) -> Device:
    shell(f"pm uninstall {package} || true")
    adb("install", str(apk), timeout=300)
    device = Device(compare.OUT / label, package=package)
    device.restore()
    device.launch()
    compare.seed(package, folder, series)
    if package == compare.J2K:
        shell(f"appops set {package} MANAGE_EXTERNAL_STORAGE allow")
    add_first(device)
    library_seed.seed_database(package)
    shell(f"cmd package compile -m speed -f {package}", timeout=900)
    time.sleep(30)
    return device


def add_first(device) -> None:
    compare.restart(device)
    device.tap("^Browse$", wait=3)
    device.tap("Local source", wait=20)
    # J2K takes minutes to list hundreds of folders for the first time.
    for _ in range(40):
        if device.find(f"^{library_seed.FIRST}($|,)"):
            break
        time.sleep(5)
    device.tap(f"^{library_seed.FIRST}($|,)", wait=3, hold=True)
    time.sleep(3)


def main() -> None:
    builds = sorted(Path(sys.argv[1]).rglob("*.apk"))
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")
    series = compare.OUT / "local"
    library_seed.build(series)
    j2k = compare.OUT / "j2k.apk"
    compare.urllib.request.urlretrieve(compare.J2K_APK, j2k)
    print("ROW\tbuild\trun\t" + "\t".join(runs.COLUMNS), flush=True)
    targets = [("J2K", compare.J2K, "/sdcard/TachiyomiJ2K/local", j2k)]
    # A lone artifact is unpacked straight into the folder, several into a folder each.
    for apk in builds:
        folder = f"/data/data/{compare.TACHI}/files/local"
        label = apk.parent.name.removeprefix("bisect-") if apk.parent != Path(sys.argv[1]) else "C1-ac4e0c4b"
        targets.append((label, compare.TACHI, folder, apk))

    for label, package, folder, apk in targets:
        device = None
        try:
            device = prepare(label, package, folder, apk, series)
            measure(label, device)
        except Exception as error:
            on_screen = runs.shown(device)[:30] if device else []
            print(f"ROW\t{label}\tfailed: {type(error).__name__}: {error}; on screen: {on_screen}", flush=True)


if __name__ == "__main__":
    main()
# rerun for the longest slices
