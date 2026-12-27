"""Frame figures of the same journeys in J2K 1.8.1 and in Tachi without and with its baseline profile.

One emulator, the same synthetic series, relative numbers only. Results go to the log as TSV.
"""

import shutil
import sys
import tempfile
import time
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import fixtures  # noqa: E402
import perf  # noqa: E402
from bridge import abi, adb, apk_in, require_erasable, shell  # noqa: E402
from device import Device, keep_settings  # noqa: E402

J2K = "eu.kanade.tachiyomi.j2k"
TACHI = "eu.kanade.tachiyomi.nightly"
J2K_RELEASE = "https://github.com/Jays2Kings/tachiyomiJ2K/releases/download/v1.8.1"
SHELVES = [f"Shelf {number:02}" for number in range(1, 19)]
BLUE = "^Blue Harbor($|,)"
OUT = Path(tempfile.mkdtemp())
FAILED: list[str] = []


def start(*packages: str) -> None:
    """Readies the device of a script that erases `packages`."""
    for package in packages:
        require_erasable(package)
    keep_settings()
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")


def failed(row: str) -> None:
    """Notes a failure and lets the script go on; `finish` then ends it with an error."""
    FAILED.append(row)
    print(row, flush=True)


def finish() -> None:
    if FAILED:
        raise SystemExit(f"{len(FAILED)} failed")


def j2k_apk() -> Path:
    path = OUT / "j2k.apk"
    urllib.request.urlretrieve(f"{J2K_RELEASE}/tachiyomij2k-{abi()}-v1.8.1.apk", path)
    return path


def build_fixtures(root: Path) -> None:
    fixtures.build(root)
    # A long chapter list and enough works that the library scrolls.
    for chapter in range(21, 101):
        shutil.copy(root / "Blue Harbor" / "Chapter 1.cbz", root / "Blue Harbor" / f"Chapter {chapter}.cbz")
    for name in SHELVES:
        shutil.copytree(root / "Quiet Sea", root / name)


