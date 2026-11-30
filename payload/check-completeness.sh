#!/usr/bin/env sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
payload="$root/PlatinumHen.bin"
root_info="$root/PlatinumHen-build-info.txt"
host="$root/app/src/main/assets/www/afterglow"
host_payload="$host/PlatinumHen.bin"
host_info="$host/build-info.txt"

[ -s "$payload" ] || { echo "Missing root PlatinumHen.bin" >&2; exit 1; }
[ -s "$root_info" ] || { echo "Missing root payload provenance metadata" >&2; exit 1; }
[ -s "$host_payload" ] || { echo "Missing APK asset PlatinumHen.bin" >&2; exit 1; }
[ -s "$host_info" ] || { echo "Missing APK payload provenance metadata" >&2; exit 1; }
cmp -s "$payload" "$host_payload" || { echo "Root and APK payload differ" >&2; exit 1; }
cmp -s "$root_info" "$host_info" || { echo "Root and APK build metadata differ" >&2; exit 1; }

expected_md5=$(sed -n 's/^payload_md5=//p' "$root_info")
expected_sha256=$(sed -n 's/^payload_sha256=//p' "$root_info")
upstream_commit=$(sed -n 's/^upstream_commit=//p' "$root_info")
actual_md5=$(md5sum "$payload" | awk '{print $1}')
actual_sha256=$(sha256sum "$payload" | awk '{print $1}')

[ -n "$expected_md5" ] && [ "$actual_md5" = "$expected_md5" ] || {
  echo "PlatinumHen.bin MD5 does not match build metadata" >&2; exit 1;
}
[ -n "$expected_sha256" ] && [ "$actual_sha256" = "$expected_sha256" ] || {
  echo "PlatinumHen.bin SHA-256 does not match build metadata" >&2; exit 1;
}
printf '%s' "$upstream_commit" | grep -Eq '^[0-9a-f]{40}$' || {
  echo "Missing or invalid upstream commit in build metadata" >&2; exit 1;
}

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
echo "PlatinumHen checks passed: $actual_sha256 (upstream $upstream_commit)"
