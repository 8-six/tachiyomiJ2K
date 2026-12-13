#!/usr/bin/env bash
# Runs before every push: ktlint, detekt, Android Lint (debug), the Compose stability check and
# the JVM tests of all modules. Affected-module detection is not cheap at this size, so it runs everything.
set -euo pipefail

./gradlew --quiet quality unitTest
