#!/usr/bin/env python3
"""Turn the frames of the motion tests into GIFs, with the name of each step and the finger drawn on them.

    gif.py build/motion/frames --out build/motion
    gif.py build/motion/frames/recentes --out build/motion --frame-time 32

A frame is 32 ms of the app and shows for 40 ms, a little slower than on a phone. Needs Pillow (`pip install pillow`).
"""

from __future__ import annotations

import argparse
from functools import partial
from multiprocessing import Pool
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont

FONT = Path(__file__).parents[2] / "core/designsystem/src/main/res/font/nunito_variable.ttf"
WIDTH = 360
CAPTION_HEIGHT = 32
CAPTION_BACKGROUND = (0, 0, 0)
CAPTION_COLOR = (255, 255, 255)
FINGER_RADIUS = 14
FINGER_COLOR = (255, 255, 255, 150)
FINGER_EDGE = (0, 0, 0, 170)
PALETTE_SAMPLES = 36
COLORS = 255


def caption_font() -> ImageFont.FreeTypeFont:
    font = ImageFont.truetype(FONT, 16)
    font.set_variation_by_axes([700])

    return font


def draw_frame(folder: Path, line: str) -> Image.Image:
    """One frame at the width of the GIF, under the name of its step."""
    number, x, y, step = line.split(";", 3)
    screen = Image.open(folder / f"{int(number):04d}.png").convert("RGB")
    scale = WIDTH / screen.width
    screen = screen.resize((WIDTH, round(screen.height * scale)), Image.Resampling.LANCZOS)

    if x:
        center = (float(x) * scale, float(y) * scale)
        ImageDraw.Draw(screen, "RGBA").circle(center, FINGER_RADIUS, fill=FINGER_COLOR, outline=FINGER_EDGE, width=2)

    frame = Image.new("RGB", (WIDTH, screen.height + CAPTION_HEIGHT), CAPTION_BACKGROUND)
    frame.paste(screen, (0, CAPTION_HEIGHT))
    ImageDraw.Draw(frame).text(
        (WIDTH / 2, CAPTION_HEIGHT / 2), step, fill=CAPTION_COLOR, font=caption_font(), anchor="mm"
    )

    return frame


def palette_of(frames: list[Image.Image]) -> Image.Image:
    """The colors of the whole recording, so none of them flickers from one frame to the next."""
    samples = frames[:: max(1, len(frames) // PALETTE_SAMPLES)]
    strip = Image.new("RGB", (WIDTH * len(samples), samples[0].height))

    for index, sample in enumerate(samples):
        strip.paste(sample, (index * WIDTH, 0))

    return strip.quantize(COLORS)


def write_gif(folder: Path, out: Path, frame_time: int) -> str:
    lines = (folder / "frames.csv").read_text(encoding="utf-8").splitlines()
    frames = [draw_frame(folder, line) for line in lines]
    palette = palette_of(frames)
    kept: list[Image.Image] = []
    times: list[int] = []

    for index, frame in enumerate(frames):
        if index and ImageChops.difference(frame, frames[index - 1]).getbbox() is None:
            times[-1] += frame_time
        else:
            kept.append(frame.quantize(palette=palette, dither=Image.Dither.NONE))
            times.append(frame_time)

    path = out / f"{folder.name}.gif"
    kept[0].save(path, save_all=True, append_images=kept[1:], duration=times, loop=0)

    return f"{path}  {sum(times) / 1000:.0f} s  {path.stat().st_size / 1e6:.1f} MB"


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("frames", type=Path, help="the folder of one recording, or the one that holds them all")
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--frame-time", type=int, default=40, help="how long a frame shows, in ms")
    options = parser.parse_args()
    folders = sorted(path.parent for path in options.frames.rglob("frames.csv"))

    options.out.mkdir(parents=True, exist_ok=True)

    with Pool(4) as pool:
        for line in pool.imap(partial(write_gif, out=options.out, frame_time=options.frame_time), folders):
            print(line)


if __name__ == "__main__":
    main()
