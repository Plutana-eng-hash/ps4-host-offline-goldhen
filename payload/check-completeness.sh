#!/usr/bin/env sh
set -eu

root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
src="$root/payload/PlatinumHen.c"

[ -f "$src" ] || { echo "Missing PlatinumHen source" >&2; exit 1; }

# A real payload is not complete until these independently implemented
# firmware-specific components exist. Fail closed rather than packaging a
# placeholder ELF or a renamed third-party payload.
for required in \
  payload/firmware/README.md \
  payload/kernel/entry.S \
  payload/kernel/exploit.c \
  payload/kernel/patches.c \
  payload/userland/hen_services.c \
  payload/abi/README.md
do
  if [ ! -s "$root/$required" ]; then
    echo "BLOCKED: missing $required" >&2
    exit 2
  fi
done

echo "PlatinumHen source components are present; PS4 hardware validation is still required."
