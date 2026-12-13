#!/usr/bin/env bash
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
