"""A chapter marked read by a swipe in Recents, and Undo; then the history row's swipe."""

import sys

sys.path.insert(0, "e2e/qa/frames")
sys.path.insert(0, str(__import__("pathlib").Path(__file__).parent))

import compare  # noqa: E402
from fixtures import step  # noqa: E402
from seed import details, seed, tab  # noqa: E402


def run(device) -> None:
    seed(device)

    def undo():
        details(device)
        device.shot("chapters-before")
        tab(device, "Recents")
        device.shot("recents-before")
        row = device.find("Blue Harbor")
        device.swipe(0.85, row[1], 0.3, row[1], ms=400, wait=1)
        point = device.find("^Undo$")
        print(f"# undo button: {point}", flush=True)
        device.shot("marked")
        device.tap_at(*point, wait=3)
        device.shot("after-undo")
        tab(device, "Recents")
        device.shot("after-undo-reopened")
        details(device)
        device.swipe(0.5, 0.75, 0.5, 0.2, ms=150, wait=1)
        for _ in range(8):
            device.swipe(0.5, 0.8, 0.5, 0.15, ms=100, wait=0.5)
        device.shot("chapters-end")

    def history():
        details(device)
        device.tap("^(Start reading|Continue.*|Chapter [0-9]+)$", wait=8)
        device.swipe(0.15, 0.5, 0.85, 0.5, ms=200, wait=5)
        device.back(wait=4)
        tab(device, "Recents")
        device.tap("^History$", wait=3)
        device.shot("history")
        row = device.find("Blue Harbor")
        device.swipe(0.85, row[1], 0.3, row[1], ms=400, wait=1)
        device.shot("history-swiped")
        point = device.find("^Undo$")
        print(f"# history undo button: {point}", flush=True)
        if point:
            device.tap_at(*point, wait=3)
            device.shot("history-undone")

    for name, action in (("undo", undo), ("history", history)):
        step(device, name, action)
