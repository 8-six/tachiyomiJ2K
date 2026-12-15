#!/usr/bin/env bash
#
# release-notes.sh - Print Markdown release notes from the Conventional Commits in a git range.
#
# Usage: release-notes.sh <git-range>
#   release-notes.sh v1.1.0..v1.2.0
#

set -euo pipefail
IFS=$'\n\t'

main() {
    local range="$1"

    print_section "${range}" "Breaking changes" '^[a-z]+(\([^)]*\))?!: '
    print_section "${range}" "Features" '^feat(\([^)]*\))?: '
    print_section "${range}" "Fixes" '^fix(\([^)]*\))?: '
    print_section "${range}" "Performance" '^perf(\([^)]*\))?: '
    print_section "${range}" "Other changes" '^(refactor|build|ci|docs|test|chore|style|revert)(\([^)]*\))?: '
}

print_section() {
    local range="$1"
    local title="$2"
    local pattern="$3"
    local lines

    lines="$(git log --no-merges --format='%s (%h)' "${range}" | grep -E "${pattern}" || true)"

    if [[ -z "${lines}" ]]; then
        return 0
    fi

    printf '### %s\n\n' "${title}"
    sed -E 's/^[a-z]+(\([^)]*\))?!?: /- /' <<<"${lines}"
    printf '\n'
}

main "$@"
