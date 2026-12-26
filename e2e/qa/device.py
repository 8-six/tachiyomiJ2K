"""Drives the emulator over adb for the QA scenarios. Standard library only."""

import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import perf
from bridge import adb, shell

DEBUG = "eu.kanade.tachiyomi.debug"
# A tall phone (452 x 985 dp, font 0.85) with a quarter of its pixels, so films stay smooth on a software GPU.
SCREEN = (636, 1386, 225)
TRUE_SCREEN = (1272, 2772, 450)
FONT = 0.85
# The optimized build. Its figures mean something; a debug build of Compose is several times slower.
NIGHTLY = "eu.kanade.tachiyomi.nightly"


class Device:
    """One scenario's view of the emulator. Captures go to `out`, numbered in the order they were taken."""

    def __init__(self, out: Path, package: str = DEBUG) -> None:
        self.out = out
        self.package = package
        self.activity = f"{package}/eu.kanade.tachiyomi.ui.main.MainActivity"
        self.figures: list[dict[str, str]] = []
        self.count = 0
        self.width, self.height = SCREEN[:2]
        out.mkdir(parents=True, exist_ok=True)

    def path(self, name: str, suffix: str) -> Path:
        self.count += 1
        return self.out / f"{self.count:02d}-{name}{suffix}"

    def reset(self) -> None:
        shell(f"pm clear {self.package}")

    def launch(self) -> str:
        result = shell(f"am start -W -n {self.activity}")
        time.sleep(0.5)
        return result

    def shot(self, name: str) -> None:
        self.path(name, ".png").write_bytes(adb("exec-out", "screencap", "-p"))

    def record(self, name: str, action, seconds: int = 6) -> None:
        """Films `action`, which runs one second after the recording starts."""
        process = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", str(seconds), "/sdcard/qa.mp4"])
        time.sleep(1)
        try:
            action()
        finally:
            process.wait(timeout=seconds + 30)
        adb("pull", "/sdcard/qa.mp4", str(self.path(name, ".mp4")))

    def slow(self, scale: float) -> None:
        """Slows every animation, to see it frame by frame. 1 is the normal speed."""
        for key in ("animator_duration_scale", "transition_animation_scale", "window_animation_scale"):
            shell(f"settings put global {key} {scale}")

    def measure(self, what: str, action) -> None:
        """Notes the frame, memory and CPU figures of `action`. Never film at the same time: filming costs frames."""
        self.figures.append({"what": what, **perf.measure(self.package, action)})

    def measure_start(self, what: str = "cold start") -> None:
        self.figures.append({"what": what, "start_ms": perf.cold_start_ms(self.package, self.activity)})

    def motion(self, name: str, action, undo=None, scale: float = 5, seconds: int = 6) -> None:
        """Films `action` at normal speed, then `undo` and the same again slowed down.

        The slow one shows each step; the normal one shows what a reader sees. motion.py makes the frame sheets.
        """
        self.record(name, action, seconds=seconds)
        if undo is None:
            return
        undo()
        self.slow(scale)
        try:
            self.record(f"{name}-slow", action, seconds=min(int(seconds * scale / 2), 20))
        finally:
            self.slow(1)

    def gestures(self) -> None:
        """Gesture navigation with the predictive back animation on."""
        shell("settings put global enable_back_animation 1")
        shell("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural")
        time.sleep(3)

    def back_gesture(self, name: str, commit: bool = True) -> None:
        """Films a Back swipe held halfway, then released, or returned to the edge to cancel it."""

        def swipe() -> None:
            middle = self.height // 2
            shell(f"input motionevent DOWN 2 {middle}")
            for x in range(20, 320, 30):
                shell(f"input motionevent MOVE {x} {middle}")
            time.sleep(1)
            self.shot(f"{name}-held")
            if not commit:
                for x in range(290, 0, -40):
                    shell(f"input motionevent MOVE {x} {middle}")
            shell(f"input motionevent UP {320 if commit else 2} {middle}")

        self.record(name, swipe, seconds=8)

    def nodes(self) -> list:
        for _ in range(5):
            # The dump fails while something on screen never stops moving.
            dump = shell("uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && cat /sdcard/ui.xml || true")
            if dump.startswith("<?xml"):
                return list(ET.fromstring(dump).iter("node"))
            time.sleep(1)
        return []

    def tree(self, name: str) -> None:
        """Saves the texts, descriptions and bounds on screen, for touch targets and labels."""
        rows = [
            f"{n.get('bounds')}\t{n.get('class')}\tclick={n.get('clickable')}\t{n.get('text')!r}\t{n.get('content-desc')!r}"
            for n in self.nodes()
        ]
        self.path(name, ".txt").write_text("\n".join(rows))

    def find(self, label: str):
        """The centre of the first node whose text or description is `label`, or matches it as a pattern."""
        nodes = self.nodes()  # One dump serves both passes: each costs seconds.
        for exact in (True, False):
            for node in nodes:
                values = [node.get("text") or "", node.get("content-desc") or ""]
                if label in values if exact else any(re.search(label, value) for value in values):
                    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
                    return (left + right) // 2, (top + bottom) // 2
        return None

    def wait_for(self, label: str, timeout: float = 10):
        """Looks until `label` shows, so that a step goes on as soon as its screen is there."""
        end = time.time() + timeout
        while True:
            point = self.find(label)
            if point is not None or time.time() > end:
                return point
            time.sleep(0.3)

    def tap(self, label: str, wait: float = 0.3, hold: bool = False) -> None:
        point = self.wait_for(label)
        if point is None:
            self.shot("missing")
            raise LookupError(f"nothing on screen matches {label!r}")
        self.tap_at(*point, wait=wait, hold=hold)

    def tap_at(self, x: int, y: int, wait: float = 1.0, hold: bool = False) -> None:
        x, y = self.x(x), self.y(y)
        shell(f"input swipe {x} {y} {x} {y} 800" if hold else f"input tap {x} {y}")
        time.sleep(wait)

    def swipe(self, x1: int, y1: int, x2: int, y2: int, ms: int = 300, wait: float = 1.0) -> None:
        shell(f"input swipe {self.x(x1)} {self.y(y1)} {self.x(x2)} {self.y(y2)} {ms}")
        time.sleep(wait)

    def key(self, code: str, wait: float = 1.0) -> None:
        shell(f"input keyevent {code}")
        time.sleep(wait)

    def back(self, wait: float = 1.0) -> None:
        self.key("KEYCODE_BACK", wait=wait)

    def rotate(self, landscape: bool) -> None:
        shell(f"settings put system accelerometer_rotation 0; settings put system user_rotation {int(landscape)}")
        time.sleep(2)

    def dark(self, enabled: bool) -> None:
        shell(f"cmd uimode night {'yes' if enabled else 'no'}")
        time.sleep(2)

    def font(self, scale: float) -> None:
        shell(f"settings put system font_scale {scale}")
        time.sleep(2)

    def locale(self, tag: str) -> None:
        """The app's own language; an empty tag follows the system's English."""
        shell(f"cmd locale set-app-locales {self.package} --user 0 --locales '{tag}'")
        time.sleep(3)

    def x(self, value) -> int:
        """A float is a fraction of the screen, an int is a pixel."""
        return round(value * self.width) if isinstance(value, float) else value

    def y(self, value) -> int:
        return round(value * self.height) if isinstance(value, float) else value

    def size(self, width: int, height: int, density: int) -> None:
        self.width, self.height = width, height
        shell(f"wm size {width}x{height}; wm density {density}")
        time.sleep(2)

    def restore(self) -> None:
        self.slow(1)
        self.rotate(False)
        self.dark(True)
        self.font(FONT)
        self.size(*SCREEN)
        shell("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton")
