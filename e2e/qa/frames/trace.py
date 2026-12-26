"""Where a library scroll of the published Tachi nightly spends its frames, and what a cover tile costs.

Seeds the same series as compare.py, records a system trace per variant and prints the slices of the main
thread and the RenderThread. One emulator: compare the variants with each other, not with a phone.
"""

import collections
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, "e2e/qa")
sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
import perf  # noqa: E402
from bridge import adb, shell  # noqa: E402
from device import Device  # noqa: E402
from perfetto.trace_processor import TraceProcessor  # noqa: E402

TRACE = "/data/misc/perfetto-traces/scroll.pftrace"
THREADS = "(t.tid = p.pid or t.name = 'RenderThread')"


def record(device, out: Path) -> None:
    shell(f"perfetto --background -o {TRACE} -t 14s -b 64mb -a {device.package} sched gfx view input wm am dalvik binder_driver")
    time.sleep(1)
    compare.scroll(device, 6)
    time.sleep(8)
    adb("pull", TRACE, str(out), timeout=120)


def report(label: str, trace: Path, package: str) -> None:
    query = TraceProcessor(trace=str(trace)).query
    base = f"""from slice s join thread_track tt on s.track_id = tt.id join thread t using (utid)
        join process p using (upid) where p.name = '{package}' and {THREADS}"""
    rows = list(query(f"""select case when t.tid = p.pid then 'main' else 'render' end thread, s.name name,
        s.dur dur, s.dur - coalesce((select sum(c.dur) from slice c where c.parent_id = s.id), 0) own {base}"""))
    total, own, count = collections.Counter(), collections.Counter(), collections.Counter()
    for row in rows:
        key = (row.thread, re.sub(r"[ :#]*-?\d[\d ]*$", "", row.name)[:70])
        total[key] += row.dur
        own[key] += row.own
        count[key] += 1
    frames = count[("main", "Choreographer#doFrame")] or 1
    main = [row for row in rows if row.thread == "main"]
    for row in sorted((r for r in main if r.name.startswith("Choreographer#doFrame")), key=lambda r: -r.dur)[:5]:
        print(f"LONG\t{label}\tframe\t{row.dur / 1e6:.0f} ms")
    for row in sorted((r for r in main if r.name != "postAndWait"), key=lambda r: -r.own)[:5]:
        print(f"LONG\t{label}\tself\t{row.name[:60]}\t{row.own / 1e6:.1f} ms")
    print(f"TRACE\t{label}\tframes on the main thread: {frames}", flush=True)
    for thread in ("main", "render"):
        states = query(f"""select ts.state state, sum(ts.dur) dur from thread_state ts join thread t using (utid)
            join process p using (upid) where p.name = '{package}' and
            {"t.tid = p.pid" if thread == "main" else "t.name = 'RenderThread'"} group by 1 order by 2 desc""")
        print(f"STATE\t{label}\t{thread}\t" + " ".join(f"{s.state}={s.dur / 1e6 / frames:.1f}" for s in states))
        keys = sorted((k for k in total if k[0] == thread), key=lambda k: -own[k])[:22]
        for key in keys:
            print(f"SLICE\t{label}\t{thread}\t{key[1]}\tn={count[key]}\tself/frame={own[key] / 1e6 / frames:.2f}"
                  f"\ttotal/frame={total[key] / 1e6 / frames:.2f}", flush=True)


def library(device) -> None:
    compare.restart(device)
    device.tap("^Library$", wait=3)


def display(device, *taps: str) -> None:
    library(device)
    device.tap("^Filter", wait=3)
    # The sheet opens at its peek, with the last rows below the screen.
    device.swipe(0.500, 0.719, 0.500, 0.188, wait=2)
    device.tap("Display options", wait=3)
    for label in taps:
        device.tap(label, wait=2)


def main() -> None:
    nightly = next(Path(sys.argv[1]).rglob("*x86_64*.apk"))
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")
    adb("install", "-r", str(nightly), timeout=300)
    series = compare.OUT / "local"
    compare.build_fixtures(series)
    device = Device(compare.OUT / "trace", package=compare.TACHI)
    device.restore()
    device.launch()
    compare.seed(compare.TACHI, f"/data/data/{compare.TACHI}/files/local", series)
    compare.fill_library(device)
    shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {compare.TACHI}"
          "/androidx.profileinstaller.ProfileInstallReceiver")
    time.sleep(3)
    print(shell(f"cmd package compile -m speed-profile -f {compare.TACHI}", timeout=600), flush=True)
    time.sleep(45)

    variants = (
        ("as shipped", lambda: None),
        ("covers only", lambda: display(device, "Covers only")),
        ("covers only, no unread badge", lambda: display(device, "^Badges$", "^Hidden$")),
    )
    for index, (label, setup) in enumerate(variants):
        try:
            setup()
            library(device)
            figures = perf.measure(device.package, lambda: compare.scroll(device, 12))
            print(f"ROW\t{label}\t" + "\t".join(figures.get(key, "") for key in compare.COLUMNS), flush=True)
            library(device)
            out = compare.OUT / f"{index}.pftrace"
            record(device, out)
            report(label, out, device.package)
        except Exception as error:
            shown = [n.get("text") or n.get("content-desc") for n in device.nodes()]
            print(f"ROW\t{label}\tfailed: {error}; on screen: {[t for t in shown if t][:40]}", flush=True)


if __name__ == "__main__":
    main()
