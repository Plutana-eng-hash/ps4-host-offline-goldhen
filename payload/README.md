# PlatinumHen payload status

## Current binary

The APK workflow stages a root-level `PlatinumHen.bin` from the patched PS4HEN payload distributed by the Afterglow host project. Its MD5 is pinned to:

```
6417a84a72f9c7988f0e33b3ae190542
```

This is a **PS4HEN-derived baseline**, not GoldHEN. It is not an original payload authored from scratch in this repository. The workflow refuses to package a different binary and the Android host only selects `PlatinumHen.bin`.

## Firmware 14.02

The Afterglow kernel exploit includes a 14.02 stage. That proves only the kernel stage is available; it does not prove that this PS4HEN-derived payload completes successfully on a retail 14.02 console. Hardware validation is still required before calling PlatinumHen fully working on 14.02.

## Original implementation

`PlatinumHen.c` remains an independent status-interface scaffold for future original work. It is not compiled into the current `PlatinumHen.bin`. Do not replace the verified payload with this scaffold or an arbitrary ELF.

A real original HEN still needs its own firmware-specific payload implementation, kernel patch integration, and PS4 hardware testing.
