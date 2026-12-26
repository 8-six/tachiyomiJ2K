"""Clears the app on the test phone and puts the synthetic library back, in seconds after the first time."""
import sys, time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import device as dev
import seed
from bridge import shell

d = dev.Device.__new__(dev.Device)
d.package = dev.NIGHTLY
d.activity = d.package + "/eu.kanade.tachiyomi.ui.main.MainActivity"
d.width, d.height = 720, 1600

def reset():
    shell(f"pm clear {d.package}")
    shell(f"pm grant {d.package} android.permission.POST_NOTIFICATIONS")
    shell(f"cmd locale set-app-locales {d.package} --user 0 --locales en-US")

d.reset = reset
start = time.time()
seed.seed(d)
print(f"seeded in {time.time() - start:.0f}s")
