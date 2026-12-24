#!/usr/bin/env python3
"""Fail on broken links, machine paths, private addresses and secrets in the Markdown of this repository.

Prints one ``path:line: message`` per problem and exits 1 when there is any. Standard library only.
"""

from __future__ import annotations

import ipaddress
import re
import subprocess
import sys
from pathlib import Path
from urllib.parse import unquote

FENCE = re.compile(r"^\s{0,3}(`{3,}|~{3,})")
INLINE_CODE = re.compile(r"(`+).+?\1")
LINK = re.compile(r"\]\(\s*<?([^)\s>]+)")
SCHEME = re.compile(r"^(?:[A-Za-z][A-Za-z0-9+.\-]*:|//|#)")
WEB_URL = re.compile(r"\bhttps?://\S+")
MACHINE_PATH = re.compile(r"(?<![\w.\-])/(?:home|Users|mnt|tmp)/|(?<![A-Za-z0-9^])[A-Za-z]:[\\/](?![\\/|])")
IPV4 = re.compile(r"(?<![\d.])(?:\d{1,3}\.){3}\d{1,3}(?!\d|\.\d)")
# Each prefix must be followed by a token body, so a doc can still name the prefix itself.
SECRET = re.compile(
    r"\bgh[pousr]_\w{8,}|\bgithub_pa[t]_\w{8,}|\bAKIA[0-9A-Z]{16}\b|-{5}BEGIN [A-Z]|\bxox[bp]-[A-Za-z0-9]"
)


def is_private(address: str) -> bool:
    try:
        return ipaddress.ip_address(address).is_private
    except ValueError:
        return False


def problems(path: Path, root: Path) -> list[str]:
    found = []
    fence = None

    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
        plain = WEB_URL.sub("", line)
        where = f"{path.relative_to(root)}:{number}:"

        if MACHINE_PATH.search(plain):
            found.append(f"{where} path of a machine; use a relative path or a placeholder")

        if any(is_private(address) for address in IPV4.findall(plain)):
            found.append(f"{where} private address; use a placeholder")

        if SECRET.search(line):
            found.append(f"{where} looks like a secret")

        mark = FENCE.match(line)

        if mark and fence is None:
            fence = mark.group(1)
        elif mark and mark.group(1).startswith(fence):
            fence = None
        elif fence is None:
            for target in LINK.findall(INLINE_CODE.sub("", line)):
                file = unquote(target.split("#")[0])

                if not SCHEME.match(target) and not (path.parent / file).exists():
                    found.append(f"{where} broken link '{target}'")

    return found


def main() -> int:
    root = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
    listed = subprocess.run(
        ["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard", "*.md"],
        cwd=root,
        check=True,
        capture_output=True,
        text=True,
    ).stdout
    files = [root / name for name in sorted(set(listed.split("\0"))) if name and (root / name).exists()]
    found = [problem for file in files for problem in problems(file, root)]

    print("\n".join(found) if found else f"{len(files)} files are fine")

    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
