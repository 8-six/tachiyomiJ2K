"""The seeded library most scenarios start from: added by hand once, then kept on the device and unpacked."""

import re
import shutil
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "frames"))

import compare  # noqa: E402
from bridge import adb, shell  # noqa: E402


def tab(device, name: str) -> None:
    compare.restart(device)
    device.tap(f"^{name}$")


def seed(device) -> None:
    for _ in range(5):
        try:
            adb("root")
            adb("wait-for-device")
            break
        except Exception:
            time.sleep(5)
    shell("settings put secure immersive_mode_confirmations confirmed")
    device.reset()
    data = f"/data/data/{device.package}"
    saved = f"/data/local/tmp/qa-seed-{device.package}.tar"
    if restore(device, data, saved):
        return
    device.launch()
    series = compare.OUT / "local"
    shutil.rmtree(series, ignore_errors=True)
    compare.build_fixtures(series)
    compare.seed(device.package, f"{data}/files/local", series)
    compare.fill_library(device)
    # Adding the works by hand takes minutes: keep the result for the next run on this device.
    shell(f"am force-stop {device.package}")
    shell(f"cd {data} && tar -cf {saved} $(ls -d databases files shared_prefs 2>/dev/null)", timeout=180)


def restore(device, data: str, saved: str) -> bool:
    if shell(f"test -s {saved} && echo yes || true") != "yes":
        return False
    owner, label = shell(f"stat -c '%u %C' {data}").split()
    shell(f"tar -xf {saved} -C {data} && chown -R {owner}:{owner} {data} && chcon -R {label} {data}", timeout=180)
    return True


def details(device) -> None:
    tab(device, "Library")
    device.tap(compare.BLUE)
    device.wait_for("chapters$")


def read_button(device) -> tuple[int, int]:
    """The floating button of Details: a chapter row can carry the same words, on the left."""
    device.wait_for(r"Read chapter [0-9]+|Start reading|^Continue")
    for node in device.nodes():
        label = node.get("text") or node.get("content-desc") or ""
        if re.fullmatch(r"Read chapter [0-9]+|Start reading|Continue.*|Chapter [0-9]+", label):
            left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
            if left > device.width * 0.55 and top > device.height * 0.7:
                return (left + right) // 2, (top + bottom) // 2
    raise LookupError("no read button on Details")
