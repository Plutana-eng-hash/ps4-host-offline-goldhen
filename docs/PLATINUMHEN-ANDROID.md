# PlatinumHen for Android

The Android app turns the phone into a LAN HTTP host for the PS4 browser. Install the APK, connect the phone and PS4 to the same Wi-Fi network, open PlatinumHen, tap **Start host**, then enter the displayed `http://PHONE-IP:8135/` address in the PS4 browser.

The build workflow fetches the upstream PSPulse and Afterglow host trees and applies this repository's integration overlays before packaging them into the APK. The host files are therefore available locally after installation and do not need a runtime internet connection.

## Payload SDK note

The supplied `ps4-payload-sdk.zip` is a PS4 development SDK (`libPS4`), not a GoldHEN payload binary or Android library. It cannot be linked into an Android app or replace the GoldHEN payload files. PlatinumHen instead packages the GoldHEN-enabled browser host and payload assets from the upstream projects referenced in the main README.

## Limitations

- Keep the app open while serving; Android may stop its server thread if the app is backgrounded or the OS reclaims it.
- Port 8135 must be available on the phone and reachable from the PS4 on the same LAN.
- Select the host page matching the console's firmware.
- Offline availability of the packaged pages is separate from whether the exploit succeeds on a given console.
