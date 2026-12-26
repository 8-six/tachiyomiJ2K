"""Perfetto and simpleperf of the two worst journeys, recorded apart from the figures."""
import sys, time
sys.argv = ["x"]
src = open(__import__("pathlib").Path(__file__).with_name("measure.py")).read().split("cover = None")[0]
exec(src)
from bridge import adb
home(); cover = d.find("^Blue Harbor($|,)")
B = f"input tap {cover[0]} {cover[1]}; sleep 2; input keyevent 4; sleep 2; "
C = f"input tap {FAB[0]} {FAB[1]}; sleep 3; input keyevent 4; sleep 2; "
import os
for key, setup, action, seconds in [j for j in (("b", home, B, 24), ("c", details, C, 29)) if j[0] in os.environ.get("ONLY", "bc")]:
    setup()
    on(f"perfetto -o /data/misc/perfetto-traces/{key}.pftrace -t {seconds}s -b 96mb --background "
       f"sched freq idle am wm gfx view dalvik input res -a {X} >/dev/null", 1)
    on(action * 5, 4)
    on(f"cp /data/misc/perfetto-traces/{key}.pftrace /data/local/tmp/; chmod 644 /data/local/tmp/{key}.pftrace")
    adb("pull", f"/data/local/tmp/{key}.pftrace", f"{key}.pftrace", timeout=120)
    setup()
    pid = shell(f"pidof {X}")
    on(f"(simpleperf record -p {pid} -g -f 1000 --duration {seconds} -o /data/local/tmp/{key}.perf >/data/local/tmp/{key}.log 2>&1 &)", 2)
    on(action * 5, 8)
    for name, flags in (("self", ""), ("children", "--children")):
        text = shell(f"simpleperf report -i /data/local/tmp/{key}.perf --sort comm,symbol {flags} 2>/dev/null | head -400", timeout=90)
        open(f"{key}-{name}.txt", "w").write(text)
    print("done", key, shell(f"tail -2 /data/local/tmp/{key}.log"), flush=True)
