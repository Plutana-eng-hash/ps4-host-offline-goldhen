#!/usr/bin/env sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
payload="$root/PlatinumHen.bin"
host="$root/app/src/main/assets/www/afterglow"
expected="e7df7fb94e58a1b4a4a5e7dda4f190e1"

[ -s "$payload" ] || { echo "Missing root PlatinumHen.bin" >&2; exit 1; }
actual=$(md5sum "$payload" | awk '{print $1}')
[ "$actual" = "$expected" ] || { echo "Unexpected PlatinumHen.bin hash: $actual" >&2; exit 1; }
[ -s "$host/PlatinumHen.bin" ] || { echo "Missing APK asset PlatinumHen.bin" >&2; exit 1; }
cmp -s "$payload" "$host/PlatinumHen.bin" || { echo "Root and APK payload differ" >&2; exit 1; }
[ ! -e "$host/goldhen.bin" ] || { echo "GoldHEN binary must not be packaged" >&2; exit 1; }
grep -q 'payload=PlatinumHen.bin' "$host/launch.js"
grep -q 'PlatinumHen.bin' "$host/cache.appcache"
for source in index.html launch.js jb.js ps4_offsets.js afterglow.js; do
  if grep -qi 'goldhen' "$host/$source"; then
    echo "Unexpected GoldHEN reference in $source" >&2
    exit 1
  fi
done
! grep -q 'loadEnabler\|loadGoldhen\|runPatchSet' "$host/afterglow.js"
first=$(od -An -t x1 -N1 "$payload" | tr -d ' \n')
[ "$first" = "e9" ] || { echo "Payload does not have the expected raw-payload entry byte" >&2; exit 1; }
echo "PlatinumHen checks passed: $actual"
