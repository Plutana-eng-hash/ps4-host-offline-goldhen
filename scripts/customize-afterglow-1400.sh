#!/usr/bin/env sh
# Validate the upstream Afterglow landing page without replacing it.
# Afterglow requires every run to begin on index.html so its launch.js flow,
# payload selection, autostart and referrer guard execute normally.
set -eu

host_dir=${1:-www/1400}
for file in index.html launch.js jb.html jb.js afterglow.js goldhen.bin cache.appcache; do
    if [ ! -f "$host_dir/$file" ]; then
        echo "Missing required Afterglow file: $host_dir/$file" >&2
        exit 1
    fi
done

if ! grep -q 'value="goldhen"' "$host_dir/index.html"; then
    echo "Afterglow GoldHEN option was not found on the landing page." >&2
    exit 1
fi

# Deliberately leave index.html, launch.js, jb.js and the upstream manifest intact.
