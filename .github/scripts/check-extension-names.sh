#!/usr/bin/env bash
#
# check-extension-names.sh - Fail when R8 renamed a private member that extensions reach by reflection.
#
# Usage: check-extension-names.sh <apk>...

set -euo pipefail
IFS=$'\n\t'

# The field behind HttpSource.headers, which MangaDex sets.
readonly NAMES=("headers\$delegate")

main() {
    local apk
    local name
    local status=0

    for apk in "$@"; do
        for name in "${NAMES[@]}"; do
            if [ "$(unzip -p "${apk}" 'classes*.dex' | grep -acF -- "${name}")" -eq 0 ]; then
                echo "::error::${name} is not in ${apk}: extensions that read it do not load"
                status=1
            fi
        done
    done

    return "${status}"
}

main "$@"
