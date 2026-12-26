"""Is a chapter that was read listed in History: read a few pages, leave, look at the list and the database."""

import sys
import time

sys.path.insert(0, "e2e/qa/frames")
sys.path.insert(0, str(__import__("pathlib").Path(__file__).parent))

from bridge import adb, shell  # noqa: E402
from fixtures import step  # noqa: E402
from seed import details, seed, tab  # noqa: E402


def run(device) -> None:
    seed(device)

    def rows() -> str:
        import sqlite3
        import tempfile
        from pathlib import Path

        folder = Path(tempfile.mkdtemp())
        names = shell(f"ls /data/data/{device.package}/databases/").split()
        main = next(n for n in names if n.endswith(".db") and "work" not in n.lower() or n == "tachi.db")
        found = []
        for name in [n for n in names if not n.startswith("androidx")]:
            adb("pull", f"/data/data/{device.package}/databases/{name}", str(folder / name))
        for path in folder.iterdir():
            try:
                db = sqlite3.connect(path)
                if db.execute("select 1 from sqlite_master where name = 'history'").fetchone():
                    found.append(f"{path.name}: {db.execute('select * from history').fetchall()[:5]}")
            except sqlite3.DatabaseError:
                continue
        return f"{names} {found} {main}"

    def read():
        details(device)
        device.shot("details")
        device.tap("^(Start reading|Continue reading)$", wait=8)
        device.shot("reader")
        for turn in (1, 2):
            device.swipe(0.15, 0.5, 0.85, 0.5, ms=200, wait=4)
        device.shot("after-turns")
        device.back(wait=6)
        device.shot("left")
        print(f"# history after back: {rows()}", flush=True)
        tab(device, "Recents")
        device.shot("grouped")
        device.tap("^History$", wait=4)
        device.shot("history")

    step(device, "read", read)
