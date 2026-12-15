#!/usr/bin/env bash
#
# ktlint-format.sh - Format the staged Kotlin files. prek passes them as arguments.
#
# Usage: ktlint-format.sh <file>...
#

set -euo pipefail
IFS=$'\n\t'

main() {
    local files

    if [[ $# -eq 0 ]]; then
        return 0
    fi

    files="$(printf '%s\n' "$@")"

    # internalKtlintGitFilter is the property ktlint-gradle's own git hook uses to limit the files.
    ./gradlew --quiet ktlintFormat "-PinternalKtlintGitFilter=${files}"
}

main "$@"
