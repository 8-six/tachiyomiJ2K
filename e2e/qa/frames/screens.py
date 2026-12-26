"""Library, Recents and details scrolls of J2K and the published Tachi nightly, compiled from their profiles.

The standard library of 360 works, the first with 100 chapters, each with one read chapter so that history
has rows. Three runs per screen, with a trace of each for its longest frames. Argument: the nightly's folder.
"""

import sqlite3
import sys
import tempfile
import time
from pathlib import Path

sys.path.insert(0, "e2e/qa")
sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
import library_seed  # noqa: E402
import runs  # noqa: E402
import scroll_bisect  # noqa: E402
from bridge import adb, shell  # noqa: E402
from perfetto.trace_processor import TraceProcessor  # noqa: E402

TRACE = "/data/misc/perfetto-traces/screen.pftrace"


def history(db: sqlite3.Connection) -> None:
    """One read chapter for every work, copied from a chapter the app itself wrote."""
    tables = {name for (name,) in db.execute("select name from sqlite_master where type = 'table'")}
    chapters = "chapters" if "chapters" in tables else "chapter"
    works = "mangas" if "mangas" in tables else "work"
    names = [c[1] for c in library_seed.columns(db, chapters)]
    owner = "manga_id" if "manga_id" in names else "work_id"
    row = dict(zip(names, db.execute(f"select * from {chapters} limit 1").fetchone()))
    ids = [i for (i,) in db.execute(f"select {'_id' if works == 'mangas' else 'id'} from {works}")]
    now = int(time.time() * 1000)
    key = "url" if "url" in names else "path"
    for index, work in enumerate(ids):
        if work == row[owner]:
            copy = row
            number = row.get("_id")
        else:
            copy = {name: value for name, value in row.items() if name != "_id"}
            copy[owner] = work
            copy[key] = f"{row[key]}#{work}"
            number = library_seed.insert(db, chapters, copy)
        read = now - index * 3_600_000
        if "history_chapter_id" in [c[1] for c in library_seed.columns(db, "history")]:
            library_seed.insert(db, "history", {"history_chapter_id": number, "history_last_read": read})
        else:
            library_seed.insert(db, "history", {"work_id": work, "chapter_path": copy[key], "last_read": read})
    db.commit()
    db.execute("pragma wal_checkpoint(truncate)")
    print(f"# history: {len(ids)} rows", flush=True)


def seed_history(package: str) -> None:
    shell(f"am force-stop {package}")
    name = library_seed.database_of(package)
    folder = Path(tempfile.mkdtemp())
    for suffix in ("", "-wal", "-shm"):
        if shell(f"ls /data/data/{package}/databases/{name}{suffix} 2>/dev/null || true").strip():
            adb("pull", f"/data/data/{package}/databases/{name}{suffix}", str(folder / f"{name}{suffix}"))
    db = sqlite3.connect(folder / name)
    history(db)
    db.close()
    owner, label = shell(f"stat -c '%u %C' /data/data/{package}").split()
    shell(f"rm -f /data/data/{package}/databases/{name}-wal /data/data/{package}/databases/{name}-shm")
    adb("push", str(folder / name), f"/data/data/{package}/databases/{name}")
    shell(f"chown {owner}:{owner} /data/data/{package}/databases/{name}; "
          f"chcon {label} /data/data/{package}/databases/{name}")


def library(device) -> None:
    compare.restart(device)
    device.tap("^Library$", wait=3)


def recents(device) -> None:
    compare.restart(device)
    device.tap("^Recents$", wait=3)
    device.tap("^History$", wait=3)


def details(device) -> None:
    library(device)
    device.tap(f"^{library_seed.FIRST}($|,)", wait=6)


SCREENS = (("library", library, 12), ("recents", recents, 12), ("details", details, 14))


SWIPES: list[tuple[float, str]] = []


def scroll(device, times: int) -> None:
    """compare.scroll, noting when each swipe began so a long frame can be put on one."""
    SWIPES.clear()
    for direction, start, end in (("down", 0.750, 0.250), ("up", 0.250, 0.750)):
        for _ in range(times):
            SWIPES.append((float(shell("cat /proc/uptime").split()[0]), direction))
            device.swipe(0.500, start, 0.500, end, ms=200, wait=0.6)


def long_frames(label: str, run: int, query, package: str) -> None:
    """Each frame over 100 ms: which swipe, the UI thread's time, the RenderThread's and the wait for the GPU."""
    frames = list(query(
        "select s.id id, s.ts ts, s.dur dur from slice s join thread_track tt on s.track_id = tt.id "
        "join thread t using (utid) join process p using (upid) "
        f"where p.name = '{package}' and t.tid = p.pid and s.name like 'Choreographer#doFrame%' and s.dur > 100e6 "
        "order by s.ts"))
    for frame in frames:
        start, end = frame.ts, frame.ts + frame.dur
        swipe = sum(began <= start / 1e9 for began, _ in SWIPES)
        direction = SWIPES[swipe - 1][1] if swipe else "before"

        def overlapping(where: str, window: int = 0):
            return list(query(
                "select s.name name, s.dur dur from slice s join thread_track tt on s.track_id = tt.id "
                "join thread t using (utid) join process p using (upid) "
                f"where p.name = '{package}' and {where} and s.ts >= {start} and s.ts < {end + window}"))

        render = sum(r.dur for r in overlapping("t.name = 'RenderThread' and s.name like 'DrawFrame%'", 20_000_000))
        gpu = sum(r.dur for r in overlapping("s.name like 'waiting for GPU completion%'", 50_000_000))
        inner = overlapping("t.tid = p.pid")
        top: dict[str, float] = {}
        for row in inner:
            if not row.name.startswith("Choreographer#doFrame"):
                name = row.name.split(" ")[0][:40]
                top[name] = top.get(name, 0) + row.dur
        heavy = " ".join(f"{n}={d / 1e6:.0f}" for n, d in sorted(top.items(), key=lambda kv: -kv[1])[:5])
        print(f"LONGF\t{label}\t{run}\tswipe {swipe} {direction}\tui={frame.dur / 1e6:.0f}\trender={render / 1e6:.0f}"
              f"\tgpu={gpu / 1e6:.0f}\t{heavy}", flush=True)


