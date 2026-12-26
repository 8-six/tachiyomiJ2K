#!/usr/bin/env bash
#
# check.sh - The checks of AGENTS.md before a push, with only the failures on screen.
#
# Usage: check.sh :module...
#   check.sh :feature:library :core:ui   -> tests, detekt and ktlint of both, then compiles :app
#
# The whole output stays in build/check.log. TIMEOUT is the limit in seconds, 600 by default.
#

set -euo pipefail
IFS=$'\n\t'

main() {
    local log=build/check.log
    local tasks=()
    local module
    local code=0

    if [[ $# -eq 0 ]]; then
        echo "usage: tools/check.sh :module..." >&2
        exit 2
    fi

    for module in "$@"; do
        tasks+=("${module}:unitTest" "${module}:typedDetekt" "${module}:ktlintCheck")
    done

    mkdir -p build
    timeout -k 20 "${TIMEOUT:-600}" ./gradlew --continue "${tasks[@]}" :app:compileDebugKotlin >"${log}" 2>&1 || code=$?
    grep -E '^e:|^w:|^> [^TR]|FAILED|^BUILD|\.kt:[0-9]+' "${log}" | sort -u | cut -c1-300 | head -60 || true
    echo "exit ${code}, full output in ${log}"
    exit "${code}"
}

main "$@"
