"""One-off navigation on the test phone: python3 ui.py 'tap:^Browse$' 'shot:browse' 'back' ..."""
import re, sys, time
from pathlib import Path
import os
OUT = Path(os.environ.get("QA_OUT", "/tmp/qa"))
sys.path.insert(0, str(__import__("pathlib").Path(__file__).resolve().parents[1]))
import device as dev
from bridge import shell, adb

d = dev.Device.__new__(dev.Device)
d.package = "eu.kanade.tachiyomi.nightly"
d.activity = d.package + "/eu.kanade.tachiyomi.ui.main.MainActivity"
d.width, d.height = 720, 1600
d.count, d.out = 0, OUT / "audit"
shots = OUT / "audit"
shots.mkdir(parents=True, exist_ok=True)
for step in sys.argv[1:]:
    verb, _, arg = step.partition(":")
    try:
        if verb == "tap": d.tap(arg, wait=2)
        elif verb == "hold": d.tap(arg, wait=2, hold=True)
        elif verb == "at": d.tap_at(*map(int, arg.split(",")), wait=2)
        elif verb == "up": d.swipe(360, 1200, 360, 500, ms=250, wait=1.5)
        elif verb == "down": d.swipe(360, 500, 360, 1200, ms=250, wait=1.5)
        elif verb == "swipe": d.swipe(*map(int, arg.split(",")), ms=300, wait=1.5)
        elif verb == "back": d.back(wait=1.5)
        elif verb == "shot": (shots / (arg + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))
        elif verb == "sh": print(shell(arg))
        elif verb == "start": shell("am force-stop " + d.package); d.launch()
        elif verb == "wait": time.sleep(float(arg))
        elif verb == "ls": print([ (n.get("text") or n.get("content-desc")) for n in d.nodes() if n.get("text") or n.get("content-desc")])
    except Exception as error:
        print("failed", step, type(error).__name__, error)
