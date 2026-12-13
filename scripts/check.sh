#!/usr/bin/env bash
# The checks to run before every commit: formatting, lint, assemble the dev debug build, JVM unit tests.
#   scripts/check.sh
set -euo pipefail
cd "$(dirname "$0")/.."
exec ./gradlew lintKotlin :app:assembleDevDebug :app:testDevDebugUnitTest --build-cache
