"""Frame figures of the main journeys, five times each. ONLY=bc picks some by their letter.

Every position is found before the figures start, so no screen dump runs while they are read. Needs the library of
restore.py. TACHI_QA_PACKAGE=eu.kanade.tachiyomi.debug measures a debug package built with optimization.
"""

import os
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import seed  # noqa: E402
from bridge import shell  # noqa: E402
from device import DEBUG, NIGHTLY, Device  # noqa: E402

PACKAGE = os.environ.get("TACHI_QA_PACKAGE", NIGHTLY)
if PACKAGE not in (NIGHTLY, DEBUG):
    sys.exit("TACHI_QA_PACKAGE must be the nightly or the debug package")
OUT = Path(os.environ.get("QA_OUT", "/tmp/qa"))
COVER = "^Blue Harbor($|,)"
TABS = ("Recents", "Browse", "Library")

device = Device(OUT / "measure", package=PACKAGE)


def chosen(letter: str) -> bool:
    return letter in os.environ.get("ONLY", letter)


def tap(point: tuple[int, int]) -> str:
    return f"input tap {point[0]} {point[1]}"


def swipe(x1: float, y1: float, x2: float, y2: float, ms: int) -> str:
    return f"input swipe {device.x(x1)} {device.y(y1)} {device.x(x2)} {device.y(y2)} {ms}"


def home() -> None:
    shell(f"am force-stop {PACKAGE}")
    device.launch()
    device.tap("^Library$", wait=3)


def idle() -> str:
    home()
    return "sleep 10"


def open_details() -> str:
    home()
    cover = device.wait_for(COVER)
    if cover is None:
        raise LookupError("Blue Harbor is not in the library: run restore.py")
    return f"{tap(cover)}; sleep 2; input keyevent 4; sleep 2"


def open_reader() -> str:
    home()
    device.tap(COVER, wait=4)
    return f"{tap(seed.read_button(device))}; sleep 3; input keyevent 4; sleep 2"


def turn_pages() -> str:
    home()
    device.tap(COVER, wait=4)
    device.tap_at(*seed.read_button(device), wait=4)
    return f"for i in $(seq 15); do {swipe(0.14, 0.5, 0.86, 0.5, 150)}; sleep 0.7; done; sleep 1"


def scroll_source() -> str:
    home()
    device.tap_at(*device.bar_item("Browse"), wait=3)
    device.tap("^Local source$", wait=4)
    down, up = swipe(0.5, 0.75, 0.5, 0.25, 200), swipe(0.5, 0.25, 0.5, 0.75, 200)
    return "; ".join(f"for i in $(seq 6); do {move}; sleep 0.6; done" for move in (down, up)) + "; sleep 1"


def switch_tabs() -> str:
    home()
    taps = [tap(device.bar_item(name)) for name in TABS]
    return "; ".join(f"{command}; sleep 0.8" for command in taps * 5)


# Each one goes to its screen and gives the shell command to measure.
JOURNEYS = {
    "a library idle 10s": idle,
    "b library-details-back": open_details,
    "c details-reader-exit": open_reader,
    "d 15 pages": turn_pages,
    "e source list scroll": scroll_source,
    "f tabs": switch_tabs,
}


def stats() -> list[str]:
    text = shell(f"dumpsys gfxinfo {PACKAGE}")

    def get(pattern: str) -> str:
        match = re.search(pattern, text)
        if match is None:
            raise LookupError(f"gfxinfo has no {pattern!r}")
        return match.group(1)

    frames = re.findall(r"(\d+)ms=(\d+)", get(r"HISTOGRAM: (.*)"))
    worst = max((int(ms) for ms, count in frames if int(count)), default=0)
    return [get(r"Total frames rendered: (\d+)"), get(r"Janky frames: (\d+ \([\d.]+%\))"),
            *(get(rf"\b{p}th percentile: (\d+)ms") for p in (50, 90, 95, 99)), str(worst)]


def main() -> int:
    failed = 0
    print("journey\trep\tframes\tjanky\tp50\tp90\tp95\tp99\tworst")
    for name, prepare in JOURNEYS.items():
        if not chosen(name[0]):
            continue
        try:
            command = prepare()
            for rep in range(1, 6):
                shell(f"dumpsys gfxinfo {PACKAGE} reset >/dev/null")
                shell(command)
                print("\t".join([name, str(rep), *stats()]), flush=True)
        except Exception as error:  # The other journeys start from the app's own start.
            print(f"# {name}: failed: {type(error).__name__}: {error}", flush=True)
            failed = 1
    print(shell("dumpsys battery | grep -E 'temperature|level'; dumpsys thermalservice | grep -m1 'Thermal Status'"))
    return failed


if __name__ == "__main__":
    sys.exit(main())
