#!/bin/bash
# install_latest.sh <adb serial>: installs the published nightly over the app, with its compile profile. Keeps data.
set -euo pipefail
S=${QA_OUT:-/tmp/qa}
adb=${QA_ADB:-adb}
repo=8-six/tachiyomiJ2K
release=$(gh api "repos/$repo/releases/tags/tachi-nightly")
commit=$(python3 -I -c 'import json,sys;print(json.load(sys.stdin)["target_commitish"][:8])' <<<"$release")
dir=$S/apk/$commit
mkdir -p "$dir"
python3 -I -c 'import json,sys
for a in json.load(sys.stdin)["assets"]:
    if a["name"].endswith("arm64-v8a.apk"): print(a["id"], "base.apk")
    if a["name"].endswith(".dm"): print(a["id"], "base.dm")' <<<"$release" | while read -r id name; do
    [[ -s $dir/$name ]] && continue
    # A download cut short must not be taken for the whole file next time.
    gh api -H 'Accept: application/octet-stream' "repos/$repo/releases/assets/$id" >"$dir/$name.part"
    mv "$dir/$name.part" "$dir/$name"
done
timeout 180 "$adb" -s "$1" install-multiple -r "$dir/base.apk" "$dir/base.dm"
echo "installed $commit on $1"
