#!/usr/bin/env bash
# Generates the app's baseline and startup profiles on the one connected emulator, with synthetic series.
# The rules are per method, so an emulator is fine; its timings say nothing about a phone.
set -euo pipefail

fixtures=$(mktemp -d)
python3 - "$fixtures" <<'PY'
import shutil
import sys
from pathlib import Path

sys.path.insert(0, "e2e/qa")
import fixtures

root = Path(sys.argv[1])
fixtures.build(root)
# Enough works that the library and the local source scroll; the names sort last, so the added ones stay on screen.
for number in range(1, 31):
    shutil.copytree(root / "Quiet Sea", root / f"Zinc Shelf {number:02}")
PY

adb root
adb wait-for-device
# A slow first boot raises "isn't responding" dialogs from the system, which cover the app.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
sleep 30
adb shell rm -rf /data/local/tmp/tachi-fixtures
adb push "$fixtures" /data/local/tmp/tachi-fixtures >/dev/null

arguments=(-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR)
# JOURNEY names one test of the generator, for a quick check before the full run.
if [ -n "${JOURNEY:-}" ]; then
    arguments+=("-Pandroid.testInstrumentationRunnerArguments.class=eu.kanade.tachiyomi.benchmark.BaselineProfileGenerator#$JOURNEY")
fi

if ! ./gradlew :app:generateBaselineProfile "${arguments[@]}"; then
    # The report stays on the runner, so the reason and what was on screen go to the log.
    find benchmark/build/outputs -name 'TEST-*.xml' -exec grep -h -A12 '<failure' {} + | head -60 || true
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null || true
    adb shell cat /sdcard/ui.xml | grep -oE '(text|content-desc)="[^"]+"' | head -60 || true
    adb shell ls -laZ /data/data/eu.kanade.tachiyomi/files/local | head -8 || true
    adb logcat -d | grep -E 'AndroidRuntime|avc: +denied.*tachiyomi|EACCES|Permission denied' | tail -30 || true
    # The plugin merges nothing after a failed test, so the rules of the journeys that passed are merged here.
    out=app/src/main/generated/baselineProfiles
    for kind in baseline startup; do
        find benchmark/build -name "*-$kind-prof*.txt" -exec awk 1 {} + | sort -u >"$out/$kind-prof.txt"
    done
    wc -l "$out"/*.txt
    test -s "$out/baseline-prof.txt"
fi
