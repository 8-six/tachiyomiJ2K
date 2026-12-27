"""Vertical offset of each frame of a recording against its last frame, from the row profile of the page.

python3 jumps.py <film>
"""

import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image

REACH = 150


def profile(path: Path) -> np.ndarray:
    """The horizontal edges of text and shapes, per row."""
    pixels = np.asarray(Image.open(path).convert("L"), dtype=float)
    return np.abs(np.diff(pixels, axis=1)).sum(axis=1)


def main(video: str) -> None:
    times = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "frame=pts_time",
                            "-of", "csv=p=0", video], capture_output=True, text=True, check=True).stdout.split()
    with tempfile.TemporaryDirectory() as folder:
        subprocess.run(["ffmpeg", "-v", "error", "-i", video, "-fps_mode", "passthrough", f"{folder}/%05d.png"], check=True)
        profiles = [profile(path) for path in sorted(Path(folder).glob("*.png"))]
    last = profiles[-1]
    # The bars at the top and the bottom stay where they are, so they are left out.
    top, bottom = max(REACH, len(last) // 8), min(len(last) - REACH, len(last) * 7 // 10)
    if bottom <= top:
        sys.exit("the film is too small to compare")
    for i, rows in enumerate(profiles):
        best = (-2.0, 0)
        for offset in range(-REACH, REACH + 1):
            a, b = rows[top + offset:bottom + offset], last[top:bottom]
            if a.std() > 0 and b.std() > 0:
                best = max(best, (float(np.corrcoef(a, b)[0, 1]), offset))
        print(f"{i + 1:3d} {float(times[i].strip(',')):6.2f}s offset {best[1]:+4d} px  match {best[0]:.2f}")


if len(sys.argv) != 2:
    sys.exit(__doc__)
main(sys.argv[1])
