#!/usr/bin/env sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
payload="$root/PlatinumHen.bin"
host="$root/app/src/main/assets/www/afterglow"
expected="6417a84a72f9c7988f0e33b3ae190542"

[ -s "$payload" ] || { echo "Missing root PlatinumHen.bin" >&2; exit 1; }
actual=$(md5sum "$payload" | awk '{print $1}')
[ "$actual" = "$expected" ] || { echo "Unexpected PlatinumHen.bin hash: $actual" >&2; exit 1; }
[ -s "$host/PlatinumHen.bin" ] || { echo "Missing APK asset PlatinumHen.bin" >&2; exit 1; }
cmp -s "$payload" "$host/PlatinumHen.bin" || { echo "Root and APK payload differ" >&2; exit 1; }
[ ! -e "$host/goldhen.bin" ] || { echo "GoldHEN binary must not be packaged" >&2; exit 1; }
grep -q 'payload=PlatinumHen.bin' "$host/launch.js"
grep -q 'PlatinumHen.bin' "$host/cache.appcache"
! grep -q 'mode === "goldhen"' "$host/afterglow.js"
! grep -q 'value="goldhen"' "$host/index.html"
first=$(od -An -t x1 -N1 "$payload" | tr -d ' \n')
[ "$first" = "e9" ] || { echo "Payload does not have the expected raw-payload entry byte" >&2; exit 1; }
echo "PlatinumHen checks passed: $actual"
