# WiFi KeyDock 2.3.0

A local Android password vault for up to 200 Wi-Fi networks. Use the app PIN or strong biometrics, scan or display Wi-Fi QR codes, and generate random passwords. Polish and English follow the phone language, and colors follow the system theme.

[Download APK](https://github.com/krlmdfk/wifi-keydock/releases/download/v2.3.0/WiFi-KeyDock-2.3.0.apk) · [Installation ZIP](https://github.com/krlmdfk/wifi-keydock/releases/download/v2.3.0/WiFi-KeyDock-2.3.0-instalacja.zip) · [Release and checksums](https://github.com/krlmdfk/wifi-keydock/releases/tag/v2.3.0)

[Polska instrukcja](docs/instrukcja.md) · [Harmonogram rozwoju / Roadmap](ROADMAP.md) · [Changes](CHANGELOG.md) · [Releasing](docs/releasing.md)

**Wersja 1.2.0 pozostaje na telefonie.** Po instalacji otwórz **KeyDock 2** i [przenieś sieć ręcznie](docs/instrukcja.md#przenoszenie-z-120). W wersjach 2.1.0 i 2.2.0 wybierz **Pobierz i zainstaluj**. Wersje 2.0.x zaktualizujesz ręcznie bez usuwania aplikacji.

## Installation on Android 8 or later

Open the signed APK on your phone. If the installer does not open, extract the installation ZIP and open the APK from your file manager. The project ZIP contains source code. To check for updates, unlock KeyDock and select **Check for updates**. You can postpone a prompt for 24 hours or skip a release.

## In-app updates

On 2.0.x open the APK manually. On 2.1.0 or later, choose **Download and install** after reviewing the release notes. If prompted, allow installs from KeyDock 2 in Android settings, then return to the app. KeyDock locks the vault, shows download progress, checks the file size and SHA-256 from GitHub, and verifies the package ID, newer version and matching signer. Android asks you to confirm installation. There is no need to find an APK in Downloads.

## Wi-Fi diagnostics and QR images

Tap **Wi-Fi diagnostics** (or the network name) on Home or Networks to inspect the available band, signal, IP, gateway and DNS. Use **Refresh** for a new snapshot. **Identify network** requests optional precise location access to read the SSID while the vault is open. If Android hides it, you can still use the vault. No location tracking, background scanning or upload of network data. An SSID match alone cannot verify the identity of an access point. Choose the correct saved entry when names repeat.

Choose **Scan QR → Choose image** to read an image up to 16 MiB locally. Unlock again after returning from the system picker. Check the SSID, security and password before saving a separate profile. No general photo library permission is required.

On Android 11 or later, **Connect to network** asks before handing the selected credentials to Android to save or update a Wi-Fi profile. Android controls the connection. For mixed WPA2/WPA3 profiles the request uses WPA2. For SAE-only profiles choose WPA3. On older or unsupported devices use system Wi-Fi settings.

## Home and password audit

Home shows totals for networks, favorites, groups and profiles to review. Tap the network count to browse all entries. The QR shortcuts show up to three favorites or, if none are starred, the newest entries. Switch between Home, Networks, Generator, Audit and Settings using the bottom bar. Choose Emerald, Ocean or Violet in Settings.

Audit checks each saved network locally. Filter by strength, password reuse, overdue reminders or shared credentials. Two linked bands of the same router can share a password without a reuse warning. An independent profile with that same password triggers a warning for all affected profiles. Each profile counts once under **To review**, even when several issues apply. Editing the vault does not reconfigure a router.

## GitHub projects

On the networks screen or in Settings, scroll below **Updates**. Open [WiFi KeyDock](https://github.com/krlmdfk/wifi-keydock) directly or select **Our other projects**.

- [SBC5 Control Center](https://github.com/krlmdfk/sbc5-control-center) — monitor and control Raspberry Pi 5 cooling in Home Assistant OS.
- [SBC5 Home Assistant integration](https://github.com/krlmdfk/sbc5-control-center-integration) — add sensors to dashboards and automations.
- [SBC5 RC](https://github.com/krlmdfk/sbc5-control-center-rc) — experimental test releases.
- [All repositories](https://github.com/krlmdfk?tab=repositories)

## Password feedback

Backup and Wi-Fi passwords have a local strength estimate as you type. The meter uses length, character variety, repetition, sequences and a short list of common words. A weak rating alone does not block saving. Backup requirements and confirmation are checked separately.

## Moving from 1.2

KeyDock 2 uses the separate Android package `io.github.krlmdfk.keydock` and a new signing certificate. Install alongside 1.2. Keep the old app until you have copied the network, checked the saved password, reopened the new vault and made a verified backup. No automatic cross-app access is provided. If a separate trusted screen can display a compatible Wi-Fi code, you can scan it instead. Avoid saving screenshots of passwords.

## Using the vault

- Choose a unique 6–12 digit PIN. Keep it even if using biometrics. A change of app PIN disables the biometric shortcut until you enable it again.
- Add a network manually, scan a WPA or SAE QR code, or generate a new password. Configure the router separately. Double-check the security mode after scanning as a WPA QR code can also represent mixed mode.
- You can link profiles deliberately. Equal passwords alone never link networks. Replacing a shared password lets you choose one profile or all linked profiles. Different locations can have identical SSIDs. Use labels and groups to distinguish them.
- Guest QR locks the vault before showing the code. A Wi-Fi QR reveals the password to anyone who can read it. Local reminders are shown inside the app. Password assessments are estimates only.
- History is off by default. When enabled the vault retains up to three prior values per password. A backup includes that history. Restoring a backup replaces the entire network list after confirmation.
- The PIN, device keys and biometric configuration are excluded from exports. Use a long, unique backup passphrase. New backups require at least 8 characters, one uppercase letter and one punctuation mark or symbol. Both fields must match. Existing backups still open with the original passphrase. Loss of that passphrase prevents recovery from the export.

## Privacy and updates

Device storage uses AES-GCM, a PIN-derived key and Android Keystore. Data stays in a private no-backup directory. Exports are separately encrypted and written only to a document provider you choose. Protect your copies. Uninstalling or clearing app data removes the device vault.

Camera frames are processed locally using [ZXing Core 3.5.3](https://github.com/zxing/zxing) under the [Apache License 2.0](app/src/main/assets/LICENSE-ZXing.txt). The camera is optional. KeyDock checks stable GitHub releases after unlock, automatically at most every 15 minutes or on demand. The APK is downloaded only on request. Neither checks nor downloads send vault content. GitHub receives normal connection metadata such as IP addresses. Disable automatic checks in the update panel. No silent installation.

## Build

Open in Android Studio with JDK 17 and Android SDK 35. Run `sh gradlew :app:assembleDebug` on Linux or macOS, or `gradlew.bat :app:assembleDebug` on Windows. Debug builds have a different signing identity. Use an emulator for testing. The signed 2.3.0 APK was compiled with javac, AAPT2, D8, zipalign and apksigner. No publisher credentials are stored in the repository.
