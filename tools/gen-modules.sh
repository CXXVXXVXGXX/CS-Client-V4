#!/usr/bin/env bash
# Creates platform/mc_<version>/build.gradle for every version in gradle/versions.gradle.
set -euo pipefail
cd "$(dirname "$0")/.."
tpl=gradle/mc-module.gradle.template
grep -oE '\[v: "[^"]+", +j: [0-9]+, +l: "[^"]+", +m: (true|false)\]' gradle/versions.gradle | while read -r line; do
  ver=$(printf '%s' "$line" | sed -E 's/.*v: "([^"]+)".*/\1/')
  java=$(printf '%s' "$line" | sed -E 's/.*j: ([0-9]+).*/\1/')
  loader=$(printf '%s' "$line" | sed -E 's/.*l: "([^"]+)".*/\1/')
  map=$(printf '%s' "$line" | sed -E 's/.*m: (true|false).*/\1/')
  exclude=$(grep -m1 "^${ver}|" gradle/excludes.txt | cut -d'|' -f2- || true)
  dir="platform/mc_${ver//./_}"
  mkdir -p "$dir"
  sed -e "s/__MC_VERSION__/${ver}/" \
      -e "s/__MC_JAVA__/${java}/" \
      -e "s/__MC_LOADER__/${loader}/" \
      -e "s/__MC_MAPPINGS__/${map}/" \
      -e "s|__MC_EXCLUDE__|${exclude}|" \
      "$tpl" > "$dir/build.gradle"
  echo "generated $dir/build.gradle (MC $ver, Java $java, loader $loader, mappings $map, excluded ${exclude:+yes})"
done
