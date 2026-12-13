#!/usr/bin/env bash
# Copies the per-ABI and universal APKs of <variant> to dist/ as tachi-<version>-<abi>.apk and
# writes dist/SHA256SUMS. Obtainium and the future in-app updater pick the asset by ABI in its name.
# Usage: collect-apks.sh <variant> <version>
set -euo pipefail

variant="$1"
version="$2"

mkdir -p dist

for apk in "app/build/outputs/apk/$variant"/*.apk; do
  abi=$(basename "$apk" .apk | sed -E "s/^app-//; s/-?$variant(-unsigned)?$//")
  cp "$apk" "dist/tachi-$version-${abi:-universal}.apk"
done

(cd dist && sha256sum ./*.apk > SHA256SUMS)
ls -l dist
