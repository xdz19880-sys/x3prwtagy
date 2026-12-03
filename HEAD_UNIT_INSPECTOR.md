# X3Pro Head Unit Inspector

## What changed
- Added a read-only Head Unit Inspector activity reachable from Connection Diagnostics.
- Stores the latest JSON payload received on the existing Carbit PXC `CLIENT_INFO` callback in app-private SharedPreferences.
- Displays every field in that payload without inventing absent values.
- Separately displays local Android phone build/display/RAM information so it cannot be confused with head-unit properties.
- Explicitly explains that CPU, RAM, Android build and firmware details for the head unit are not available from the currently observed PXC payload. Those require an additional documented protocol command or authorized ADB shell access.

## Privacy
- PXC data is stored locally in app-private preferences; no upload/network reporting was added.
- The inspector is read-only and does not issue undocumented commands to the head unit.

## Validation
- Source-level wiring and manifest registration were checked.
- Gradle compilation was attempted but could not start because Gradle 8.9 is not cached and this environment cannot resolve `services.gradle.org`; Android SDK environment variables are also unset.
- No APK is claimed as built or tested.
