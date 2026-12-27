"""Is a chapter that was read listed in History: read a few pages, leave, look at the list and the database."""

import sqlite3
import tempfile
from pathlib import Path

from bridge import adb, shell
from fixtures import step
from seed import details, seed, tab


def run(device) -> None:
    seed(device)

    def rows() -> int:
        """Rows of the history in the app's database, whichever file holds it."""
        folder = Path(tempfile.mkdtemp())
        names = shell(f"ls /data/data/{device.package}/databases/").split()
        for name in names:
            adb("pull", f"/data/data/{device.package}/databases/{name}", str(folder / name))
        count = 0
        for path in folder.glob("*.db"):
            db = sqlite3.connect(path)
            if db.execute("select 1 from sqlite_master where name = 'history'").fetchone():
                count += db.execute("select count(*) from history").fetchone()[0]
        return count

    def read():
        details(device)
        device.shot("details")
        device.tap("^(Start reading|Continue reading)$", wait=8)
        device.shot("reader")
        for _ in range(2):
            device.swipe(0.15, 0.5, 0.85, 0.5, ms=200, wait=4)
        device.shot("after-turns")
        device.back(wait=6)
        device.shot("left")
        if rows() == 0:
            raise AssertionError("reading left no row in the history table")
        tab(device, "Recents")
        device.shot("grouped")
        device.tap("^History$", wait=4)
        device.shot("history")
        if device.find("Blue Harbor") is None:
            raise AssertionError("the chapter that was read is not in History")

    step(device, "read", read)
