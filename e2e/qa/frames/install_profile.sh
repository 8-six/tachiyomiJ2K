#!/usr/bin/env bash
# Does an install that carries the baseline profile (a .dm beside the APK) compile it at once?
# Argument: the folder with the x86_64 APK and its baselineProfiles folder.
set -uo pipefail

apk=$(ls "$1"/*x86_64*.apk)
package=eu.kanade.tachiyomi.nightly
work=$(mktemp -d)
echo "# api $(adb shell getprop ro.build.version.sdk)"
adb shell settings put global hide_error_dialogs 1
cp "$apk" "$work/base.apk"

state() {
    echo "# $1:"
    adb shell dumpsys package dexopt | grep -A6 "\[$package\]" | head -8
}

install() {
    local label=$1
    shift
    for run in 1 2 3; do
        adb uninstall "$package" >/dev/null 2>&1 || true
        local start end
        start=$(date +%s%3N)
        adb "$@" 2>&1 | tail -1
        end=$(date +%s%3N)
        echo "TIME $label run $run: $((end - start)) ms"
    done
    state "$label"
}

install "plain apk" install "$work/base.apk"
for dm in $(find "$1/baselineProfiles" -name "*x86_64*.dm" | sort); do
    set=$(basename "$(dirname "$dm")")
    cp "$dm" "$work/base.dm"
    install "apk with dm from baselineProfiles/$set" install-multiple "$work/base.apk" "$work/base.dm"
done
