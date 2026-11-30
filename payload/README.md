# PlatinumHen payload status

## Current binary

The APK workflow fetches the latest `main` revision of `well0nez/afterglow-web` every time it builds. It takes that revision's `hen.bin`, which the upstream README identifies as a patched PS4HEN payload, and verifies its MD5 against the patched digest published in that same revision. It also rejects the separately documented unpatched digest.

The verified bytes are copied to root-level `PlatinumHen.bin` and then into the Android host assets. The build records the upstream commit, MD5, and SHA-256. The APK build checks byte-for-byte equality between the root binary and the embedded binary. This means an APK cannot silently contain an older checked-in payload when the upstream build has advanced.

This is a **PS4HEN-derived baseline**, not an original payload authored from scratch in this repository. The host and app present it as PlatinumHen; the source provenance remains documented.

## Known freeze fix

The Afterglow upstream README describes a bug in the unpatched PS4HEN payload: its firmware 14.00 `sceSblPfsSetKeys` address was wrong, causing app launches to freeze the console. The upstream patched `hen.bin` corrects that address. The build now tracks the latest patched `hen.bin` rather than pinning the previous binary hash.

A newer upstream payload is not a guarantee of stability on every console. In particular, the 14.02 kernel stage and the HEN payload must be validated together on retail hardware. Do not interpret a successful kernel exploit or a successful thread-creation return as proof that all HEN services are working.

## Original implementation

`PlatinumHen.c` remains an independent status-interface scaffold for future original work. It is not compiled into the current `PlatinumHen.bin`. Do not replace the upstream patched PS4HEN payload with this scaffold or an arbitrary ELF.

A genuinely original HEN still needs its own firmware-specific payload implementation, kernel patch integration, and PS4 hardware testing.
