# PlatinumHen payload source

This directory is the independent PlatinumHen implementation area. It does
not import, wrap, rename, or link GoldHEN.

## Current state

- `PlatinumHen.c` defines a small, namespaced status interface for the
  eventual payload and host tooling.
- It is **not** a PS4 kernel payload and must not be distributed as
  `PlatinumHen.bin`.
- No firmware exploit, kernel privilege escalation, kernel patch set, PS4
  payload entry point, or PS4 runtime validation is present yet.

## Required implementation before a real .bin can be produced

1. Select and document exact supported PS4 firmware revisions.
2. Implement or integrate a legally usable WebKit/userland exploit path for
   those revisions.
3. Implement the matching kernel exploit and firmware-specific kernel
   patches.
4. Add the PS4 payload ABI entry point, memory/layout requirements, and
   syscall/import handling.
5. Implement HEN services: homebrew execution, package installation support,
   plugin loading, and safe lifecycle/cleanup.
6. Cross-compile with the matching PS4 toolchain, validate the payload
   container/ABI, and test on each claimed firmware.

The Android host must serve the resulting independently built
`PlatinumHen.bin` verbatim. It must never substitute a GoldHEN payload.
