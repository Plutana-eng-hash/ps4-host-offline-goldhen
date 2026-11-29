# PlatinumHen Android host

PlatinumHen is an original Android-hosted PS4 browser-loader framework. The APK starts an embedded HTTP server on port **8135** and serves the bundled host UI to a PS4 browser on the same local network.

## Build

The GitHub Actions workflow builds a debug APK with Java 17, Android Gradle Plugin 8.7.3, and Gradle 8.9. Download the `PlatinumHen-Android` artifact from the workflow run.

## Use

1. Install the APK on your Android phone.
2. Connect the phone and PS4 to the same Wi-Fi network.
3. Open PlatinumHen and keep it running.
4. Enter the displayed `http://PHONE-IP:8135` address in the PS4 browser.
5. Select the 14.00–14.02 loader route.

If Android changes networks, refresh the address. Port 8135 must be reachable from the PS4; guest Wi-Fi client isolation can block this.

## Current implementation

- Native Android app with a purple/black dashboard.
- Embedded HTTP server serving bundled PS4 host pages.
- Firmware 14.00–14.02 route and loader API.
- Payload status page and plugin manifest directory.
- GitHub Actions debug APK build.

## Exploit and payload status

This is **not yet a working jailbreak**. The repository does not currently contain an original, verified PS4 firmware 14.02 kernel exploit or PlatinumHen HEN payload. The loader API deliberately reports both modules as unavailable and does not execute a placeholder or relabel an upstream GoldHEN binary. A real console-side HEN requires a firmware-matched exploit chain and payload implementation, plus testing on target hardware.

The Android APK is a local host/management app. It cannot replace the PS4 XMB, change the PS+ icon, or install a kernel payload by itself.
