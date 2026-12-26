"""The same screens of J2K 1.8.1 and Tachi, each as a capture and its bounds, to measure in dp."""

import sys
import time
import urllib.request

sys.path.insert(0, "e2e/qa/frames")

import compare  # noqa: E402
from bridge import adb, shell  # noqa: E402
from device import Device  # noqa: E402
from fixtures import step  # noqa: E402

NAVIGATION = "cmd overlay enable-exclusive --category com.android.internal.systemui.navbar."


def keep(device, name: str) -> None:
    time.sleep(1)
    device.shot(name)
    device.tree(name)


def nudge(device) -> None:
    """Scrolls just far enough for the big title to collapse."""
    device.swipe(0.500, 0.625, 0.500, 0.375, ms=600, wait=2)


def screens(device) -> None:
    for tab in ("Library", "Recents", "Browse"):

        def capture(tab=tab):
            compare.restart(device)
            device.tap(f"^{tab}$", wait=3)
            keep(device, f"{tab}-expanded")
            nudge(device)
            keep(device, f"{tab}-collapsed")

        step(device, tab, capture)

    def details():
        compare.restart(device)
        device.tap("^Library$", wait=3)
        device.tap(compare.BLUE, wait=5)
        keep(device, "details-folded")
        device.tap("A synthetic series", wait=3)
        keep(device, "details-unfolded")
        device.swipe(0.500, 0.750, 0.500, 0.312, ms=600, wait=2)
        keep(device, "details-scrolled")

    step(device, "details", details)

    def settings():
        compare.restart(device)
        device.tap("^Library$", wait=3)
        if device.find("^Settings$") is None:
            device.tap("More options|^More$", wait=2)
        device.tap("^Settings$", wait=4)
        keep(device, "settings-expanded")
        nudge(device)
        keep(device, "settings-collapsed")
        device.swipe(0.500, 0.312, 0.500, 0.688, wait=2)
        device.tap("^Read(ing|er)$", wait=4)
        keep(device, "settings-reading")

    step(device, "settings", settings)


def run(nightly) -> None:
    adb("root")
    adb("wait-for-device")
    shell("settings put secure immersive_mode_confirmations confirmed")
    apk = compare.OUT / "j2k.apk"
    urllib.request.urlretrieve(compare.J2K_APK, apk)
    adb("install", "-r", str(apk), timeout=300)
    series = compare.OUT / "local"
    compare.build_fixtures(series)
    apps = []
    for name, package, folder in (
        ("j2k", compare.J2K, "/sdcard/TachiyomiJ2K/local"),
        ("tachi", compare.TACHI, f"/data/data/{compare.TACHI}/files/local"),
    ):
        device = Device(nightly.out / name, package=package)
        device.reset()
        device.launch()
        compare.seed(package, folder, series)
        if package == compare.J2K:
            shell(f"appops set {package} MANAGE_EXTERNAL_STORAGE allow")
        compare.fill_library(device)
        apps.append(device)

    for bar in ("threebutton", "gestural"):
        shell(NAVIGATION + bar)
        time.sleep(3)
        for device in apps:
            folder = device.out / bar
            folder.mkdir(exist_ok=True)
            screens(Device(folder, package=device.package))

    shell(NAVIGATION + "threebutton")
