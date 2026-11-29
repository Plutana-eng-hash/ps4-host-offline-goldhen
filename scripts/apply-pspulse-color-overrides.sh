#!/usr/bin/env sh
# Applies the PlatinumHen purple/black accent palette to freshly fetched host pages.
set -eu

host_dir=${1:-www}
root_selector="$host_dir/index.html"

if [ ! -f "$root_selector" ]; then
    echo "Missing PSPulse selector: $root_selector" >&2
    exit 1
fi

# Normalize the upstream lavender/blue accent variants to PlatinumHen purple.
find "$host_dir" -type f \( -name '*.html' -o -name '*.css' \) -exec sed -i \
    -e 's/#a294ff/#b98aff/g' \
    -e 's/#94d4ff/#b98aff/g' \
    -e 's/#195bb8/#5422a8/g' {} +

if ! grep -qF -- '--accent-dim: #5422a8;' "$root_selector"; then
    if grep -qF -- '--accent: #b98aff;' "$root_selector"; then
        sed -i '/--accent: #b98aff;/a\            --accent-dim: #5422a8;' "$root_selector"
    fi
fi
