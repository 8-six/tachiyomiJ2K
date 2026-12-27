"""Behaviour checks with synthetic series: automatic backup, the last category, the tabs, odd books."""

import tempfile
import time
import zipfile
from pathlib import Path

import fixtures
from bridge import adb, shell
from fixtures import step
from seed import seed, tab

BOOKS = "Accent Shelf"
# More than the 6 hours of the shortest backup period, in seconds.
HOURS_7 = 25200


def words(device) -> list:
    return [n.get("text") or n.get("content-desc") for n in device.nodes() if n.get("text") or n.get("content-desc")]


def say(device, tag: str, count: int = 24) -> None:
    print(f"# {tag}: {words(device)[:count]}", flush=True)


def check_alive(device) -> None:
    if not shell(f"pidof {device.package} || true"):
        raise AssertionError("the app closed")


def epub(path: Path, pages: list, cover: bytes) -> None:
    """The chapter takes its name from the book's title, so each volume has its own."""
    with zipfile.ZipFile(path, "w") as book:
        book.writestr("mimetype", "application/epub+zip")
        book.writestr("META-INF/container.xml",
                      '<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles>'
                      '<rootfile full-path="c.opf" media-type="application/oebps-package+xml"/></rootfiles></container>')
        items = "".join(f'<item id="c{i}" href="c{i}.xhtml" media-type="application/xhtml+xml"/>'
                        for i in range(len(pages)))
        spine = "".join(f'<itemref idref="c{i}"/>' for i in range(len(pages)))
        book.writestr("c.opf",
                      '<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">'
                      '<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="id">qa</dc:identifier>'
                      f"<dc:title>{path.stem}</dc:title><dc:language>pt</dc:language></metadata><manifest>"
                      f'{items}<item id="img" href="i.png" media-type="image/png"/></manifest>'
                      f"<spine>{spine}</spine></package>")
        book.writestr("i.png", cover)
        for i, page in enumerate(pages):
            book.writestr(f"c{i}.xhtml", page)


def books(device) -> None:
    """An EPUB whose first page is only a picture, one in Latin-1, and a CBZ with a torn page."""
    with tempfile.TemporaryDirectory() as temp:
        root = Path(temp) / BOOKS
        root.mkdir()
        cover = fixtures.png(600, 900, (150, 60, 60), 3)
        html = '<html xmlns="http://www.w3.org/1999/xhtml"><body>{}</body></html>'
        epub(root / "Volume 1.epub", [html.format('<img src="i.png"/>'), html.format("<p>Second page.</p>")], cover)
        text = '<?xml version="1.0" encoding="ISO-8859-1"?>' + html.format(
            "<h1>Ação e coração</h1>" + "<p>Às três, João não viu a maçã.</p>" * 8)
        epub(root / "Volume 2.epub", [text.encode("latin-1")], cover)
        torn = Path(temp) / "Torn Pages"
        torn.mkdir()
        page = fixtures.png(900, 1350, (50, 130, 70), 2)
        with zipfile.ZipFile(torn / "Chapter 1.cbz", "w") as archive:
            archive.writestr("001.png", page[: len(page) // 3])
            archive.writestr("002.png", page)
        folder = f"/data/data/{device.package}/files/local"
        for source in (root, torn):
            shell(f"mkdir -p '{folder}/{source.name}'")
            for file in source.iterdir():
                adb("push", str(file), "/data/local/tmp/qa-file", timeout=60)
                shell(f"cp /data/local/tmp/qa-file '{folder}/{source.name}/{file.name}'")
        owner, label = shell(f"stat -c '%u %C' /data/data/{device.package}").split()
        shell(f"chown -R {owner}:{owner} '{folder}' && chcon -R {label} '{folder}'")


def settings(device, *pages: str) -> None:
    tab(device, "Library")
    device.tap("More options")
    device.tap("^Settings$")
    for page in pages:
        device.tap(page)


def local(device, title: str) -> None:
    tab(device, "Browse")
    device.tap("Local source", wait=5)
    for _ in range(6):
        if device.find(f"^{title}($|,)"):
            break
        device.swipe(0.5, 0.75, 0.5, 0.3, wait=1)
    device.tap(f"^{title}($|,)", wait=3)


def run(device) -> None:
    seed(device)
    books(device)

    def epubs():
        for volume in ("1", "2"):
            local(device, BOOKS)
            say(device, f"volume {volume} details", 16)
            device.tap(f"^Volume {volume}$", wait=5)
            device.tap_at(device.x(0.5), device.y(0.5), wait=2)
            device.shot(f"epub-{volume}")
            say(device, f"volume {volume} reader", 8)
            check_alive(device)
            shown = " ".join(words(device))
            if "no readable content" in shown:
                raise AssertionError(f"volume {volume} opened empty")
            if "Ã" in shown:
                raise AssertionError(f"volume {volume} was read in the wrong encoding")

    step(device, "epub", epubs)

    def torn():
        local(device, "Torn Pages")
        device.tap("^Chapter 1$", wait=5)
        device.shot("torn-page")
        # The first touch only dismisses the tap zones.
        for _ in range(2):
            device.tap_at(device.x(0.5), device.y(0.5), wait=2, hold=True)
            if device.find("^Save"):
                break
        say(device, "torn menu")
        device.tap("^Save", wait=1)
        saved = device.wait_for("Picture saved", timeout=5)
        device.shot("torn-save")
        check_alive(device)
        if saved is None:
            raise AssertionError("no notice that the picture was saved")

    step(device, "torn", torn)

    def retap():
        tab(device, "Library")
        for turn in (1, 2, 3):
            device.tap_at(*device.bar_item("Library"), wait=2)
            device.shot(f"retap-{turn}")
            say(device, f"retap {turn}", 40)
        check_alive(device)

    step(device, "retap", retap)

    def backup():
        settings(device, "^Backup$", "^Backup frequency")
        device.tap("Every 6 hours", wait=2)
        say(device, "backup page", 30)
        find = f"find /data/media/0 /data/data/{device.package} -name '*.tachibk' 2>/dev/null || true"
        before = set(shell(find).splitlines())
        shell("settings put global auto_time 0")
        moved = 0
        try:
            for turn in range(1, 5):
                shell(f"date @$(($(date +%s) + {HOURS_7})) >/dev/null")
                moved += HOURS_7
                jobs = shell(f"dumpsys jobscheduler | grep -E 'JOB .*{device.package}' | grep -oE '/[0-9]+:' "
                             "| tr -dc '0-9\\n' || true")
                for job in sorted(set(jobs.split())):
                    shell(f"cmd jobscheduler run -f -n androidx.work.systemjobscheduler {device.package} {job} || true")
                time.sleep(15)
                made = set(shell(find).splitlines()) - before
                print(f"# turn {turn}, jobs {jobs.split()}: {sorted(made)}", flush=True)
                if made:
                    return
        finally:
            # A phone without a network would otherwise stay in the future.
            shell(f"date @$(($(date +%s) - {moved})) >/dev/null; settings put global auto_time 1")
        log = shell("logcat -d | grep -iE 'BackupWorker|BackupSched|AutomaticBackup' | tail -15 || true")
        raise AssertionError(f"no automatic backup was written\n{log}")

    step(device, "backup", backup)
