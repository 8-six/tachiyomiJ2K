#!/usr/bin/env bash
#
# pre-push.sh - Run the static checks and the JVM tests before a push.
#
# Usage: pre-push.sh
#

set -euo pipefail
IFS=$'\n\t'

main() {
    ./gradlew --quiet quality unitTest
}

main "$@"
