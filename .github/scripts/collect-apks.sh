#!/usr/bin/env bash
#
# collect-apks.sh - Copy the APKs of one build type to dist/ with their published names.
#
# Usage: collect-apks.sh <build-type> <label>
#   collect-apks.sh release v1.2.0               -> tachi-v1.2.0-arm64-v8a.apk ... tachi-v1.2.0-universal.apk
#   collect-apks.sh nightly nightly-20261215-abc1234
#

set -euo pipefail
IFS=$'\n\t'

readonly APP_NAME="tachi"

main() {
    local build_type="$1"
    local label="$2"
    local apk

    mkdir -p dist

    for apk in "app/build/outputs/apk/${build_type}"/*.apk; do
        cp "${apk}" "dist/$(published_name "${apk}" "${build_type}" "${label}")"
    done

    (cd dist && sha256sum ./*.apk >SHA256SUMS)
    ls -l dist
}

published_name() {
    local apk="$1"
    local build_type="$2"
    local label="$3"
    local abi

    abi="$(basename "${apk}" .apk | sed -E "s/^app-//; s/-?${build_type}(-unsigned)?$//")"

    printf '%s-%s-%s.apk\n' "${APP_NAME}" "${label}" "${abi:-universal}"
}

main "$@"
