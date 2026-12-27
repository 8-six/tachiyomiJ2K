"""Clears the nightly and puts the synthetic library back, in seconds after the first time."""

import os
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import seed  # noqa: E402
from device import NIGHTLY, Device  # noqa: E402

start = time.time()
seed.seed(Device(Path(os.environ.get("QA_OUT", "/tmp/qa")) / "restore", package=NIGHTLY))
print(f"seeded in {time.time() - start:.0f}s")
