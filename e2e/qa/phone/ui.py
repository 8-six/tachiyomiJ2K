"""One-off steps on the device: python3 ui.py start 'tap:^Browse$' 'shot:browse' back ls

tap, hold, wait_for: a pattern. at: x,y. swipe: x1,y1,x2,y2. up, down, back, start, ls. shot: a name.
sh: a shell command. wait: seconds. Fractions such as 0.5 are of the screen, integers are pixels.
"""

import os
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from bridge import adb, shell  # noqa: E402
from device import NIGHTLY, Device  # noqa: E402

device = Device(Path(os.environ.get("QA_OUT", "/tmp/qa")) / "audit", package=NIGHTLY)


def numbers(text: str) -> list:
    return [float(part) if "." in part else int(part) for part in text.split(",")]


def start() -> None:
    shell(f"am force-stop {device.package}")
    device.launch()


def ls() -> None:
    print([text for node in device.nodes() if (text := node.get("text") or node.get("content-desc"))])


def wait_for(label: str) -> None:
    if device.wait_for(label) is None:
        raise LookupError(f"nothing on screen matches {label!r}")


ALONE = {
    "up": lambda: device.swipe(0.5, 0.75, 0.5, 0.31, ms=250, wait=1.5),
    "down": lambda: device.swipe(0.5, 0.31, 0.5, 0.75, ms=250, wait=1.5),
    "back": lambda: device.back(wait=1.5),
    "start": start,
    "ls": ls,
}
WITH_VALUE = {
    "tap": lambda value: device.tap(value, wait=2),
    "hold": lambda value: device.tap(value, wait=2, hold=True),
    "wait_for": wait_for,
    "at": lambda value: device.tap_at(*numbers(value), wait=2),
    "swipe": lambda value: device.swipe(*numbers(value), wait=1.5),
    "shot": lambda value: (device.out / f"{value}.png").write_bytes(adb("exec-out", "screencap", "-p")),
    "sh": lambda value: print(shell(value)),
    "wait": lambda value: time.sleep(float(value)),
}

steps = [step.partition(":") for step in sys.argv[1:]]
for verb, colon, _ in steps:
    if verb not in (WITH_VALUE if colon else ALONE):
        sys.exit(f"unknown step {verb + colon!r}\n\n{__doc__}")
for verb, colon, value in steps:
    try:
        if colon:
            WITH_VALUE[verb](value)
        else:
            ALONE[verb]()
    except Exception as error:  # The next steps would act on the wrong screen.
        sys.exit(f"failed {verb}{colon}{value}: {type(error).__name__}: {error}")
