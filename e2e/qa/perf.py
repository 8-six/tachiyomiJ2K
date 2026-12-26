"""Frame, start, memory and CPU figures of one action, read from the system.

The emulator draws in software, so the figures compare builds and screens with each other. They are not a phone's.
"""

import re
import time

from bridge import shell

COLUMNS = (
    "scenario", "what", "frames", "fps", "janky_percent", "p50_ms", "p90_ms", "p95_ms", "p99_ms",
    "slow_ui_thread", "slow_draw", "memory_mb", "cpu_s", "start_ms",
)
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


def cpu_seconds(package: str) -> float:
    pid = shell(f"pidof {package}").split()
    if not pid:
        return 0.0
    # utime and stime follow the command name, which may hold spaces.
    fields = shell(f"cat /proc/{pid[0]}/stat").rsplit(")", 1)[1].split()
    return (int(fields[11]) + int(fields[12])) / 100


def memory_mb(package: str) -> str:
    total = summary_number(shell(f"dumpsys meminfo {package}"), r"TOTAL PSS:\s+(\d+)")
    return f"{int(total) / 1024:.0f}" if total else ""


def measure(package: str, action) -> dict[str, str]:
    shell(f"dumpsys gfxinfo {package} reset")
    before = cpu_seconds(package)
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
        "slow_ui_thread": summary_number(stats, r"Number Slow UI thread: (\d+)"),
        "slow_draw": summary_number(stats, r"Number Slow issue draw commands: (\d+)"),
        "memory_mb": memory_mb(package),
        "cpu_s": f"{cpu_seconds(package) - before:.1f}",
    }


def cold_start_ms(package: str, activity: str, times: int = 5) -> str:
    """The median of several cold starts, up to the first frame."""
    results = []
    for _ in range(times):
        shell(f"am force-stop {package}")
        time.sleep(1)
        results.append(int(summary_number(shell(f"am start -W -n {activity}"), r"TotalTime: (\d+)") or 0))
        time.sleep(1)
    return str(sorted(results)[len(results) // 2])