def what_shows(label: str, device) -> int:
    """A second, untimed pass: what is on screen after each swipe, to tell the header's frames from the rows'."""
    failed = 0
    for name, reach, times in SCREENS:
        swipe = 0
        prefix = "Chapter" if name == "details" else "Work "
        try:
            reach(device)
            for direction, start, end in (("down", 0.750, 0.250), ("up", 0.250, 0.750)):
                for _ in range(times):
                    device.swipe(0.500, start, 0.500, end, ms=200, wait=1.5)
                    swipe += 1
                    words = runs.shown(device)
                    header = any(w.startswith(library_seed.FIRST) for w in words)
                    rows = [w for w in words if w.startswith(prefix)]
                    print(f"SHOWS\t{label}\t{name}\tswipe {swipe} {direction}\ttitle={'yes' if header else 'no'}"
                          f"\trows={len(rows)}\t{rows[:1]} {rows[-1:]}", flush=True)
        except Exception as error:
            failed += 1
            print(f"SHOWS\t{label}\t{name}\tfailed: {error}", flush=True)
    return failed


def measure(label: str, device) -> int:
    failed = 0
    for name, reach, times in SCREENS:
        for run in (1, 2, 3):
            try:
                reach(device)
                shell(f"perfetto --background -o {TRACE} -t 40s -b 96mb -a {device.package} sched gfx view")
                begun = time.time()
                time.sleep(1)
                result = runs.figures(device.package, lambda: scroll(device, times))
                time.sleep(max(0, 43 - (time.time() - begun)))
                out = compare.OUT / f"{label}-{name}-{run}.pftrace"
                adb("pull", TRACE, str(out), timeout=120)
                query = TraceProcessor(trace=str(out)).query
                durations = sorted((r.dur / 1e6 for r in query(
                    "select s.dur dur from slice s join thread_track tt on s.track_id = tt.id "
                    "join thread t using (utid) join process p using (upid) "
                    f"where p.name = '{device.package}' and t.tid = p.pid and s.name like 'Choreographer#doFrame%'"
                    " and not exists (select 1 from slice u where u.id = s.parent_id "
                    "and u.name like 'Choreographer#doFrame%')")), reverse=True)
                worst = " ".join(f"{d:.0f}" for d in durations[:5])
                over = sum(d > 100 for d in durations)
                print(f"ROW\t{label}\t{name}\t{run}\t" + "\t".join(result[k] for k in runs.COLUMNS)
                      + f"\t{worst}\t{over}", flush=True)
                if name == "details":
                    long_frames(label, run, query, device.package)
            except Exception as error:
                failed += 1
                try:
                    shown = runs.shown(device)[:20]
                except Exception as shown_error:
                    shown = f"<unavailable: {shown_error}>"
                print(f"ROW\t{label}\t{name}\t{run}\tfailed: {error}; on screen: {shown}",
                      flush=True)
    return failed


def main() -> None:
    adb("root")
    adb("wait-for-device")
    shell("settings put global hide_error_dialogs 1; settings put secure immersive_mode_confirmations confirmed")
    series = compare.OUT / "local"
    library_seed.build(series)
    first = series / library_seed.FIRST
    for chapter in range(2, 101):
        (first / f"Chapter {chapter}.cbz").write_bytes((first / "Chapter 1.cbz").read_bytes())
    j2k = compare.OUT / "j2k.apk"
    compare.urllib.request.urlretrieve(compare.J2K_APK, j2k)
    targets = (
        ("J2K", compare.J2K, "/sdcard/TachiyomiJ2K/local", j2k),
        ("Tachi", compare.TACHI, f"/data/data/{compare.TACHI}/files/local",
         next(Path(sys.argv[1]).rglob("*.apk"))),
    )
    print("ROW\tbuild\tscreen\trun\t" + "\t".join(runs.COLUMNS) + "\tworst_frames_ms\tframes_over_100ms", flush=True)
    failed = 0
    for label, package, folder, apk in targets:
        try:
            device = scroll_bisect.prepare(label, package, folder, apk, series)
            # Opening the first work writes its chapters, which the history copies.
            details(device)
            time.sleep(10)
            seed_history(package)
            shell(f"cmd package compile --reset {package}", timeout=300)
            if package == compare.TACHI:
                compare.restart(device)
                shell(f"am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE -n {package}"
                      "/androidx.profileinstaller.ProfileInstallReceiver")
                time.sleep(3)
            shell(f"cmd package compile -m speed-profile -f {package}", timeout=900)
            time.sleep(45)
        except Exception as error:
            failed += 1
            print(f"# {label}: setup failed: {type(error).__name__}: {error}", flush=True)
            continue
        for action in (measure, what_shows):
            try:
                failed += action(label, device)
            except Exception as error:
                failed += 1
                print(f"# {label}: {action.__name__} failed: {type(error).__name__}: {error}", flush=True)
    if failed:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
