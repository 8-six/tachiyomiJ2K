"""The standard scroll test's library: many synthetic works with covers of a real size, in categories.

One work is added through the app, so that its database row is the app's own; the rest are copies of that row.
It needs no knowledge of the schema beyond names, so the same seed serves J2K and every build of Tachi.
"""

import io
import random
import sqlite3
import tempfile
import zipfile
from pathlib import Path

from bridge import adb, shell
from PIL import Image, ImageDraw

WORKS = 360
CATEGORIES = ("Alpha", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot")
FIRST = "Work 001"


def cover(number: int) -> bytes:
    """700x1000, with enough shapes that decoding costs what a real cover does."""
    generator = random.Random(number)
    image = Image.new("RGB", (700, 1000), tuple(generator.randrange(40, 200) for _ in range(3)))
    draw = ImageDraw.Draw(image)
    for _ in range(300):
        x, y = generator.randrange(700), generator.randrange(1000)
        size = generator.randrange(10, 120)
        draw.ellipse((x, y, x + size, y + size), fill=tuple(generator.randrange(256) for _ in range(3)))
    draw.text((40, 40), f"Work {number:03}", fill=(255, 255, 255))
    output = io.BytesIO()
    image.save(output, "JPEG", quality=90)
    return output.getvalue()


def build(root: Path) -> None:
    for number in range(1, WORKS + 1):
        folder = root / f"Work {number:03}"
        folder.mkdir(parents=True)
        (folder / "cover.jpg").write_bytes(cover(number))
        with zipfile.ZipFile(folder / "Chapter 1.cbz", "w") as archive:
            archive.writestr("001.jpg", cover(number))


def database_of(package: str) -> str:
    names = shell(f"ls /data/data/{package}/databases").split()
    for name in ("tachiyomi.db", "tachi.db"):
        if name in names:
            return name
    return next(name for name in names if name.endswith(".db") and "work" not in name.lower())


def columns(db: sqlite3.Connection, table: str) -> list:
    return db.execute(f'pragma table_info("{table}")').fetchall()


def insert(db: sqlite3.Connection, table: str, values: dict) -> int:
    """Adds a row, giving every column that must hold something and was not named a zero or an empty text."""
    row = dict(values)
    for _, name, kind, required, default, primary in columns(db, table):
        if name not in row and required and default is None and not primary:
            row[name] = "" if "TEXT" in kind.upper() else 0
    names = ", ".join(f'"{name}"' for name in row)
    marks = ", ".join("?" for _ in row)
    return db.execute(f'insert into "{table}" ({names}) values ({marks})', list(row.values())).lastrowid


def fill(path: Path) -> None:
    db = sqlite3.connect(path)
    tables = [name for (name,) in db.execute("select name from sqlite_master where type = 'table'")]
    for table in tables:
        names = [column[1] for column in columns(db, table)]
        if ("url" in names or "path" in names) and "title" in names and "favorite" in names:
            works, work_names = table, names
            break
    else:
        raise LookupError(f"no table of works among {tables}")
    template = db.execute(f'select * from "{works}" where title like ?', (f"%{FIRST}%",)).fetchone()
    assert template, f"{FIRST} is not in {works}"
    row = dict(zip(work_names, template))
    key = next(column[1] for column in columns(db, works) if column[5])
    ids = [row[key]]
    for number in range(2, WORKS + 1):
        name = f"Work {number:03}"
        copy = {
            column: value.replace(FIRST, name).replace("Work%20001", name.replace(" ", "%20"))
            if isinstance(value, str) else value
            for column, value in row.items()
            if column != key
        }
        ids.append(insert(db, works, copy))

    categories = next(t for t in tables if "categor" in t.lower() and "name" in [c[1] for c in columns(db, t)])
    junction = next(t for t in tables if "categor" in t.lower() and t != categories
                    and sum(c[1].lower().endswith("id") for c in columns(db, t)) >= 2)
    link = [c[1] for c in columns(db, junction)]
    category_column = next(name for name in link if "categor" in name.lower() and name.lower() != "_id")
    work_column = next(name for name in link if name != category_column and name.lower().endswith("id")
                       and name.lower() not in ("_id", "id"))
    order = [c[1] for c in columns(db, categories) if c[1].lower() in ("sort", "order", "position", "sort_order")]
    made = []
    for index, name in enumerate(CATEGORIES):
        values = {"name": name, **{column: index for column in order}}
        if "kind" in [c[1] for c in columns(db, categories)]:
            values["kind"] = row.get("kind", "MANGA")
        made.append(insert(db, categories, values))
    for index, work in enumerate(ids):
        insert(db, junction, {work_column: work, category_column: made[index % len(made)]})
    db.commit()
    db.execute("pragma wal_checkpoint(truncate)")
    print(f"# seeded {len(ids)} works in {works}, categories {categories}/{junction}", flush=True)
    db.close()


def seed_database(package: str) -> None:
    """Rewrites the app's database with the app stopped; the first work must be in the library already."""
    shell(f"am force-stop {package}")
    name = database_of(package)
    folder = Path(tempfile.mkdtemp())
    for suffix in ("", "-wal", "-shm"):
        if shell(f"ls /data/data/{package}/databases/{name}{suffix} 2>/dev/null || true").strip():
            adb("pull", f"/data/data/{package}/databases/{name}{suffix}", str(folder / f"{name}{suffix}"))
    fill(folder / name)
    owner, label = shell(f"stat -c '%u %C' /data/data/{package}").split()
    shell(f"rm -f /data/data/{package}/databases/{name}-wal /data/data/{package}/databases/{name}-shm")
    adb("push", str(folder / name), f"/data/data/{package}/databases/{name}")
    shell(f"chown {owner}:{owner} /data/data/{package}/databases/{name}; "
          f"chcon {label} /data/data/{package}/databases/{name}")
