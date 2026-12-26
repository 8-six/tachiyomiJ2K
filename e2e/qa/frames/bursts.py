"""Main thread stalls of a mixed session of the published nightly, and the slice that owns each.

One trace at rest and one while the library updates, on the standard library of 360 works. Argument: the
nightly's folder. The emulator's times mean little; what owns a stall does.
"""

import collections
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, "e2e/qa")
sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
import library_seed  # noqa: E402
import scroll_bisect  # noqa: E402
from bridge import adb, shell  # noqa: E402
from perfetto.trace_processor import TraceProcessor  # noqa: E402

TRACE = "/data/misc/perfetto-traces/bursts.pftrace"
LIMIT_MS = 32
MARKS: list[tuple[float, str]] = []


def mark(name: str) -> None:
    MARKS.append((float(shell("cat /proc/uptime").split()[0]), name))


def session(device) -> None:
    MARKS.clear()
    mark("library scroll")
    for start, end in ((0.75, 0.25), (0.25, 0.75)):
        for _ in range(4):
            device.swipe(0.5, start, 0.5, end, ms=200, wait=0.6)
    for turn in (1, 2, 3):
        mark(f"open details {turn}")
        works = [n for n in device.nodes() if re.match(r"Work \d+", n.get("text") or n.get("content-desc") or "")]
        if not works:
            print(f"# no work on screen for turn {turn}", flush=True)
            continue
        left, top, right, bottom = map(int, re.findall(r"\d+", works[turn % len(works)].get("bounds")))
        device.tap_at((left + right) // 2, (top + bottom) // 2, wait=2)
        mark(f"back from details {turn}")
        device.back(wait=1.5)
    for name in ("Recents", "Browse", "Library", "Recents", "Library", "Browse"):
        mark(f"tab {name}")
        device.tap(f"^{name}$", wait=0.8)
    mark("open a source")
    device.tap("Local source", wait=4)
    mark("source scroll")
    for _ in range(4):
        device.swipe(0.5, 0.75, 0.5, 0.25, ms=200, wait=0.6)
    mark("open a work")
    device.tap_at(0.17, 0.4, wait=3)
    mark("open the reader")
    read = device.find("^(Start reading|Continue.*|Chapter [0-9]+)$")
    if read:
        device.tap_at(*read, wait=4)
        mark("turn pages")
        for _ in range(5):
            device.swipe(0.15, 0.5, 0.85, 0.5, ms=150, wait=1)
        mark("leave the reader")
        device.back(wait=2)
    else:
        print("# no read button", flush=True)
    for _ in range(3):
        if device.find("^Library$"):
            break
        device.back(wait=1)
    mark("end")


def updating(package: str) -> str:
    found = shell(f"dumpsys notification --noredact | grep -A30 'pkg={package}' | grep -m4 -E 'android.(title|text)=' || true")
    return " | ".join(line.strip()[:60] for line in found.splitlines())


def record(label: str, device, busy: bool) -> Path:
    compare.restart(device)
    device.tap("^Library$", wait=4)
    shell(f"perfetto --background -o {TRACE} -t 150s -b 192mb -a {device.package} "
          "sched gfx view input wm am dalvik binder_driver res database")
    begun = time.time()
    time.sleep(1)
    if busy:
        # J2K's pull to refresh: the whole library updates while the session runs.
        device.swipe(0.5, 0.35, 0.5, 0.9, ms=500, wait=2)
        print(f"# {label}: at start: {updating(device.package)}", flush=True)
    session(device)
    if busy:
        print(f"# {label}: at end: {updating(device.package)}", flush=True)
    time.sleep(max(0, 153 - (time.time() - begun)))
    out = compare.OUT / f"{label}.pftrace"
    adb("pull", TRACE, str(out), timeout=180)
    return out


def update_everything(package: str) -> None:
    """No restriction on what a library update reads, so that it has the whole library to work through."""
    shell(f"am force-stop {package}")
    path = f"/data/data/{package}/shared_prefs/{package}_preferences.xml"
    text = adb("shell", f"cat {path}").decode()
    text = re.sub(r'\s*<set name="library_update_manga_restriction"\s*(/>|>.*?</set>)', "", text, flags=re.S)
    local = compare.OUT / "prefs.xml"
    local.write_text(text.replace("</map>", '<set name="library_update_manga_restriction" />\n</map>'))
    adb("push", str(local), "/data/local/tmp/prefs.xml")
    shell(f"cat /data/local/tmp/prefs.xml > {path}")


def report(label: str, trace: Path, package: str) -> None:
    query = TraceProcessor(trace=str(trace)).query
    main = next(iter(query(
        f"select t.utid utid from thread t join process p using (upid) where p.name = '{package}' and t.tid = p.pid")))
    utid = main.utid
    slices = list(query(
        "select s.id id, s.ts ts, s.dur dur, s.depth depth, s.name name, s.parent_id parent from slice s "
        f"join thread_track tt on s.track_id = tt.id where tt.utid = {utid} and s.dur > 0 order by s.ts"))
    children = collections.defaultdict(int)
    for row in slices:
        if row.parent is not None:
            children[row.parent] += row.dur
    stalls = [r for r in slices if r.depth == 0 and r.dur > LIMIT_MS * 1e6]
    totals: collections.Counter = collections.Counter()
    counts: collections.Counter = collections.Counter()
    print(f"# {label}: {len(stalls)} main thread stalls over {LIMIT_MS} ms in {len(slices)} slices", flush=True)
    for stall in stalls:
        start, end = stall.ts, stall.ts + stall.dur
        action = next((name for at, name in reversed(MARKS) if at <= start / 1e9), "before")
        if action in ("before", "end"):
            continue
        own: collections.Counter = collections.Counter()
        for row in slices:
            if start <= row.ts < end:
                name = re.sub(r"(0x)?[0-9a-f]{5,}|\d+", "#", row.name)[:90]
                own[name] += row.dur - children[row.id]
        states = {s.state: s.dur for s in query(
            "select state, sum(min(ts + dur, {end}) - max(ts, {start})) dur from thread_state "
            "where utid = {utid} and ts < {end} and ts + dur > {start} group by 1".format(
                start=start, end=end, utid=utid))}
        others = list(query(
            "select t.name name, sum(min(ts.ts + ts.dur, {end}) - max(ts.ts, {start})) dur from thread_state ts "
            "join thread t using (utid) join process p using (upid) where p.name = '{package}' and ts.state = 'Running' "
            "and t.utid != {utid} and ts.ts < {end} and ts.ts + ts.dur > {start} group by 1 order by 2 desc limit 4"
            .format(start=start, end=end, utid=utid, package=package)))
        gc = list(query(
            "select s.name name, sum(s.dur) dur from slice s join thread_track tt on s.track_id = tt.id "
            "join thread t using (utid) join process p using (upid) where p.name = '{package}' and s.name like '%GC%' "
            "and s.ts < {end} and s.ts + s.dur > {start} group by 1 order by 2 desc limit 2"
            .format(start=start, end=end, package=package)))
        top = own.most_common(3)
        cause = top[0][0] if top else "no slice"
        if states.get("R", 0) + states.get("R+", 0) > stall.dur * 0.3:
            cause = "waiting for a CPU"
        totals[cause] += stall.dur
        counts[cause] += 1
        print(f"STALL\t{label}\t{action}\t{stall.dur / 1e6:.0f}ms\t{cause}\t"
              + " ".join(f"[{n}={d / 1e6:.0f}]" for n, d in top)
              + "\tstates " + " ".join(f"{k}={v / 1e6:.0f}" for k, v in states.items())
              + "\tbusy " + " ".join(f"{o.name}={o.dur / 1e6:.0f}" for o in others)
              + "\tgc " + " ".join(f"{g.name[:40]}={g.dur / 1e6:.0f}" for g in gc), flush=True)
    for cause, total in totals.most_common(8):
        print(f"CAUSE\t{label}\t{cause}\t{counts[cause]} stalls\t{total / 1e6:.0f}ms", flush=True)


def main() -> None:
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")
    series = compare.OUT / "local"
    library_seed.build(series)
    apk = next(Path(sys.argv[1]).rglob("*.apk"))
    device = scroll_bisect.prepare("Tachi", compare.TACHI, f"/data/data/{compare.TACHI}/files/local", apk, series)
    shell(f"pm grant {compare.TACHI} android.permission.POST_NOTIFICATIONS")
    shell(f"cmd package compile --reset {compare.TACHI}", timeout=300)
    compare.restart(device)
    shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {compare.TACHI}"
          "/androidx.profileinstaller.ProfileInstallReceiver")
    time.sleep(3)
    shell(f"cmd package compile -m speed-profile -f {compare.TACHI}", timeout=900)
    time.sleep(45)
    update_everything(compare.TACHI)
    for label, busy in (("rest", False), ("updating", True)):
        try:
            out = record(label, device, busy)
            report(label, out, compare.TACHI)
        except Exception as error:
            shown = [n.get("text") or n.get("content-desc") for n in device.nodes()]
            print(f"# {label}: failed: {error!r}; on screen: {[t for t in shown if t][:20]}", flush=True)


if __name__ == "__main__":
    main()
