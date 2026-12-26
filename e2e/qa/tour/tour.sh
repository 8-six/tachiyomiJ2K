#!/bin/bash
# tour.sh <adb serial> <steps file> <output folder>: runs the steps inside the phone and downloads the result once.
# Needs ANDROID_JAR (platform 34) and R8_JAR. TACHI_QA_PACKAGE can select the synthetic Debug install.
set -euo pipefail
here=$(dirname "$(realpath "$0")")
serial=$1 steps=$2 out=$3
package=${TACHI_QA_PACKAGE:-eu.kanade.tachiyomi.nightly}
case "$package" in
eu.kanade.tachiyomi.debug | eu.kanade.tachiyomi.nightly) ;;
*)
    echo "Use a Debug or Nightly test package" >&2
    exit 2
    ;;
esac
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac -nowarn --release 11 -cp "$ANDROID_JAR" -d "$work" "$here/Tour.java"
java -cp "$R8_JAR" com.android.tools.r8.D8 --min-api 29 --lib "$ANDROID_JAR" --output "$work" "$work"/*.class
adb -s "$serial" push "$work/classes.dex" /data/local/tmp/tour.dex
adb -s "$serial" push "$steps" /data/local/tmp/tour.steps
scale=$(adb -s "$serial" shell wm density | awk 'END { print $NF / 160 }')
adb -s "$serial" shell "rm -rf /data/local/tmp/tour; CLASSPATH=/data/local/tmp/tour.dex app_process / Tour /data/local/tmp/tour.steps /data/local/tmp/tour $scale $package"
mkdir -p "$out"
adb -s "$serial" exec-out "cd /data/local/tmp/tour && tar cf - ." | tar xf - -C "$out"
grep -E 'FAIL|^TOTAL ' "$out/log.txt"
grep -q '^TOTAL ' "$out/log.txt"
if grep -q $'\tFAIL ' "$out/log.txt"; then
    exit 1
fi
