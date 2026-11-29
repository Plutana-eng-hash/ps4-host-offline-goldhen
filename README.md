# PlatinumHen

PlatinumHen is an Android-hosted PS4 homebrew-enabler launcher. The Android app serves the firmware-aware browser host on port **8135** and exposes a single payload choice named **PlatinumHen**.

## What is in this build

- `PlatinumHen.bin` is staged at the repository root by the APK workflow.
- The current binary is a verified, patched **PS4HEN** baseline obtained from the Afterglow project. It is **not GoldHEN** and is not an original payload written from scratch for this repository.
- The bundled browser chain uses the Afterglow kernel stage, which documents a firmware 14.02 path.
- The app and host page expose only `PlatinumHen.bin`; the build script rejects an unexpected payload hash and does not package a GoldHEN binary.

## Firmware 14.02 status

The Afterglow kernel stage has a 14.02 firmware table. The current PS4HEN-derived payload has a known patched build, but its successful execution on a 14.02 retail console has **not been independently hardware-verified in this repository**. A successful kernel stage does not by itself prove that the HEN payload completed. Do not treat this build as a confirmed 14.02 jailbreak until that final payload test succeeds.

## Build

The GitHub Actions workflow `.github/workflows/android-apk.yml`:

1. Fetches the Afterglow host.
2. Verifies the pinned Afterglow PS4HEN payload (revision `587c00a564c4765b78ab413e400a392efdd9a780`, MD5 `e7df7fb94e58a1b4a4a5e7dda4f190e1`).
3. Copies it to root-level `PlatinumHen.bin`.
4. Prepares a PlatinumHen-only host in `app/src/main/assets/www/afterglow`.
5. Builds and uploads `PlatinumHen.apk`.

The workflow commits the verified root-level payload back to `main`. The APK artifact is published in the workflow run.

## Source layout

- `app/` — Android app and local HTTP server.
- `scripts/prepare_afterglow.py` — prepares the Afterglow host and PlatinumHen payload.
- `payload/PlatinumHen.c` — separate source scaffold for future original PlatinumHen work; it is **not** the source used to produce the current binary.
- `payload/README.md` — payload provenance and implementation status.

## Provenance

The current payload is based on the PS4HEN payload distributed by the Afterglow project. The browser exploit host and its included license notices are retained in the APK assets. This repository does not claim authorship of upstream exploit or HEN code.
