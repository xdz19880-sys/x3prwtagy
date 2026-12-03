# X3Pro Head Unit Forensics Pro — 1.0.6

## Added
- Reworked Head Unit Inspector into a dashboard with evidence, identification, access assessment, and clearly separated phone information.
- Added text and JSON report export through Android Sharesheet and one-tap safe report copy.
- Added recursive JSON redaction for password, passwd, token, secret, private-key, authorization, auth-code, and PIN fields in reports and PXC text previews.
- Added global text-log redaction for common secret key/value patterns.
- Kept all discovery read-only. No undocumented PXC commands, port scans, shell commands, filesystem writes, or firmware operations were added.
- Bumped app version to 1.0.6 / versionCode 8.

## Evidence semantics
PXC `CLIENT_INFO` is reported as head-unit metadata only. It does not prove Android, Linux distribution, ADB shell, root, or APK installation support. Values absent from the payload remain unknown. Phone properties are explicitly labeled as phone properties.

## Build and validation
Static source checks and ZIP integrity checks are performed for this archive. An Android APK build has not been verified in this environment because the Android SDK is not configured and the Gradle 8.9 distribution is not cached. Build with Android Studio or GitHub Actions using `./gradlew :app:assembleDebug`.

## Existing security notes
The project contains existing third-party Android Auto interoperability certificate/key assets and a permissive TLS trust manager documented in `SECURITY_REVIEW.md`. Review authorization/provenance before redistribution; do not publish this source archive as a public repository without resolving those findings.

## Local sensitive-field reveal (v1.0.7)
The Inspector now has an explicit, confirmation-gated option to display password/token-like fields present in the locally stored raw PXC CLIENT_INFO payload. The reveal is screen-only: safe TXT/JSON exports and diagnostic logs remain redacted. The view is hidden again when the activity is paused. These fields may be pairing/session credentials; do not share them. Displaying them does not enable Developer Options, ADB, root, or installation access.

## Advanced deep diagnostics (v1.0.9)
- Added a dedicated Advanced Head Unit Diagnostics screen.
- Captures the current app connection snapshot, USB accessory/host inventory, safe phone-side network-interface metadata (names and flags only; no IP or MAC addresses), and the complete cached PXC field set with recursive secret redaction.
- Adds a feature matrix for reported mirroring, touch, overlay touch, HID, third-party-app, OTA, Bluetooth, and ADB-related capability flags.
- Exports structured JSON and text reports with explicit evidence limitations.
- Added no shell, root, undocumented PXC command, port scan, credential guessing, firmware write, or security bypass behavior.
- Bumped app version to 1.0.9 / versionCode 11.
