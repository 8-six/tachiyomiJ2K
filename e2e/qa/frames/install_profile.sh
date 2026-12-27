#!/usr/bin/env bash
# Does an install that carries the baseline profile (a .dm beside the APK) compile it at once?
# Argument: the folder with the nightly APK and its baselineProfiles folder, or a downloaded release with its .dm.
set -euo pipefail

if (($# != 1)); then
    echo "usage: $0 <folder with nightly APK and baseline profile>" >&2
    exit 2
fi
folder=${1%/}
[[ -n "$folder" ]] || folder=/
if [[ ! -d "$folder" ]]; then
    echo "error: not a directory: $1" >&2
    exit 1
fi

package=eu.kanade.tachiyomi.nightly
if [[ "$(adb shell getprop ro.boot.qemu)" != 1 && "${QA_ERASE:-}" != 1 ]]; then
    echo "error: this erases $package on a phone: set QA_ERASE=1 if nothing on it is worth keeping" >&2
    exit 1
fi
abi=$(adb shell getprop ro.product.cpu.abi)

shopt -s nullglob
apks=("$folder"/*"$abi"*.apk)
if ((${#apks[@]} == 0)); then
    echo "error: no $abi APK found in $folder" >&2
    exit 1
fi
if ((${#apks[@]} > 1)); then
    echo "error: expected one $abi APK in $folder, found: ${apks[*]}" >&2
    exit 1
fi
apk=${apks[0]}
if [[ ! -f "$apk" ]]; then
    echo "error: not a file: $apk" >&2
    exit 1
fi

profiles=()
labels=()
if [[ -d "$folder/baselineProfiles" ]]; then
    while IFS= read -r dm; do
        [[ -f "$dm" ]] || continue
        profiles+=("$dm")
        rel=${dm#"$folder"}
        labels+=("apk with dm from ${rel#/}")
    done < <(find "$folder/baselineProfiles" -type f -name 'app-universal-*.dm' | sort)
else
    for dm in "$folder"/tachi-*.dm; do
        [[ -f "$dm" ]] || continue
        profiles+=("$dm")
        labels+=("apk with dm from $(basename "$dm")")
    done
fi
if ((${#profiles[@]} == 0)); then
    if [[ -d "$folder/baselineProfiles" ]]; then
        pattern='baselineProfiles/**/app-universal-*.dm'
    else
        pattern='tachi-*.dm'
    fi
    echo "error: no baseline profile ($pattern) found in $folder" >&2
    exit 1
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
echo "# api $(adb shell getprop ro.build.version.sdk)"
adb shell settings put global hide_error_dialogs 1
cp "$apk" "$work/base.apk"

state() {
    echo "# $1:"
    adb shell dumpsys package dexopt | grep -A6 "\[$package\]" | head -8 || true
}

install() {
    local label=$1
    shift
    local run start end output
    for run in 1 2 3; do
        adb uninstall "$package" >/dev/null 2>&1 || true
        start=$(date +%s%3N)
        if ! output=$(adb "$@" 2>&1) || grep -q 'Failure' <<<"$output"; then
            printf '%s\n' "$output" >&2
            echo "error: $label run $run failed: adb $*" >&2
            return 1
        fi
        end=$(date +%s%3N)
        printf '%s\n' "$output" | tail -1
        echo "TIME $label run $run: $((end - start)) ms"
    done
    state "$label"
}

install "plain apk" install "$work/base.apk" || exit 1
# A build folder has baselineProfiles/<set>/app-universal-*.dm; a downloaded release has tachi-<label>.dm beside the APK.
for index in "${!profiles[@]}"; do
    cp "${profiles[$index]}" "$work/base.dm"
    install "${labels[$index]}" install-multiple "$work/base.apk" "$work/base.dm" || exit 1
done
