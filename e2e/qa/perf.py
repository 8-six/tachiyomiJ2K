"""Frame figures of one action, read from the system.

The emulator draws in software, so the figures compare builds and screens with each other. They are not a phone's.
"""

import re
import time

from bridge import shell

# A longer pause than this between two frames is the screen at rest, not a slow frame.
REST_NS = 250_000_000


def summary_number(text: str, pattern: str) -> str:
    match = re.search(pattern, text)
    return match.group(1) if match else ""


def fps_of(stats: str) -> str:
    """Frames per second while something moved, from the last 120 frames of each window."""
    active, count = 0, 0
    for block in re.findall(r"---PROFILEDATA---\s*(.*?)---PROFILEDATA---", stats, re.S):
        lines = block.strip().splitlines()
        if not lines:
            continue
        names = lines[0].rstrip(",").split(",")
        rows = [dict(zip(names, line.split(","))) for line in lines[1:]]
        done = sorted(int(row["FrameCompleted"]) for row in rows if row.get("Flags") == "0" and row.get("FrameCompleted"))
        gaps = [b - a for a, b in zip(done, done[1:]) if 0 < b - a < REST_NS]
        active += sum(gaps)
        count += len(gaps)
    return f"{count * 1e9 / active:.1f}" if active else ""


def measure(package: str, action) -> dict[str, str]:
    shell(f"dumpsys gfxinfo {package} reset")
    action()
    time.sleep(0.5)
    stats = shell(f"dumpsys gfxinfo {package} framestats")

    return {
        "frames": summary_number(stats, r"Total frames rendered: (\d+)"),
        "fps": fps_of(stats),
        "janky_percent": summary_number(stats, r"Janky frames: \d+ \(([\d.]+)%\)"),
        "p50_ms": summary_number(stats, r"50th percentile: (\d+)ms"),
        "p90_ms": summary_number(stats, r"90th percentile: (\d+)ms"),
        "p95_ms": summary_number(stats, r"95th percentile: (\d+)ms"),
        "p99_ms": summary_number(stats, r"99th percentile: (\d+)ms"),
    }
