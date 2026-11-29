# Android APK

This repository can build a sideloadable Android app that serves the PS4 host over your local Wi-Fi. The app packages the upstream PSPulse and Afterglow website files at build time, then runs a small HTTP server on port 8135.

## Build

GitHub Actions builds the APK on pushes to `main` or `android-apk`, and on manual workflow dispatch:

1. Open the repository's **Actions** tab.
2. Select **Build Android APK**.
3. Open the completed run.
4. Download the `ps4-goldhen-host-android` artifact and extract the ZIP.
5. Install `app-debug.apk` on your Android phone. If Android asks, allow installation from that source.

The APK is a debug-signed sideload build, not a Play Store release.

## Use

1. Connect the Android phone and PS4 to the same Wi-Fi network.
2. Open **PS4 GoldHEN Host** and tap **START HOST**.
3. The app displays the local URL. For firmware 14.00–14.02, open `http://PHONE-LAN-IP:8135/1400/index.html` in the PS4 browser.
4. Keep the app's foreground notification visible while the PS4 uses the host.
5. Tap **STOP HOST** when finished.

The phone must allow local network connections and must not be isolated from other Wi-Fi clients by guest-network/AP-isolation settings. Android battery management can stop background work on some devices; exempt the app from battery optimization if the server stops unexpectedly.

## Scope and licensing

The APK is a LAN web server wrapper. It does not exploit, jailbreak, or change the firmware of the Android phone or PS4. Exploit compatibility and offline caching depend on the upstream host and PS4 environment; neither is guaranteed.

At build time the workflow clones the upstream projects listed in the main README and applies this repository's integration scripts. Check each upstream project's license and attribution requirements before redistributing APKs. The workflow artifact is retained for 30 days.
