#!/usr/bin/env python3
"""Build the review page and its rounds into OUT (build/review by default), as README.md describes.

Stops at the first round with a mistake, and prints every mistake it has. Needs Pillow.
"""

import argparse
import base64
import io
import json
import re
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
KINDS = ("one", "many", "check")


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


def dump(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=1), encoding="utf-8")


def source(folder, pic):
    """A name is a picture of the round, and a path is one of the repository, such as a test screenshot."""
    if "/" in pic:
        return ROOT / pic

    return next((f for f in sorted((folder / "pics").glob("*")) if f.stem == pic), folder / "pics" / pic)


def mistakes(round_, folder, known):
    found = [] if round_["id"] == folder.name else [f"id '{round_['id']}' is not the folder's name"]
    questions = [q["id"] for q in round_["questions"]]

    if len(set(questions)) < len(questions):
        found.append("two questions have the same id")

    for q in round_["questions"]:
        options, kind = q["options"], q.get("kind", "one")
        ids = [o["id"] for o in options]

        if kind not in KINDS:
            found.append(f"{q['id']}: kind '{kind}', expected one of {', '.join(KINDS)}")

        if len(set(ids)) < len(ids):
            found.append(f"{q['id']}: two options have the same id")

        if len(options) < (1 if kind == "check" else 2):
            found.append(f"{q['id']}: too few options to choose from")

        if kind == "one" and sum(o.get("best", False) for o in options) > 1:
            found.append(f"{q['id']}: more than one option is 'best'")

        if "from" in q and q["from"]["round"] not in known:
            found.append(f"{q['id']}: comes from round '{q['from']['round']}', which is not in rounds.json")

        for o in options:
            where = f"{q['id']}, {o['id']}"
            found += [f"{where}: no {key}" for key in ("title", "why", "shots") if not o.get(key)]
            found += [
                f"{where}: no picture '{s['pic']}'"
                for s in o.get("shots", [])
                if not source(folder, s["pic"]).is_file()
            ]

    return found


def picture(path):
    """The bytes to publish, the extension and the size. WebP and GIF go as they are, since they may move."""
    with Image.open(path) as image:
        if path.suffix in (".webp", ".gif"):
            return path.read_bytes(), path.suffix, image.size

        out = io.BytesIO()
        image.convert("RGB").save(out, "WEBP", quality=82, method=4)

        return out.getvalue(), ".webp", image.size


def build(folder, out, closed):
    round_ = load(folder / "round.json")
    to = out / folder.name
    shots = [s for q in round_["questions"] for o in q["options"] for s in o["shots"]]
    names = {}

    for shot in shots:
        path = source(folder, shot["pic"])
        # The name of a test screenshot starts with the package of its test.
        name = re.sub(r"[^\w-]+", "-", ".".join(path.stem.split(".")[-2:]))

        if names.setdefault(name, path) != path:
            sys.exit(f"{folder.name}: '{names[name]}' and '{path}' would both be '{name}'")

    with ThreadPoolExecutor() as pool:
        made = dict(zip(names.values(), zip(names, pool.map(picture, names.values()))))

    to.mkdir(parents=True, exist_ok=True)
    pack = {}

    for name, (data, suffix, _) in made.values():
        if closed:
            pack[f"{folder.name}/{name}{suffix}"] = f"data:image/{suffix[1:]};base64,{base64.b64encode(data).decode()}"
        else:
            (to / f"{name}{suffix}").write_bytes(data)

    for shot in shots:
        name, (_, suffix, (width, height)) = made[source(folder, shot.pop("pic"))]
        shot.update(src=f"{folder.name}/{name}{suffix}", w=width, h=height)

    if closed:
        dump(to / "pics.json", pack)
        round_["packs"] = [f"{folder.name}/pics.json"]

    dump(to / "round.json", round_)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("out", nargs="?", type=Path, default=ROOT / "build" / "review")
    out = parser.parse_args().out

    if out.exists() and any(out.iterdir()):
        sys.exit(f"{out} is not empty: give an empty folder, or delete it")

    order = load(HERE / "rounds.json")
    known = [entry if isinstance(entry, str) else entry["id"] for entry in order]

    out.mkdir(parents=True, exist_ok=True)
    index = []

    for name in order:
        if not isinstance(name, str):
            index.append({**name, "closed": True})
            continue

        folder, closed = HERE / name, name != order[-1]
        round_ = load(folder / "round.json")
        index.append({"id": name, "label": round_["label"], "closed": closed})

        if closed and (folder / "answers.json").exists():
            (out / name).mkdir(exist_ok=True)
            dump(out / name / "answers.json", load(folder / "answers.json"))

        if closed and not (folder / "pics").is_dir():
            print(f"{name}: no pics/ here, so its pictures stay as they are in the artifact")
            continue

        found = mistakes(round_, folder, known)

        if found:
            sys.exit(f"{name}:\n  " + "\n  ".join(found))

        build(folder, out, closed)

    dump(out / "rounds.json", index)
    (out / "index.html").write_bytes((HERE / "index.html").read_bytes())

    files = [f for f in out.rglob("*") if f.is_file()]
    print(f"{out}: {len(files)} files, {sum(f.stat().st_size for f in files) / 2**20:.1f} MB")


if __name__ == "__main__":
    main()
