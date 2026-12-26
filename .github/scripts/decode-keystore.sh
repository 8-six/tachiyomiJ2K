#!/usr/bin/env bash
#
# decode-keystore.sh - Write the release keystore from repository secrets and export its path.
#
# Usage: decode-keystore.sh [--optional]
#   --optional  skip quietly when no secret is set (nightly falls back to the debug key)
#

set -euo pipefail
IFS=$'\n\t'

readonly SECRETS=(ANDROID_KEYSTORE_BASE64 ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD)

main() {
    local optional="${1:-}"
    local path="${RUNNER_TEMP}/release.jks"

    if [[ "${optional}" == "--optional" && -z "${ANDROID_KEYSTORE_BASE64:-}" ]]; then
        printf '::notice::No signing secrets: this build uses the debug key.\n'
        return 0
    fi

    check_secrets

    printf '%s' "${ANDROID_KEYSTORE_BASE64}" | base64 --decode >"${path}"
    printf 'ANDROID_KEYSTORE_PATH=%s\n' "${path}" >>"${GITHUB_ENV}"
}

check_secrets() {
    local name

    for name in "${SECRETS[@]}"; do
        if [[ -z "${!name:-}" ]]; then
            printf '::error::Repository secret %s is not set. See the project knowledge for CI and release setup.\n' "${name}"
            return 1
        fi
    done
}

main "$@"
