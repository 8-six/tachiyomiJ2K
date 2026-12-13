#!/usr/bin/env bash
# Prints Markdown release notes for the commits in <range>, grouped by Conventional Commits type.
# Usage: release-notes.sh <git-range>
set -euo pipefail

range="$1"

section() {
  local title="$1" pattern="$2" lines
  lines=$(git log --no-merges --format='%s (%h)' "$range" | grep -E "$pattern" || true)

  if [[ -n "$lines" ]]; then
    printf '### %s\n\n' "$title"
    sed -E 's/^[a-z]+(\([^)]*\))?!?: /- /' <<< "$lines"
    printf '\n'
  fi
}

section "Breaking changes" '^[a-z]+(\([^)]*\))?!: '
section "Features" '^feat(\([^)]*\))?: '
section "Fixes" '^fix(\([^)]*\))?: '
section "Performance" '^perf(\([^)]*\))?: '
section "Other changes" '^(refactor|build|ci|docs|test|chore|style|revert)(\([^)]*\))?: '
