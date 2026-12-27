"""Extensions from a public store: add, search, install, trust, open, uninstall.

Pages of a real source are other people's work and the captures are public, so nothing shown by the source
itself is captured: only the app's own screens, and a text note of what the source screen answered.
"""

import re
import time

from bridge import shell
from fixtures import step, type_text

STORE = "https://github.com/keiyoushi/extensions/raw/repo/index.pb"
NAME = "MangaDex"


def open_extensions(device, wait):
    """Taps the top Extensions tab. Repositories carries a chip also named Extensions below it."""
    end = time.time() + wait
    while True:
        matches = []
        for node in device.nodes():
            values = node.get("text") or "", node.get("content-desc") or ""
            if "Extensions" in values:
                left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
                matches.append((top, left, right, bottom))
        if matches:
            top, left, right, bottom = min(matches)
            device.tap_at((left + right) // 2, (top + bottom) // 2, wait=wait)
            return
        if time.time() > end:
            device.shot("missing")
            raise LookupError("no Extensions tab on screen")
        time.sleep(0.5)


def stores(device):
    """Keiyoushi is built in, so this only looks at the list and at what a repeated URL answers."""
    device.tap("Browse", wait=2)
    device.tap("Repositories", wait=15)
    device.shot("stores")
    device.tap("Add store", wait=2)
    type_text(STORE)
    device.key("KEYCODE_BACK", wait=2)
    device.tap("^Save$", wait=3)


def search(device):
    device.tap("Browse", wait=2)
    open_extensions(device, wait=10)
    device.tap("Search extensions", wait=2)
    type_text(NAME)
    device.key("KEYCODE_BACK", wait=3)


def install(device):
    shell(f"appops set {device.package} REQUEST_INSTALL_PACKAGES allow")
    device.motion("install", lambda: device.tap("^Install$", wait=0), seconds=10)
    device.shot("system-install")
    for label in ("^Install$", "^Continue$"):
        if device.find(label):
            device.tap(label, wait=10)


def headings(device):
    """Where the app's own section headings are, never the source's text."""
    found = []
    for node in device.nodes():
        text = node.get("text") or ""
        if re.fullmatch(r"Suggestions|Related|\d+ chapters?", text):
            found.append(f"heading {text!r} at {node.get('bounds')}")
    return found or ["no heading on screen"]


def browse_source(device):
    """Opens the source and reads from it. Publishes counts and times only: never a capture or a UI dump.

    A failed tap saves a capture, so `private` turns captures off while the source is on screen.
    """
    facts = []

    def texts():
        return [n.get("text") for n in device.nodes() if n.get("text")]

    try:
        restart(device)
        device.tap("Browse", wait=3)
        device.private = True
        point = device.find(NAME)
        if point is None:
            raise LookupError("the source is not listed in Browse")
        start = time.time()
        device.tap_at(*point, wait=0)
        while len(texts()) < 4 and time.time() - start < 60:
            time.sleep(2)
        time.sleep(5)
        words = texts()
        facts.append(f"list: {len(words)} texts after {time.time() - start:.0f}s")
        facts.append(f"error words: {sum(any(k in w for k in ('HTTP', 'rror', 'Retry', 'No results', 'Cloudflare')) for w in words)}")
        # A search inside the source: where the clear button sits against the field, without the query.
        device.tap("^Search", wait=3)
        type_text("one")
        device.key("KEYCODE_ENTER", wait=20)
        nodes = device.nodes()
        field = [n.get("bounds") for n in nodes if n.get("class") == "android.widget.EditText"]
        clear = [n.get("bounds") for n in nodes if n.get("content-desc") == "Clear search"]
        facts.append(f"search field {field} clear button {clear}")
        facts.append(f"search results: {len(texts())} texts")
        # The first cover of the grid.
        device.tap_at(0.174, 0.281, wait=25)
        facts.extend(headings(device))
        for _ in range(2):
            device.swipe(0.500, 0.812, 0.500, 0.312, wait=3)
            facts.extend(headings(device))
        start_reading = device.find("^(Start reading|Continue.*)$")
        facts.append(f"read button: {start_reading is not None}")
        if start_reading:
            device.tap_at(*start_reading, wait=25)
            facts.append(f"reader: {len(texts())} texts on screen after 25s")
    except Exception as error:  # Only the kind of failure: its message may quote the source.
        facts.append(f"stopped: {type(error).__name__}")
        (device.out / "error-browse-source.txt").write_text(type(error).__name__)
    (device.out / "source-facts.txt").write_text("\n".join(facts) + "\n")
    shell(f"am force-stop {device.package}")
    device.private = False


def restart(device):
    """Back to the tab bar: a relaunch alone keeps the screen that was open."""
    shell(f"am force-stop {device.package}")
    device.launch()


def keep_lists_private(device):
    """The store's list names adult sites, so a screen with more than the one searched extension is not saved."""
    shot, tree = device.shot, device.tree

    def is_open_list():
        return sum("18+" in (n.get("text") or "") for n in device.nodes()) > 1

    device.shot = lambda name: None if is_open_list() else shot(name)
    device.tree = lambda name: None if is_open_list() else tree(name)


def run(device):
    keep_lists_private(device)
    device.reset()
    device.launch()
    step(device, "store-duplicate", lambda: stores(device))
    device.back()
    device.launch()
    step(device, "search-results", lambda: search(device))
    step(device, "installed", lambda: install(device))
    # A store's own extensions arrive trusted; only an unknown signature asks.
    if device.find("^Trust$"):
        step(device, "trust", lambda: device.tap("^Trust$", wait=3))
        step(device, "trust-confirmed", lambda: device.tap("^Trust$", wait=5))

    browse_source(device)

    def details():
        restart(device)
        device.tap("Browse", wait=2)
        open_extensions(device, wait=5)
        # Without the extension list, the name would hit the source's row in Browse and open the source.
        if device.find("Search extensions") is None:
            raise LookupError("the extension list did not open")
        device.tap(NAME, wait=3)
        if device.find("^Uninstall$") is None:
            shell(f"am force-stop {device.package}")
            raise LookupError("the extension details did not open")

    step(device, "extension-details", details)
    step(device, "uninstall-dialog", lambda: device.tap("^Uninstall$", wait=2))

    def confirm():
        def installed():
            return "mangadex" in shell("pm list packages eu.kanade.tachiyomi.extension")

        before = installed()
        device.tap("^Uninstall$", wait=5)
        device.shot("system-uninstall")
        asked = device.find("^OK$") is not None
        if asked:
            device.tap("^OK$", wait=8)
        after = installed()
        facts = f"installed before: {before}\nsystem asked: {asked}\ninstalled after: {after}\n"
        (device.out / "uninstall-facts.txt").write_text(facts)
        if not before or after:
            raise AssertionError("the extension was not uninstalled")

    step(device, "uninstalled", confirm)
