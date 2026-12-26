#!/usr/bin/env python3
"""Put many screenshots on a few large images, so a whole batch is looked at in one go.

    contact_sheet.py --changed --match Light --out build/sheets
    contact_sheet.py feature/browse/src --out build/sheets

Prints each sheet with the files on it, in reading order. Needs Pillow (`pip install pillow`).
"""

from __future__ import annotations

import argparse
import subprocess
from pathlib import Path

from PIL import Image

GAP = 8
BACKGROUND = (255, 0, 255)


def changed(root: Path) -> list[Path]:
    """The images that differ from the last commit, new ones included."""
    listing = subprocess.run(
        ["git", "ls-files", "-z", "--modified", "--others", "--exclude-standard", "--", "*.png"],
        cwd=root,
        capture_output=True,
        check=True,
        text=True,
    ).stdout

    return [root / name for name in sorted(set(filter(None, listing.split("\0")))) if (root / name).exists()]


def images_in(path: Path) -> list[Path]:
    """The image itself, or every image below a folder."""
    return sorted(path.rglob("*.png")) if path.is_dir() else [path]


def sheet(paths: list[Path], columns: int, width: int) -> Image.Image:
    images = []

    for path in paths:
        with Image.open(path) as image:
            height = max(1, image.height * width // image.width)
            images.append(image.convert("RGB").resize((width, height)))

    rows = [images[start : start + columns] for start in range(0, len(images), columns)]
    heights = [max(image.height for image in row) for row in rows]
    page = Image.new("RGB", (columns * (width + GAP), sum(heights) + GAP * len(rows)), BACKGROUND)
    top = 0

    for row, height in zip(rows, heights):
        for column, image in enumerate(row):
            page.paste(image, (column * (width + GAP), top))

        top += height + GAP

    return page


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("images", nargs="*", type=Path, help="images, or folders of them")
    parser.add_argument("--changed", action="store_true", help="take the images git sees as changed")
    parser.add_argument("--root", type=Path, default=Path("."), help="the checkout --changed looks in")
    parser.add_argument("--match", default="", help="keep only the files with this in their name")
    parser.add_argument("--out", type=Path, required=True, help="folder for the sheets")
    parser.add_argument("--columns", type=int, default=7)
    parser.add_argument("--rows", type=int, default=3)
    parser.add_argument("--width", type=int, default=270, help="width of one image, in pixels")
    options = parser.parse_args()

    paths = [image for path in options.images for image in images_in(path)]
    paths += changed(options.root) if options.changed else []
    paths = [path for path in paths if options.match in path.name]

    if not paths:
        raise SystemExit("no image to show: record them first, or widen --match")

    options.out.mkdir(parents=True, exist_ok=True)
    size = options.columns * options.rows

    for number, start in enumerate(range(0, len(paths), size), start=1):
        group = paths[start : start + size]
        target = options.out / f"sheet-{number:02}.png"
        sheet(paths=group, columns=options.columns, width=options.width).save(target)
        print(target)

        for path in group:
            print(f"  {path.name}")


if __name__ == "__main__":
    main()
