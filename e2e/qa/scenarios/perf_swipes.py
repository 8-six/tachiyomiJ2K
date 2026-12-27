"""Swipes on rows: below the threshold it springs back, past it the action runs, and the way back."""


from fixtures import step
from seed import details, seed, tab


def swipes(device, label: str, name: str, left: bool = True, right: bool = True) -> None:
    """A short swipe, then a full one each way, each filmed and left as a still."""
    moves = [("short", 0.75, 0.66)]
    if left:
        moves.append(("left", 0.85, 0.3))
    if right:
        moves.append(("right", 0.15, 0.7))
    for kind, start, end in moves:
        point = device.find(label)
        if point is None:
            raise LookupError(f"{name}: no row for the {kind} swipe")
        device.record(f"{name}-{kind}", lambda: device.swipe(start, point[1], end, point[1], ms=400, wait=1.5),
                      seconds=4)
        device.shot(f"{name}-{kind}-after")


def run(device) -> None:
    seed(device)

    def chapters():
        details(device)
        swipes(device, "^Chapter 99", "chapter")

    def history():
        details(device)
        device.tap("^(Start reading|Continue.*|Chapter 1)$", wait=6)
        device.back(wait=3)
        tab(device, "Recents")
        device.shot("recents")
        swipes(device, "Blue Harbor", "recents", right=False)
        if device.find("^Undo$"):
            device.tap("^Undo$", wait=2)
            device.shot("recents-undone")
        swipes(device, "Blue Harbor", "recents-other", left=False)
        device.shot("recents-end")

    def header():
        tab(device, "Library")
        swipes(device, "^Default", "header", left=False)

    for name, action in (("chapters", chapters), ("history", history), ("header", header)):
        step(device, name, action)
