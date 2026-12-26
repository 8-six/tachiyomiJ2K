"""Runs QA scenarios on the test phone at its own resolution. Captures stay in this folder."""
import sys, time
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(REPO / "e2e/qa"))
import device as dev
import run as runner
from bridge import shell

dev.SCREEN = (720, 1600, 280)

def size(self, width, height, density):  # The phone keeps its own screen.
    self.width, self.height = width, height

def restore(self):
    self.slow(1)
    self.rotate(False)
    self.dark(True)
    self.size(*dev.SCREEN)
    shell("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton")

def reset(self):
    shell(f"pm clear {self.package}")
    shell(f"pm grant {self.package} android.permission.POST_NOTIFICATIONS")
    shell(f"cmd locale set-app-locales {self.package} --user 0 --locales en-US")

start_app = dev.Device.launch

def launch(self):  # pm clear can drop the app's language after it was set: set it at each start.
    shell(f"cmd locale set-app-locales {self.package} --user 0 --locales en-US")
    return start_app(self)

dev.Device.size, dev.Device.restore, dev.Device.reset, dev.Device.launch = size, restore, reset, launch
out = Path(sys.argv[1]).resolve()
for name in sys.argv[2:]:
    start = time.time()
    result, crash, _ = runner.run(REPO / "e2e/qa/scenarios" / f"{name}.py", out)
    print(f"{name}\t{result}\t{crash}\t{time.time() - start:.0f}s", flush=True)
