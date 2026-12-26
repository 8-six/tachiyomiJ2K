#!/usr/bin/env bash
#
# record.sh - Record the Roborazzi images of the modules given, or of every module that has some.
#
# Usage: record.sh [module...]
#   record.sh                      -> every module with a src/test/screenshots folder
#   record.sh :feature:browse      -> that module alone
#
# Run it from the root of a checkout. The unit tests of the modules run with it, and fail it as usual.
#

set -euo pipefail
IFS=$'\n\t'

main() {
    local modules=("$@")
    local tasks=()
    local folder
    local module

    if [[ ${#modules[@]} -eq 0 ]]; then
        while IFS= read -r folder; do
            folder="${folder%/src/test/screenshots}"
            modules+=(":${folder//\//:}")
        done < <(git -c core.quotePath=false ls-files '*/src/test/screenshots/*.png' | sed 's|/[^/]*$||' | sort -u)
    fi

    for module in "${modules[@]}"; do
        tasks+=("${module}:recordRoborazziDebug")
    done

    ./gradlew --continue --max-workers=2 "${tasks[@]}" \
        -Proborazzi.test.verify=false -Proborazzi.test.record=true
}

main "$@"
