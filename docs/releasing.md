# Release checklist

1. Increase versionCode and versionName in app/build.gradle. Use a three-part version number. Keep the existing applicationId and signing certificate for upgrades. Update CHANGELOG.md and add releases/vX.Y.Z.md.
2. Run the tests below, then build and sign the release with the original private key held outside this repository. A different signing certificate prevents in-place upgrades. Never commit signing material or credentials.
3. Verify with `apksigner verify --verbose --print-certs WiFi-KeyDock-X.Y.Z.apk`. Compare the SHA-256 certificate fingerprint to `5c35a062f71f56cd79b6b920367a5c10066ab9bd775090d10386e2dd6b894779`. Check the package, version code and upgrade on an emulator before publishing.
4. Create a GitHub release for tag vX.Y.Z in krlmdfk/wifi-keydock. Paste the release notes from the matching Markdown file into the release description. Attach the signed file named exactly WiFi-KeyDock-X.Y.Z.apk. Optionally add an installation ZIP and SHA256SUMS.txt. Mark the stable release as latest. Drafts and pre-releases are excluded from the update channel.
5. Check the public releases/latest endpoint and verify the APK download and release description on the previous app version. A commit, a tag or a CHANGELOG.md edit alone does not publish an update.

## Local logic tests

With JDK 17 and the Maven Central artifacts com.google.zxing:core:3.5.3 and org.json:json:20240303 in the current directory, run the following in a POSIX shell. Android provides its own org.json at runtime.

```sh
mkdir -p out
CP=core-3.5.3.jar:json-20240303.jar
SRC=app/src/main/java/pl/wifiklucz/offline
javac -encoding UTF-8 -cp "$CP" -d out "$SRC/Vault.java" "$SRC/ReleaseFeed.java" tests/*.java
java -cp "out:$CP" pl.wifiklucz.offline.ReleaseFeedTest
java -cp "out:$CP" pl.wifiklucz.offline.VaultTest
```

ReleaseFeedTest uses synthetic JSON and covers numeric comparison, stable tags, invalid assets, snooze, skip and response size. VaultTest uses disposable local keys.
