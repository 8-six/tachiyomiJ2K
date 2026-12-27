"""A chapter marked read by a swipe in Recents, and Undo; then the history row's swipe."""


from fixtures import step
from seed import details, seed, tab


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
        device.shot("marked")
        if point is None:
            raise LookupError("no Undo after the swipe")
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
        if point is None:
            raise LookupError("no Undo after the swipe")
        device.tap_at(*point, wait=3)
        device.shot("history-undone")
        if device.find("Blue Harbor") is None:
            raise AssertionError("Undo did not bring the row back")

    for name, action in (("undo", undo), ("history", history)):
        step(device, name, action)
