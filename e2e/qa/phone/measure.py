"""Frame figures of the main journeys. Taps by position on a 720x1600 screen: no screen dump while measuring."""
import re, sys, time
sys.path.insert(0, str(__import__("pathlib").Path(__file__).resolve().parents[1]))
import device as dev
from bridge import shell

X = "eu.kanade.tachiyomi.nightly"
d = dev.Device.__new__(dev.Device); d.width, d.height = 720, 1600
d.activity = X + "/eu.kanade.tachiyomi.ui.main.MainActivity"
LIB, REC, BRO = (120, 1463), (360, 1463), (600, 1463)

def on(command, pause=0.0):
    shell(command, timeout=60); time.sleep(pause)

def tap(point, pause=2.5):
    on(f"input tap {point[0]} {point[1]}", pause)

def home():
    on(f"am force-stop {X}; am start -W -n {d.activity}", 2); tap(LIB, 3)

def stats():
    text = shell(f"dumpsys gfxinfo {X}")
    get = lambda pattern: re.search(pattern, text).group(1)
    histogram = re.search(r"HISTOGRAM: (.*)", text).group(1)
    worst = max((int(ms) for ms, n in re.findall(r"(\d+)ms=(\d+)", histogram) if int(n)), default=0)
    return [get(r"Total frames rendered: (\d+)"), get(r"Janky frames: (\d+ \([\d.]+%\))"),
            *[get(rf"\b{p}th percentile: (\d+)ms") for p in (50, 90, 95, 99)], str(worst)]

def journey(name, setup, action, reps=5):
    import os
    if os.environ.get("ONLY") and name[0] not in os.environ["ONLY"]: return
    setup()
    for rep in range(1, reps + 1):
        on(f"dumpsys gfxinfo {X} reset >/dev/null")
        on(action)
        print("\t".join([name, str(rep), *stats()]), flush=True)

def source():
    home(); tap(BRO, 3)
    point = d.find("^Local source$")
    tap(point, 4)

def details():
    home(); tap(d.find("^Blue Harbor($|,)"), 4)

FAB = (588, 1438)
def reader():
    details(); tap(FAB, 4)

cover = None
def library():
    global cover
    home(); cover = d.find("^Blue Harbor($|,)")

library()
print("journey\trep\tframes\tjanky\tp50\tp90\tp95\tp99\tworst")
journey("a library idle 10s", home, "sleep 10")
journey("b library-details-back", home, f"input tap {cover[0]} {cover[1]}; sleep 2; input keyevent 4; sleep 2")
journey("c details-reader-exit", details, f"input tap {FAB[0]} {FAB[1]}; sleep 3; input keyevent 4; sleep 2")
journey("d 15 pages", reader, "for i in $(seq 15); do input swipe 100 800 620 800 150; sleep 0.7; done; sleep 1")
journey("e source list scroll", source, "for i in $(seq 6); do input swipe 360 1200 360 400 200; sleep 0.6; done; "
        "for i in $(seq 6); do input swipe 360 400 360 1200 200; sleep 0.6; done; sleep 1")
journey("f tabs", home, "; ".join(f"input tap {x} {y}; sleep 0.8" for _ in range(5) for x, y in (REC, BRO, LIB)))
print("temperature", shell("dumpsys battery | grep temperature; dumpsys thermalservice | grep -m1 'Thermal Status'; dumpsys battery | grep level"))
