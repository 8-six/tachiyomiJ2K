"""The trackers' browser login on an old Android: it must reach the browser and come back without closing the app."""

import sys

sys.path.insert(0, "e2e/qa/frames")
sys.path.insert(0, str(__import__("pathlib").Path(__file__).parent))

from bridge import shell  # noqa: E402
from fixtures import step  # noqa: E402
from seed import tab  # noqa: E402


def resumed() -> str:
    return shell("dumpsys activity activities | grep -m1 -E 'ResumedActivity' || true")


def run(device) -> None:
    device.reset()
    device.launch()
    print(f"# api {shell('getprop ro.build.version.sdk')}", flush=True)

    for name in ("AniList", "MyAnimeList", "Shikimori"):
        def login(name=name):
            tab(device, "Library")
            device.tap("More options")
            device.tap("^Settings$")
            device.tap("^Tracking$")
            device.tap(f"^{name}$", wait=6)
            print(f"# {name} login: {resumed()}", flush=True)
            device.back(wait=2)
            for _ in range(4):
                if device.package in resumed():
                    break
                device.back(wait=2)
            pid = shell(f"pidof {device.package} || true")
            print(f"# {name} back: {resumed()} pid={pid or 'none'}", flush=True)
            device.shot(f"after-{name.lower()}")

        step(device, name, login)
