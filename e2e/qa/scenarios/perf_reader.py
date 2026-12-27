"""The way out of the reader, its colours, history and an empty search, with local series."""

import time

from bridge import shell
from device import NAVIGATION
from fixtures import step, type_text
from seed import details, read_button, seed, tab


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
            if any("ould not refresh" in (n.get("text") or "") for n in device.nodes()):
                print(f"# notice at {at:.1f}s", flush=True)
                return
        raise AssertionError("no notice that the refresh failed")

    step(device, "refresh-error", refresh_error)
