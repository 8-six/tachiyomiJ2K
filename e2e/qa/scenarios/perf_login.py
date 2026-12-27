"""The trackers' browser login on an old Android: it must reach the browser and come back without closing the app."""


from bridge import shell
from fixtures import step
from seed import tab


def resumed() -> str:
    return shell("dumpsys activity activities | grep -m1 -E 'ResumedActivity' || true")


def run(device) -> None:
    device.reset()
    device.launch()
    print(f"# api {shell('getprop ro.build.version.sdk')}", flush=True)

    # Shikimori needs a client id that the published builds do not carry, so it never reaches the browser.
    for name in ("AniList", "MyAnimeList"):
        def login(name=name):
            tab(device, "Library")
            device.tap("More options")
            device.tap("^Settings$")
            device.tap("^Tracking$")
            device.tap(f"^{name}$", wait=6)
            if device.package in resumed():
                raise AssertionError(f"the login did not open the browser: {resumed()}")
            device.back(wait=2)
            for _ in range(4):
                if device.package in resumed():
                    break
                device.back(wait=2)
            pid = shell(f"pidof {device.package} || true")
            device.shot(f"after-{name.lower()}")
            if not pid or device.package not in resumed():
                raise AssertionError(f"Back did not return to the app: {resumed()} pid={pid or 'none'}")

        step(device, name, login)
