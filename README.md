# WiFi KeyDock

Generate a Wi-Fi password on Android, keep the latest one behind a PIN or biometric prompt, and show a QR code when someone needs to join your network.

[Latest release](https://github.com/krlmdfk/wifi-keydock/releases/latest) · [Instrukcja po polsku](docs/instrukcja.md) · [Changelog](CHANGELOG.md)

## Install

Download the signed APK from **Releases**. If your file manager has trouble opening it, download the installation ZIP and extract the APK first. Install over **Klucz Wi-Fi** to keep your data. Uninstalling clears the saved network. Android 8 or later is required. The interface is currently in Polish.

## Use

1. Set a 6–12 digit app PIN. Keep it separate from the phone PIN.
2. Generate a 16–63 character password and set the same password on your router. The app does not change router settings.
3. Enter the exact SSID and choose WPA2 / mixed mode or WPA3-only. The QR code contains the full password. Share it only with people you trust.
4. On supported Android 9+ devices, enable strong biometrics for quicker access. Changing the app PIN turns biometric access off until you enable it again.

Only the latest password is retained. Save a separate copy before replacing it. The app locks when it leaves the foreground and after two minutes of inactivity. The system clipboard can retain a password after copying.

## Privacy and updates

The encrypted record stays on the device. The app uses AES-GCM, a PIN-derived key and Android Keystore. It does not collect fingerprints or require a GitHub account. Local functions work without a connection.

Once unlocked, the app checks the public GitHub Releases API at most once every 15 minutes automatically. The request contains no SSID, Wi-Fi password, app PIN, device identifier or installed version. GitHub sees normal connection metadata, including the IP address. Automatic checks can be disabled. Manual checks remain available. Release notes are displayed as text, and downloads start only after a tap. There is no background polling or silent installation.

## Build and release

Open the project in Android Studio with JDK 17 and Android SDK 35, or run `./gradlew :app:assembleDebug` (Windows: `gradlew.bat :app:assembleDebug`). A local debug build uses a different signing key. Use a separate test device or emulator if you already have the official APK installed.

For versioning, tests, release asset names and signing details see [Releasing](docs/releasing.md). This project uses [ZXing Core 3.5.3](https://github.com/zxing/zxing) under the [Apache License 2.0](app/src/main/assets/LICENSE-ZXing.txt).
