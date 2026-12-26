"""Synthetic series for the app's own local folder. Standard library only; nothing real goes in."""

import json
import struct
import tarfile
import tempfile
import time
import traceback
import zipfile
import zlib
from pathlib import Path

from bridge import adb, shell

COLORS = ((40, 90, 160), (150, 60, 60), (50, 130, 70), (110, 60, 140), (120, 110, 40), (30, 120, 120))
TITLES = (
    "Blue Harbor",
    "The Extremely Long Title of a Series About Someone Who Reads All Night",
    "Paper Kites",
    "Iron Garden",
    "Quiet Sea",
    "Night Market",
)


NOVEL = "The Lantern Road"


def png(width: int, height: int, color: tuple, bars: int) -> bytes:
    """A flat page with `bars` white stripes, so that two pages can be told apart in a capture."""
    plain = b"\0" + bytes(color) * width
    white = b"\0" + b"\xff" * 3 * width
    period = height // (bars + 1)
    rows = b"".join(white if y % period < 12 and y >= period else plain for y in range(height))

    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    header = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


def build(root: Path) -> None:
    for index, (title, color) in enumerate(zip(TITLES, COLORS)):
        folder = root / title
        folder.mkdir(parents=True)
        (folder / "cover.png").write_bytes(png(600, 900, color, index + 1))
        for chapter in range(1, (20 if index == 0 else 3) + 1):
            with zipfile.ZipFile(folder / f"Chapter {chapter}.cbz", "w") as archive:
                for page in range(1, 6):
                    archive.writestr(f"{page:03}.png", png(900, 1350, color, page))
    details = {
        "title": TITLES[0],
        "author": "Test Author",
        "artist": "Test Artist",
        "description": "A synthetic series used to test the app. " * 8,
        "genre": ["Drama", "School", "Art", "Seinen", "Slice of life", "Adventure", "Mystery"],
        "status": "1",
    }
    (root / TITLES[0] / "details.json").write_text(json.dumps(details))
    # A second series type, so that the library offers the type filter.
    (root / TITLES[3] / "details.json").write_text(json.dumps({"title": TITLES[3], "genre": ["Manhwa"]}))
    novel(root / NOVEL)


def novel(folder: Path) -> None:
    """A small EPUB, so that the novel reader has something to search and a table of contents."""
    folder.mkdir(parents=True)
    xhtml = '<html xmlns="http://www.w3.org/1999/xhtml">'
    numbers = range(1, 5)
    with zipfile.ZipFile(folder / "Volume 1.epub", "w") as book:
        book.writestr("mimetype", "application/epub+zip")
        book.writestr(
            "META-INF/container.xml",
            '<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles>'
            '<rootfile full-path="c.opf" media-type="application/oebps-package+xml"/></rootfiles></container>',
        )
        items = "".join(f'<item id="c{i}" href="c{i}.xhtml" media-type="application/xhtml+xml"/>' for i in numbers)
        spine = "".join(f'<itemref idref="c{i}"/>' for i in numbers)
        book.writestr(
            "c.opf",
            '<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">'
            '<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="id">qa</dc:identifier>'
            f"<dc:title>{NOVEL}</dc:title><dc:language>en</dc:language></metadata><manifest>"
            '<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>'
            f"{items}</manifest><spine>{spine}</spine></package>",
        )
        links = "".join(f'<li><a href="c{i}.xhtml">Part {i} of the road</a></li>' for i in numbers)
        book.writestr(
            "nav.xhtml",
            '<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">'
            f'<body><nav epub:type="toc"><ol>{links}</ol></nav></body></html>',
        )
        for i in numbers:
            text = "".join(
                f"<p>Paragraph {j}. The rain kept falling on the old road while the travellers talked about the "
                "city and its lanterns, which nobody had lit for years.</p>"
                for j in range(1, 30)
            )
            book.writestr(f"c{i}.xhtml", f"{xhtml}<body><h1>Part {i} of the road</h1>{text}</body></html>")


def push(package: str) -> None:
    """Puts the series in the app's private local folder, which needs no permission. Debug builds only."""
    with tempfile.TemporaryDirectory() as temp:
        root = Path(temp) / "local"
        build(root)
        with tarfile.open(Path(temp) / "qa.tar", "w") as archive:
            archive.add(root, arcname="local")
        adb("push", f"{temp}/qa.tar", "/data/local/tmp/qa.tar", timeout=180)
    # The shell reads the file and the app's own user unpacks it, as neither can reach the other's folder.
    shell(f"cat /data/local/tmp/qa.tar | run-as {package} sh -c 'mkdir -p files && tar -xf - -C files'", timeout=180)


def clean_start(device) -> None:
    """A fresh install with the series in place and no notification prompt in the way of the script."""
    device.reset()
    shell(f"pm grant {device.package} android.permission.POST_NOTIFICATIONS")
    device.launch()
    push(device.package)
    device.launch()


def step(device, name, action, capture=True):
    """Runs one step; a failed one is noted and the next ones still capture something."""
    start = time.time()
    try:
        action()
    except Exception:
        (device.out / f"error-{name}.txt").write_text(traceback.format_exc())
        capture = True
    if capture:
        device.shot(name)
        device.tree(name)
    print(f"# step {name}: {time.time() - start:.0f}s", flush=True)


def type_text(text: str) -> None:
    shell(f"input text '{text.replace(' ', '%s')}'")
