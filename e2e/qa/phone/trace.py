"""Perfetto and simpleperf of the journeys b and c of measure.py, recorded apart from the figures. ONLY=b picks one."""

import measure
from bridge import adb, shell

TRACE = "/data/misc/perfetto-traces/qa.pftrace"
SAMPLES = "/data/local/tmp/qa.perf"

measure.OUT.mkdir(parents=True, exist_ok=True)
for key, prepare, seconds in (("b", measure.open_details, 24), ("c", measure.open_reader, 29)):
    if not measure.chosen(key):
        continue
    command = "; ".join([prepare()] * 5)
    shell(f"perfetto -o {TRACE} -t {seconds}s -b 96mb --background "
          f"sched freq idle am wm gfx view dalvik input res -a {measure.PACKAGE} >/dev/null")
    # The file is whole only once the recording has ended.
    shell(f"sleep 1; {command}; sleep 6", timeout=90)
    adb("pull", TRACE, str(measure.OUT / f"{key}.pftrace"), timeout=120)

    command = "; ".join([prepare()] * 5)
    pid = shell(f"pidof {measure.PACKAGE}").split()[0]
    shell(f"(simpleperf record -p {pid} -g -f 1000 --duration {seconds} -o {SAMPLES} >/data/local/tmp/qa.log 2>&1 &)")
    shell(f"sleep 2; {command}; sleep 8", timeout=90)
    for name, flags in (("self", ""), ("children", "--children")):
        text = shell(f"simpleperf report -i {SAMPLES} --sort comm,symbol {flags} 2>/dev/null | head -400", timeout=90)
        (measure.OUT / f"{key}-{name}.txt").write_text(text)
    print("done", key, shell("tail -2 /data/local/tmp/qa.log"), flush=True)
print(f"in {measure.OUT}")
