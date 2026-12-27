"""The five worst frames of the journeys b and c, one line each, from the traces of trace.py.

python3 e2e/qa/phone/worst_frames.py <folder with b.pftrace and c.pftrace> b c

TRACE_PROCESSOR is the path of Perfetto's `trace_processor` Python script.
"""
import csv
import io
import os
import subprocess
import sys


def q(trace, sql):
    out = subprocess.run([sys.executable, "-I", os.environ["TRACE_PROCESSOR"], "-Q", sql, trace], capture_output=True, text=True, timeout=120)
    if out.returncode: raise SystemExit(out.stderr[-800:])
    return list(csv.DictReader(io.StringIO(out.stdout)))

PKG = os.environ.get("TACHI_QA_PACKAGE", "eu.kanade.tachiyomi.nightly")
if PKG not in ("eu.kanade.tachiyomi.nightly", "eu.kanade.tachiyomi.debug"):
    sys.exit("Use the Nightly or the optimized Tracing test package")
for key in sys.argv[2:]:
    t = f"{sys.argv[1]}/{key}.pftrace"
    p = q(t, f"select upid from process where name='{PKG}' order by upid desc limit 1")[0]["upid"]
    main = q(t, f"select utid from thread where upid={p} and is_main_thread=1")[0]["utid"]
    taps = [int(r["ts"]) for r in q(t, f"select s.ts from slice s join thread_track tt on s.track_id=tt.id where tt.utid={main} and s.name like 'deliverInputEvent%' order by s.ts")]
    groups = []
    for ts in taps:
        if not groups or ts - groups[-1] > 8e8: groups.append(ts)
    frames = q(t, f"select s.id, s.ts, s.dur from slice s join thread_track tt on s.track_id=tt.id where tt.utid={main} and s.name like 'Choreographer#doFrame%' and s.depth=0 order by s.dur desc limit 5")
    print(f"== {key}")
    for f in frames:
        a, b = int(f["ts"]), int(f["ts"]) + int(f["dur"]); i = f["id"]
        n = sum(1 for g in groups if g <= a)
        st = {r["s"]: float(r["ms"]) for r in q(t, f"select case when state='Running' then 'exec' when state in ('R','R+') then 'cpu' else 'sleep' end s, sum(min(ts+dur,{b})-max(ts,{a}))/1e6 ms from thread_state where utid={main} and ts<{b} and ts+dur>{a} group by 1")}
        sl = {r["name"]: float(r["ms"]) for r in q(t, f"""select case when name like 'relayoutWindow%' then 'relayoutWindow' else name end name, sum(dur)/1e6 ms from descendant_slice({i})
              where name in ('AndroidOwner:measureAndLayout','Compose:recompose','Compose:applyChanges','Compose:onRemembered','Compose:insertMovableContent','postAndWait') or name like 'relayoutWindow%' group by 1""")}
        print(f"{(b-a)/1e6:.0f} ms rep {max(n-1,0)//2+1} {'open' if n%2 else 'back'} +{(a-groups[n-1])/1e6 if n else 0:.0f} | exec {st.get('exec',0):.0f} sleep {st.get('sleep',0):.0f} cpu {st.get('cpu',0):.0f} | " + ", ".join(f"{k.split(':')[-1]} {v:.1f}" for k, v in sorted(sl.items(), key=lambda x: -x[1])))
