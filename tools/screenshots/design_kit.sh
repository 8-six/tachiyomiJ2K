#!/usr/bin/env bash
#
# design_kit.sh - Draw every color, text style and component of the app on one image, light and dark.
#
# Usage: design_kit.sh
#
# Run it from the root of a checkout. It records the images of DesignKitTest, and copies them to build/design-kit.
#

set -euo pipefail
IFS=$'\n\t'

readonly OUT=build/design-kit
readonly IMAGES=core/ui/src/test/screenshots/eu.kanade.tachiyomi.core.ui.screenshots.DesignKitTest

main() {
    ./gradlew :core:ui:testDebugUnitTest --tests '*DesignKitTest' \
        -Proborazzi.test.verify=false -Proborazzi.test.record=true

    mkdir -p "$OUT"
    cp "$IMAGES.kitLight.png" "$OUT/light.png"
    cp "$IMAGES.kitDark.png" "$OUT/dark.png"
    printf '%s\n' "$OUT/light.png" "$OUT/dark.png"
}

main "$@"
