"""Turns each recording into a sheet of its frames and marks what looks wrong in the motion.

The marks are candidates for a person to look at, not verdicts: content that loads late also changes the screen.
"""

import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

FPS = 30
WIDTH, HEIGHT = 180, 400
# The clock and icons of the status bar change on their own.
STATUS_BAR = 20
STILL = 0.35
CUT = 12.0
MAX_CELLS = 48
COLUMNS = 8


def frames_of(video: Path) -> np.ndarray:
    raw = subprocess.run(
        ["ffmpeg", "-v", "error", "-i", str(video), "-vf", f"fps={FPS},scale={WIDTH}:{HEIGHT}",
         "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
        check=True, capture_output=True,
    ).stdout
    return np.frombuffer(raw, dtype=np.uint8).reshape(-1, HEIGHT, WIDTH, 3)


def findings_of(frames: np.ndarray) -> dict[int, str]:
    """Maps a frame number to what is suspicious there."""
    body = frames[:, STATUS_BAR:].astype(np.int16)
    spread = body.std(axis=(1, 2, 3))
    found: dict[int, str] = {}

    def change(a: int, b: int) -> float:
        return float(np.abs(body[a] - body[b]).mean())

    steps = [0.0] + [change(i - 1, i) for i in range(1, len(body))]

    for i in range(1, len(body) - 1):
        before, after = spread[:i].max(), spread[i + 1 :].max()
        if spread[i] < 2 and before > 8 and after > 8:
            found[i] = "blank"
            continue
        if steps[i] < CUT:
            continue
        # The screen changes and is back as it was within 5 frames.
        ahead = range(i + 1, min(i + 6, len(body)))
        if any(change(i - 1, j) < steps[i] * 0.2 for j in ahead):
            found[i] = "flash"
            continue
        around = steps[max(1, i - 6) : i] + steps[i + 1 : i + 7]
        if all(step < STILL for step in around):
            found[i] = "cut: changes in one frame, nothing moves around it"

    return found


def sheet(frames: np.ndarray, found: dict[int, str], out: Path) -> None:
    moving = [0] + [
        i for i in range(1, len(frames))
        if i in found or np.abs(frames[i].astype(np.int16) - frames[i - 1]).mean() > STILL
    ]
    if len(moving) > MAX_CELLS:
        kept = {moving[int(k)] for k in np.linspace(0, len(moving) - 1, MAX_CELLS)}
        moving = sorted(kept | set(found))

    rows = -(-len(moving) // COLUMNS)
    page = Image.new("RGB", (COLUMNS * (WIDTH + 6), rows * (HEIGHT + 20)), "white")
    draw = ImageDraw.Draw(page)

    for cell, i in enumerate(moving):
        x, y = cell % COLUMNS * (WIDTH + 6), cell // COLUMNS * (HEIGHT + 20)
        mark = found.get(i, "").split(":")[0]
        page.paste(Image.fromarray(frames[i]), (x + 3, y + 17))
        draw.text((x + 4, y + 3), f"{i * 1000 // FPS} ms {mark}", fill="red" if mark else "black")
        if mark:
            draw.rectangle((x, y + 14, x + WIDTH + 5, y + HEIGHT + 19), outline="red", width=3)

    page.save(out)


def main() -> None:
    root = Path(sys.argv[1])
    lines = []

    for video in sorted(root.rglob("*.mp4")):
        name = video.relative_to(root)
        try:
            frames = frames_of(video)
        except (subprocess.CalledProcessError, ValueError) as error:
            lines.append(f"{name}\t-\tunreadable: {error}")
            continue
        if len(frames) < 2:
            lines.append(f"{name}\t-\tno motion recorded")
            continue
        found = findings_of(frames)
        sheet(frames, found, video.with_suffix(".frames.png"))
        lines += [f"{name}\t{i * 1000 // FPS} ms\t{what}" for i, what in found.items()] or [f"{name}\t-\tnothing marked"]

    (root / "motion.tsv").write_text("\n".join(lines) + "\n")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
