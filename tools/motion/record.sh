#!/usr/bin/env bash
#
# record.sh - Record how the app moves: one GIF for each page, with its actions one after the other.
#
# Usage: record.sh [page...]
#   record.sh                      -> every page
#   record.sh Recents Library      -> what RecentsMotionTest and LibraryMotionTest record
#
# Run it from the root of a checkout. The GIFs go to build/motion. A page whose script fails, because the app has
# changed, still gets a GIF up to that point. Needs Pillow (`pip install pillow`).
# The scripts of the pages are in app/src/test/kotlin/eu/kanade/tachiyomi/motion.
#

set -euo pipefail
IFS=$'\n\t'

readonly OUT=build/motion

main() {
    local pages=("$@")
    local filters=()
    local page
    local status=0

    [[ ${#pages[@]} -gt 0 ]] || pages=('*')

    for page in "${pages[@]}"; do
        filters+=(--tests "eu.kanade.tachiyomi.motion.${page}MotionTest")
    done

    rm -rf "$OUT/frames"
    ./gradlew :app:testDebugUnitTest "${filters[@]}" -Ptachi.motion.output="$PWD/$OUT/frames" || status=$?
    python3 tools/motion/gif.py "$OUT/frames" --out "$OUT"
    exit "$status"
}

main "$@"
