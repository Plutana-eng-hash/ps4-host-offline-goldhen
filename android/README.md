# PlatinumHen Android companion

This is a branded Android dashboard for a self-hosted PS4 WebKit host. It is not a PS4 payload, exploit, HEN, XMB modification, or GoldHEN replacement.

## Build

From this directory with JDK 17, Android SDK, and Gradle 8.9 installed:

```sh
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions builds the APK when Android sources change, on manual dispatch, and for published releases. Download the `PlatinumHen-Android` artifact from the workflow run.

## Features

- Purple/black PlatinumHen dashboard.
- Saves a self-hosted host URL on the Android device.
- Opens the firmware 14.00–14.02 host route.
- Optional user-configured plugin-manager shortcut.

The app does not download, install, inject, or execute PS4 payloads. The configured host retains responsibility for its own upstream exploit/payload implementation.
