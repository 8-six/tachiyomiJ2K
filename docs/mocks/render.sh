#!/usr/bin/env bash
#
# render.sh - Draw the mockups of this folder as pictures in build/mocks.
#
# Usage: docs/mocks/render.sh RecentsMockTest [RecentsMockTest ...]
#   The files are copied into the tests of :core:ui, whose components they use, and taken out again at the end.
#

set -euo pipefail
IFS=$'\n\t'

ROOT="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
TESTS="${ROOT}/core/ui/src/test/kotlin/eu/kanade/tachiyomi/core/ui/components"
COPIES=()

clean() {
    ((${#COPIES[@]} == 0)) || rm -f -- "${COPIES[@]}"
}

main() {
    local file name target
    local filters=()

    if (($# == 0)); then
        echo "render.sh: name at least one *MockTest of docs/mocks" >&2
        exit 1
    fi

    trap clean EXIT

    for file in "${ROOT}"/docs/mocks/*.kt; do
        target="${TESTS}/$(basename "${file}")"
        COPIES+=("${target}")
        cp -- "${file}" "${target}"
    done

    for name in "$@"; do
        filters+=(--tests "*${name}")
    done

    "${ROOT}/gradlew" -p "${ROOT}" --console=plain :core:ui:recordRoborazziDebug "${filters[@]}"
    echo "Pictures in build/mocks"
}

main "$@"
