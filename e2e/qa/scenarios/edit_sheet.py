"""The Edit details sheet from open to save: tag menu, keyboard, discard question, dark, and a novel."""

from bridge import shell
from fixtures import NOVEL, TITLES, clean_start, step, type_text


def restart(device):
    shell(f"am force-stop {device.package}")
    device.launch()


def add(device, title):
    restart(device)
    device.tap("Browse", wait=3)
    device.tap("Local source", wait=5)
    device.tap(title[:12], wait=4)
    device.tap("Add to library", wait=3)


def open_edit(device, title):
    restart(device)
    device.tap("^Novels$" if title == NOVEL else "^Library$", wait=3)
    device.tap(title[:12], wait=4)
    device.tap("More options", wait=2)
    device.tap("^Edit$", wait=4)


def run(device):
    clean_start(device)
    device.dark(False)
    add(device, TITLES[0])
    add(device, NOVEL)

    def film_open():
        restart(device)
        device.tap("^Library$", wait=3)
        device.tap(TITLES[0], wait=4)
        device.tap("More options", wait=2)
        device.motion("edit-open", lambda: device.tap("^Edit$", wait=0))

    step(device, "edit-open", film_open)
    step(device, "tag-menu", lambda: device.motion("tag-menu", lambda: device.tap("^Drama$", wait=0)))
    device.back()
    step(device, "keyboard-tag", lambda: device.motion("keyboard-tag", lambda: device.tap("Add tag", wait=0)))
    step(device, "tag-typed", lambda: (type_text("Harbor"), device.key("KEYCODE_ENTER", wait=2)))
    device.back()
    step(device, "discard", lambda: device.motion("discard", device.back))
    step(device, "kept", lambda: device.tap("Keep editing"))

    def save():
        open_edit(device, TITLES[0])
        device.tap("^Blue Harbor$", wait=2)
        device.key("KEYCODE_MOVE_END")
        type_text(" Saved")
        device.shot("title-typed")
        device.back()
        device.motion("save", lambda: device.tap("^Save$", wait=0))

    step(device, "saved", save)

    def dark():
        device.dark(True)
        open_edit(device, "Blue Harbor")

    step(device, "edit-dark", dark)
    step(device, "edit-dark-keyboard", lambda: device.tap("Add tag", wait=3))
    device.dark(False)
    step(device, "edit-novel", lambda: open_edit(device, NOVEL))
