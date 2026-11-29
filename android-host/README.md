# PlatinumHen Host for Android

This Android app is a WebView companion for the self-hosted PS4 browser host. It lets you enter the host URL, open the firmware selector, reload, and navigate back. It does not contain or execute a PS4 jailbreak payload.

## Build

Open this directory with Android Studio, or run:

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Configure

1. Put the Android phone and PS4 on the same Wi-Fi/LAN.
2. Run the existing PS4 host service on your LAN (port 8135 in this repository).
3. In the app, replace the example address with your actual host address, e.g. `http://192.168.1.50:8135/1400/index.html`.
4. Use the matching firmware page. The app is only a convenient way to preview/open the host; the PS4 browser still needs to access the host directly.

The independent PlatinumHen native core is a separate development milestone. Its build output is a host-side static library, not a PS4 executable payload.
