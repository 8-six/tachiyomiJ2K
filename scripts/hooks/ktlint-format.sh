#!/usr/bin/env bash
# Formats only the staged Kotlin files given as arguments. ktlint-gradle reads the
# internalKtlintGitFilter property, the same one its own generated git hook uses.
set -euo pipefail

if [[ $# -eq 0 ]]; then
  exit 0
fi

files=$(printf '%s\n' "$@")
./gradlew --quiet ktlintFormat "-PinternalKtlintGitFilter=$files"
