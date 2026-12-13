#!/usr/bin/env bash
set -euo pipefail

./gradlew --quiet quality unitTest