def seed(package: str, folder: str, temp: Path) -> None:
    shell(f"mkdir -p {folder}")
    adb("push", f"{temp}/.", folder, timeout=600)
    if folder.startswith("/data/data/"):
        owner, label = shell(f"stat -c '%u %C' /data/data/{package}").split()
        shell(f"chown -R {owner}:{owner} /data/data/{package}/files; chcon -R {label} /data/data/{package}/files")
    for permission in ("POST_NOTIFICATIONS", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE"):
        shell(f"pm grant {package} android.permission.{permission} || true")


def restart(device) -> None:
    shell(f"am force-stop {device.package}")
    device.launch()


def scroll(device, times: int) -> None:
    for _ in range(times):
        device.swipe(0.500, 0.750, 0.500, 0.250, ms=200, wait=0.6)
    for _ in range(times):
        device.swipe(0.500, 0.250, 0.500, 0.750, ms=200, wait=0.6)


def fill_library(device) -> None:
    """Long press adds a work from the source's grid in both apps."""
    restart(device)
    device.tap("^Browse$", wait=3)
    device.tap("Local source", wait=8)
    added = set()
    for _ in range(8):
        for title in ["Blue Harbor", *SHELVES]:
            point = None if title in added else device.find(f"^{title}($|,)")
            if point and point[1] < device.height * 0.81:
                device.tap_at(*point, wait=1.5, hold=True)
                added.add(title)
        device.swipe(0.500, 0.688, 0.500, 0.312, wait=1)
    print(f"# {device.package}: {len(added)} works long-pressed", flush=True)
    missing = {"Blue Harbor", *SHELVES} - added
    if missing:
        raise LookupError(f"not found in the local source: {sorted(missing)}")


def journeys(device):
    """Each screen: how to get there, then what is measured."""

    def library():
        restart(device)
        device.tap("^Library$", wait=3)

    def details():
        library()
        for _ in range(4):
            if device.find(BLUE):
                break
            device.swipe(0.500, 0.312, 0.500, 0.750, wait=1)
        device.tap(BLUE, wait=5)

    def tabs():
        library()

    def switch():
        points = [device.find(f"^{name}$") for name in ("Recents", "Browse", "Library")]

        def act():
            for _ in range(10):
                for point in points:
                    device.tap_at(*point, wait=0.8)

        return act

    def settings():
        library()
        if device.find("^Settings$") is None:
            device.tap("More options|^More$", wait=2)
        device.tap("^Settings$", wait=4)
        device.tap("^Read(ing|er)$", wait=4)

    def reader():
        details()
        device.tap("Start reading|Continue|^Read chapter|^Read again|^Chapter (1|100)$", wait=8)

    def turn():
        for _ in range(20):
            device.swipe(0.167, 0.500, 0.833, 0.500, ms=150, wait=0.6)
        for _ in range(20):
            device.swipe(0.833, 0.500, 0.167, 0.500, ms=150, wait=0.6)

    return (
        ("library scroll", library, lambda: lambda: scroll(device, 12)),
        ("details scroll", details, lambda: lambda: scroll(device, 14)),
        ("tab switches", tabs, switch),
        ("settings scroll", settings, lambda: lambda: scroll(device, 12)),
        ("reader pages", reader, lambda: turn),
    )


def profile_of(device, name: str) -> None:
    """Where the main thread spends the journey: the top symbols by CPU time."""
    pid = shell(f"pidof {device.package}").split()[0]
    shell(f"simpleperf record -t {pid} -e cpu-clock --duration 12 -o /data/local/tmp/perf.data >/dev/null 2>&1 &")
    time.sleep(1)
    scroll(device, 6)
    time.sleep(8)
    for sort in ("dso", "symbol"):
        report = shell(f"simpleperf report -i /data/local/tmp/perf.data --sort {sort} 2>/dev/null | head -22 || true")
        print(f"# {name}: main thread by {sort}\n{report}", flush=True)


def measure(label: str, device, hints: bool = False) -> None:
    for name, reach, make in journeys(device):
        try:
            reach()
            action = make()
            figures = perf.measure(device.package, action)
            row = "\t".join(figures.get(key, "") for key in COLUMNS)
            print(f"ROW\t{label}\t{name}\t{row}", flush=True)
            if hints and name in ("library scroll", "details scroll", "settings scroll"):
                profile_of(device, name)
        except Exception as error:
            shown = [n.get("text") or n.get("content-desc") for n in device.nodes()]
            failed(f"ROW\t{label}\t{name}\tfailed: {error}; on screen: {[t for t in shown if t][:8]} ... {[t for t in shown if t][-14:]}")


COLUMNS = ("frames", "fps", "janky_percent", "p50_ms", "p90_ms", "p95_ms", "p99_ms")


def main() -> None:
    start(J2K, TACHI)
    nightly = apk_in(Path(sys.argv[1]))
    adb("install", "-r", str(j2k_apk()), timeout=300)
    adb("install", "-r", str(nightly), timeout=300)
    series = OUT / "local"
    build_fixtures(series)

    devices = {}
    for package, folder in ((J2K, "/sdcard/TachiyomiJ2K/local"), (TACHI, f"/data/data/{TACHI}/files/local")):
        device = Device(OUT / package, package=package)
        device.restore()
        device.launch()
        seed(package, folder, series)
        if package == J2K:
            shell(f"appops set {J2K} MANAGE_EXTERNAL_STORAGE allow")
        fill_library(device)
        devices[package] = device

    print("ROW\tbuild\tscreen\t" + "\t".join(COLUMNS), flush=True)
    # Let the emulator settle before the first figures.
    time.sleep(60)

    shell(f"cmd package compile -m speed-profile -f {J2K}", timeout=600)
    measure("j2k", devices[J2K])
    shell(f"cmd package compile --reset {TACHI}", timeout=600)
    measure("tachi no profile", devices[TACHI])
    restart(devices[TACHI])
    shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {TACHI}/androidx.profileinstaller.ProfileInstallReceiver")
    time.sleep(3)
    print(shell(f"cmd package compile -m speed-profile -f {TACHI}", timeout=600), flush=True)
    measure("tachi with profile", devices[TACHI], hints=True)
    finish()


if __name__ == "__main__":
    main()
