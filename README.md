# PlatinumHen

PlatinumHen is an Android-hosted PS4 homebrew-enabler launcher. The Android app serves the firmware-aware browser host on port **8135** and exposes a single payload choice named **PlatinumHen**.

## What is in this build

- `PlatinumHen.bin` is staged at the repository root by the APK workflow.
- The binary is the latest published, patched **PS4HEN** payload from the Afterglow project's `hen.bin` at build time. It is not an original payload written from scratch in this repository.
- Every APK build resolves the current `main` commit of `well0nez/afterglow-web`, checks the payload against the patched and unpatched hashes documented by that upstream revision, and embeds that exact binary.
- The build records the upstream commit, MD5, and SHA-256 in `PlatinumHen-build-info.txt` and in the APK's `assets/www/afterglow/build-info.txt`.
- The APK verification step compares the packaged binary byte-for-byte with the root `PlatinumHen.bin`. The host exposes only `PlatinumHen.bin`; it does not package a GoldHEN binary.

## Firmware 14.02 and crash status

The upstream Afterglow project documents a patched PS4HEN payload. Its README explains that the unpatched PS4HEN payload used a wrong `sceSblPfsSetKeys` address on firmware 14.00, which caused app launches to freeze the console. The upstream patched binary corrects that address. This is a concrete fix for that known freeze, not proof that every PS4 model/firmware combination is crash-free.

The Afterglow kernel stage includes a 14.02 path, but a successful kernel stage and a successful `pthread_create` do not by themselves prove that every HEN feature works. Retail-console hardware validation is still required before claiming a fully stable 14.02 release. Back up saves and cold-boot between failed exploit attempts.

## Build

The GitHub Actions workflow `.github/workflows/android-apk.yml`:

1. Fetches the latest `main` commit of `well0nez/afterglow-web` at build time.
2. Reads that revision's published patched/unpatched `hen.bin` hashes and refuses an unpatched or undocumented payload.
3. Copies the verified patched PS4HEN payload to root-level `PlatinumHen.bin`.
4. Records the exact upstream commit and both payload hashes.
5. Prepares a PlatinumHen-only host in `app/src/main/assets/www/afterglow`.
6. Builds the APK and verifies that the APK contains the exact root payload and matching provenance metadata.

The workflow commits the verified root payload and metadata back to the branch on non-PR builds. The APK and payload are uploaded as workflow artifacts.

## Source layout

- `app/` — Android app and local HTTP server.
- `scripts/prepare_afterglow.py` — fetch preparation, patched-payload verification, and metadata generation.
- `payload/PlatinumHen.c` — separate source scaffold for future original PlatinumHen work; it is **not** the source used to produce the current binary.
- `payload/README.md` — payload provenance and implementation status.

## Provenance

The current payload is based on the PS4HEN payload distributed by the Afterglow project. The browser exploit host and its included license notices are retained in the APK assets. This repository does not claim authorship of upstream exploit or HEN code.
