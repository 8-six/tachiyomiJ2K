#!/usr/bin/env bash
#
# font_check.sh - Show every text that ignores Settings > Appearance > Font.
#
# Usage: font_check.sh <output-folder> [module...]
#   font_check.sh build/font-check                    -> every module, some 10 minutes
#   font_check.sh build/font-check :feature:browse    -> that module alone
#
# It records the last commit in a worktree of its own, with the rounded font as the default and every letter of it
# drawn as a box. On the sheets, a text that can still be read does not follow the setting. Nothing in the checkout
# changes, and the worktree is removed at the end.
#

set -euo pipefail
IFS=$'\n\t'

readonly TOOLS="tools/screenshots"
readonly THEME="core/designsystem/src/main/kotlin/eu/kanade/tachiyomi/core/designsystem/theme/Theme.kt"
readonly FONT="core/designsystem/src/main/res/font/nunito_variable.ttf"

copy=""

clean_up() {
    if [[ -n "$copy" ]]; then
        git worktree remove --force "$copy"
    fi
}

main() {
    local out
    local tools

    if [[ $# -eq 0 ]]; then
        echo "Usage: font_check.sh <output-folder> [module...]" >&2
        return 2
    fi

    mkdir -p "$1"
    out="$(cd "$1" && pwd)"
    tools="$(cd "$TOOLS" && pwd)"
    shift

    copy="$(mktemp -d)/tachi-font-check"
    trap clean_up EXIT
    git worktree add --quiet --detach "$copy" HEAD

    if [[ -f local.properties ]]; then
        cp local.properties "$copy/"
    fi

    cd "$copy"
    python3 "$tools/box_font.py" "$FONT"
    sed -i 's/font: ThemeFont = ThemeFont\.SYSTEM/font: ThemeFont = ThemeFont.ROUNDED/' "$THEME"

    # The few tests that measure real letters fail with boxes; the images are recorded all the same.
    "$tools/record.sh" "$@" || echo "Some tests failed, as those that measure text do with this font." >&2

    python3 "$tools/contact_sheet.py" --changed --match Light --out "$out"
    cd - >/dev/null
}

main "$@"
