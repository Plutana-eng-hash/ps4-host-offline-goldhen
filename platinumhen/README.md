# PlatinumHen Independent Core — 14.02

This is a separately named codebase. It does **not** contain GoldHEN, copy GoldHEN binaries, or claim to be a working PS4 jailbreak.

## Implemented
- C++17 core with an explicit initial firmware target (14.02).
- Firmware-version validation (a version match is not exploit support).
- Plugin descriptor validation, including rejection of unsafe plugin IDs.
- Host-side unit tests and a reproducible CMake build.

## Not implemented
- No PS4 kernel exploit, kernel offsets, privilege escalation, payload loader, syscall patching, or executable PS4 payload exists in this milestone.
- Host-side tests do not run on a PS4 and do not jailbreak a console.
- This build does not emit a .bin or pretend to be a payload.

A real PS4 payload requires a verified 14.02 execution path and hardware validation. Until those exist, the build produces only a host-testable library and test executable. No fake payload or placeholder binary is emitted.

## Build and test
    cmake -S platinumhen -B build/platinumhen
    cmake --build build/platinumhen --parallel
    ctest --test-dir build/platinumhen --output-on-failure
