#!/usr/bin/env bash
# internalKtlintGitFilter is the property ktlint-gradle's own git hook uses to limit the files.
set -euo pipefail

if [[ $# -eq 0 ]]; then
  exit 0
fi

files=$(printf '%s\n' "$@")
./gradlew --quiet ktlintFormat "-PinternalKtlintGitFilter=$files"
