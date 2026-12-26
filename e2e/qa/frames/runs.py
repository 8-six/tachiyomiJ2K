"""Three runs of the same gestures in J2K and in two builds of Tachi, on one emulator, and one trace of each build.

Arguments: a folder holding one folder per Tachi build, each named after its commit and holding the x86_64 APK.
"""

import sys
import time
from pathlib import Path

sys.path.insert(0, "e2e/qa")
sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
import perf  # noqa: E402
import trace  # noqa: E402
from bridge import adb, shell  # noqa: E402
from device import Device  # noqa: E402

COLUMNS = ("frames", "seconds", "p50_ms", "p90_ms", "p99_ms", "janky_percent", "missed_vsync", "slow_ui", "slow_draw")


def figures(package: str, action) -> dict[str, str]:
    shell(f"dumpsys gfxinfo {package} reset")
    start = time.time()
    action()
    seconds = time.time() - start
    time.sleep(0.5)
    stats = shell(f"dumpsys gfxinfo {package}")
    number = perf.summary_number
    return {
        "frames": number(stats, r"Total frames rendered: (\d+)"),
        "seconds": f"{seconds:.1f}",
        "p50_ms": number(stats, r"50th percentile: (\d+)ms"),
        "p90_ms": number(stats, r"90th percentile: (\d+)ms"),
        "p99_ms": number(stats, r"99th percentile: (\d+)ms"),
        "janky_percent": number(stats, r"Janky frames: \d+ \(([\d.]+)%\)"),
        "missed_vsync": number(stats, r"Number Missed Vsync: (\d+)"),
        "slow_ui": number(stats, r"Number Slow UI thread: (\d+)"),
        "slow_draw": number(stats, r"Number Slow issue draw commands: (\d+)"),
    }


def shown(device) -> list[str]:
    return [t for n in device.nodes() if (t := n.get("text") or n.get("content-desc"))]


def library(device) -> None:
    compare.restart(device)
    device.tap("^Library$", wait=3)


def measure(label: str, device) -> None:
    library(device)
    print(f"# {label}: library shows {shown(device)[:24]}", flush=True)

    def open_and_back():
        point = device.find(compare.BLUE)
        for _ in range(5):
            device.tap_at(*point, wait=1.5)
            device.back(wait=1.5)

    def to_library():
        library(device)
        return lambda: compare.scroll(device, 12)

    def to_details():
        library(device)
        device.tap(compare.BLUE, wait=5)
        return lambda: compare.scroll(device, 14)

    def to_open():
        library(device)
        return open_and_back

    for name, reach in (("library scroll", to_library), ("details scroll", to_details), ("open and back", to_open)):
        for run in (1, 2, 3):
            try:
                result = figures(device.package, reach())
                print(f"ROW\t{label}\t{name}\t{run}\t" + "\t".join(result[key] for key in COLUMNS), flush=True)
            except Exception as error:
                print(f"ROW\t{label}\t{name}\t{run}\tfailed: {error}; on screen: {shown(device)[:30]}", flush=True)


def prepare(package: str, folder: str, apk: Path, series: Path) -> Device:
    shell(f"pm uninstall {package} || true")
    adb("install", str(apk), timeout=300)
    device = Device(compare.OUT / package, package=package)
    device.restore()
    device.launch()
    compare.seed(package, folder, series)
    if package == compare.J2K:
        shell(f"appops set {package} MANAGE_EXTERNAL_STORAGE allow")
    compare.fill_library(device)
    if package == compare.TACHI:
        shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {package}"
              "/androidx.profileinstaller.ProfileInstallReceiver")
        time.sleep(3)
    shell(f"cmd package compile -m speed-profile -f {package}", timeout=600)
    time.sleep(45)
    return device


def main() -> None:
    builds = sorted(Path(sys.argv[1]).iterdir())
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")
    j2k_apk = compare.OUT / "j2k.apk"
    compare.urllib.request.urlretrieve(compare.J2K_APK, j2k_apk)
    series = compare.OUT / "local"
    compare.build_fixtures(series)
    print("ROW\tbuild\tscreen\trun\t" + "\t".join(COLUMNS), flush=True)
    measure("j2k", prepare(compare.J2K, "/sdcard/TachiyomiJ2K/local", j2k_apk, series))

    for build in builds:
        apk = next(build.rglob("*x86_64*.apk"))
        device = prepare(compare.TACHI, f"/data/data/{compare.TACHI}/files/local", apk, series)
        measure(build.name, device)
        library(device)
        out = compare.OUT / f"{build.name}.pftrace"
        trace.record(device, out)
        trace.report(build.name, out, device.package)


if __name__ == "__main__":
    main()
