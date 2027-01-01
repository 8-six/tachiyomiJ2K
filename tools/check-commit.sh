#!/usr/bin/env bash
#
# check-commit.sh - tools/check.sh on a commit, in a copy of its own, where uncommitted work neither helps nor hinders.
#
# Usage: check-commit.sh text|quick|full [commit]
#
# The copy stays in build/check/copy, so the next check in it only redoes what changed.
#

set -euo pipefail
IFS=$'\n\t'

main() {
    local mode=$1
    local commit copy

    # A hook gets its repository through these variables, and the git commands in the copy would use it instead of theirs.
    # shellcheck disable=SC2046 # names of variables, one per line
    unset $(git rev-parse --local-env-vars)
    cd "$(dirname "${BASH_SOURCE[0]}")/.."

    commit="$(git rev-parse --verify "${2:-HEAD}^{commit}")"
    copy="${PWD}/build/check/copy"

    mkdir -p build/check
    exec 9>build/check/copy.lock
    flock 9

    if [[ "$(git -C "${copy}" rev-parse --show-toplevel 2>/dev/null)" != "${copy}" ]]; then
        git worktree prune
        git worktree add --quiet --detach "${copy}" "${commit}"
    fi

    git -C "${copy}" checkout --quiet --force --detach "${commit}"
    git -C "${copy}" clean -fdq

    # It names the Android SDK when ANDROID_HOME does not.
    if [[ -f local.properties ]]; then
        cp local.properties "${copy}/"
    fi

    cd "${copy}"
    tools/check.sh "${mode}" 9>&-
}

main "$@"
