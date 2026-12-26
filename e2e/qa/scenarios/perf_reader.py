"""The way out of the reader, its colours, history and an empty search, with local series."""

import re
import sys
import time

sys.path.insert(0, "e2e/qa/frames")
sys.path.insert(0, str(__import__("pathlib").Path(__file__).parent))

from bridge import shell  # noqa: E402
from fixtures import step, type_text  # noqa: E402
from seed import details, seed, tab  # noqa: E402

NAVIGATION = "cmd overlay enable-exclusive --category com.android.internal.systemui.navbar."


def read_button(device) -> tuple[int, int]:
    """The floating button of Details: a chapter row can carry the same words, on the left."""
    device.wait_for(r"Read chapter [0-9]+|Start reading|^Continue")
    for node in device.nodes():
        label = node.get("text") or node.get("content-desc") or ""
        if re.fullmatch(r"Read chapter [0-9]+|Start reading|Continue.*|Chapter [0-9]+", label):
            left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
            if left > device.width * 0.55 and top > device.height * 0.7:
                return (left + right) // 2, (top + bottom) // 2
    raise LookupError("no read button on Details")


def open_reader(device) -> None:
    device.tap_at(*read_button(device), wait=0)
    device.wait_for(r"^[0-9]+ / [0-9]+$")


def run(device) -> None:
    seed(device)

    def search():
        tab(device, "Library")
        device.tap("^Search|Search title", wait=2)
        type_text("zzz")
        device.key("KEYCODE_BACK", wait=3)

    step(device, "empty-search", search)

    def reader():
        details(device)
        point = read_button(device)
        device.record("reader-open", lambda: device.tap_at(*point, wait=0), seconds=10)
        time.sleep(3)
        device.swipe(0.15, 0.5, 0.85, 0.5, ms=200, wait=3)
        device.record("reader-exit", lambda: device.back(wait=0), seconds=5)

    step(device, "reader", reader)

    def transition():
        details(device)
        open_reader(device)
        for _ in range(8):
            if device.find("^Next chapter$"):
                break
            device.swipe(0.15, 0.5, 0.85, 0.5, ms=200, wait=2)
        point = device.find("^Next chapter$")
        if point is None:
            raise LookupError("no transition page")
        device.record("transition", lambda: device.tap_at(*point, wait=0), seconds=8)

    step(device, "transition", transition)

    def gestures():
        shell(NAVIGATION + "gestural")
        time.sleep(3)
        details(device)
        open_reader(device)
        device.record("reader-exit-gestures", lambda: device.back(wait=0), seconds=5)

    step(device, "gestures", gestures)
    shell(NAVIGATION + "threebutton")

    def recents():
        tab(device, "Recents")
        device.shot("recents")
        device.tap("^History$")

    step(device, "history", recents)

    def exit_to_recents(name: str):
        def act():
            tab(device, "Recents")
            device.tap("^History$")
            device.tap("^Chapter [0-9]+$", wait=0)
            device.wait_for(r"^[0-9]+ / [0-9]+$")
            device.shot(f"{name}-reader")
            device.record(name, lambda: device.back(wait=0), seconds=5)

        return act

    step(device, "exit-recents", exit_to_recents("reader-exit-recents"))
    shell(NAVIGATION + "gestural")
    time.sleep(3)
    step(device, "exit-recents-gestures", exit_to_recents("reader-exit-recents-gestures"))
    shell(NAVIGATION + "threebutton")

    def statistics():
        tab(device, "Library")
        device.tap("More options")
        device.tap("^Statistics")
        device.wait_for("Read duration")

    step(device, "statistics", statistics)

    def refresh_error():
        details(device)
        # The series leaves the disk, so that reading it again from its source fails.
        shell(f"rm -rf '/data/data/{device.package}/files/local/Blue Harbor'")
        device.swipe(0.5, 0.3, 0.5, 0.8, ms=300, wait=0)
        start = time.time()
        while time.time() - start < 10:
            at = time.time() - start
            words = [n.get("text") or "" for n in device.nodes()]
            print(f"# notice at {at:.1f}s: {[w for w in words if 'ould not' in w]}", flush=True)
            time.sleep(0.5)

    step(device, "refresh-error", refresh_error)
