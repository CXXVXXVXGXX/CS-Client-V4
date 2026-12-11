#!/usr/bin/env bash
# Creates platform/mc_<version>/build.gradle for every version in gradle/versions.gradle.
set -euo pipefail
cd "$(dirname "$0")/.."
tpl=gradle/mc-module.gradle.template
grep -oE '\[v: "[^"]+", +j: [0-9]+' gradle/versions.gradle | while read -r line; do
  ver=$(printf '%s' "$line" | sed -E 's/.*"([^"]+)".*/\1/')
  java=$(printf '%s' "$line" | sed -E 's/.*j: ([0-9]+).*/\1/')
  dir="platform/mc_${ver//./_}"
  mkdir -p "$dir"
  sed -e "s/__MC_VERSION__/${ver}/" -e "s/__MC_JAVA__/${java}/" "$tpl" > "$dir/build.gradle"
  echo "generated $dir/build.gradle (MC $ver, Java $java)"
done
