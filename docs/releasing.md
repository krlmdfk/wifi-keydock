# Release checklist

Version 2 uses io.github.krlmdfk.keydock, a separate package from 1.2.0. Preserve this distinction in release notes. The separate signing key belongs to the publisher. Keep it outside the source tree.

1. Increase versionCode and versionName in app/build.gradle. Use a three-part version number. Keep the existing applicationId and signing certificate for upgrades. Update CHANGELOG.md and add releases/vX.Y.Z.md.
2. Run the tests below, then build and sign the release with the original private key held outside this repository. A different signing certificate prevents in-place upgrades. Never commit signing material or credentials.
3. Verify with `apksigner verify --verbose --print-certs WiFi-KeyDock-X.Y.Z.apk`. Compare the SHA-256 certificate fingerprint to `92f64b1dab0533c4f053ad9faed21ae87fa750e43a099862c6cccc9355301a59`. Check the package, version code and upgrade on an emulator before publishing.
4. Create a GitHub release for tag vX.Y.Z in krlmdfk/wifi-keydock. Paste the release notes from the matching Markdown file into the release description. Attach the signed file named exactly WiFi-KeyDock-X.Y.Z.apk. Optionally add an installation ZIP and SHA256SUMS.txt. Mark the stable release as latest. Drafts and pre-releases are excluded from the update channel.
5. Check the public releases/latest endpoint and verify the APK download and release description on the previous app version. Ensure the uploaded APK is at most 64 MiB with a positive size and a sha256 digest in the release API. The package ID and current signer must match. Both versionName and versionCode must increase. Confirm the system installer opens on a test device. A commit, a tag or a CHANGELOG.md edit alone does not publish an update.

## Local logic tests

With JDK 17 and the Maven Central artifacts com.google.zxing:core:3.5.3 and org.json:json:20240303 in the current directory, run the following in a POSIX shell. Android provides its own org.json at runtime.

```sh
mkdir -p out
CP=core-3.5.3.jar:json-20240303.jar
SRC=app/src/main/java/pl/wifiklucz/offline
javac -encoding UTF-8 -cp "$CP" -d out "$SRC/Book.java" "$SRC/Vault.java" "$SRC/ReleaseFeed.java" "$SRC/ApkDownload.java" "$SRC/PasswordStrength.java" "$SRC/Audit.java" "$SRC/WifiFacts.java" tests/*.java
java -cp "out:$CP" pl.wifiklucz.offline.ReleaseFeedTest
java -cp "out:$CP" pl.wifiklucz.offline.VaultTest
java -cp out:"$CP" pl.wifiklucz.offline.BookTest
java -cp "out:$CP" pl.wifiklucz.offline.PasswordStrengthTest
java -cp "out:$CP" pl.wifiklucz.offline.AuditTest
java -cp "out:$CP" pl.wifiklucz.offline.WifiFactsTest
```

ReleaseFeedTest uses synthetic JSON and covers numeric comparison, stable tags, invalid assets, snooze, skip and response size. VaultTest uses disposable local keys.


## Automated APK checks

Run the following from the project root after signing, with Python 3 and Android SDK Build Tools 35 on PATH. Pass the previous stable APK first, then the candidate APK and its checksums. Treat a nonzero exit as a failed release check.

```sh
python3 tests/check_apk.py WiFi-KeyDock-2.2.0.apk WiFi-KeyDock-2.3.0.apk --sums SHA256SUMS.txt
```

The check compares package ID, signer, minimum SDK, both version fields, Gradle configuration, filename, size, SHA-256 and ZIP alignment. It checks ABI coverage for any packaged native libraries. Record device and emulator results separately. Verify QR import, location denial, repeated SSIDs and the Wi-Fi save dialog on a compatible phone.
