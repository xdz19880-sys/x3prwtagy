# X3Pro

**Android Auto for cars whose screen only speaks CarbitLink / EasyConnection
or QDLink — wirelessly, or over a cable.**

X3Pro runs on your phone. It starts a local Android Auto session and sends
it to the car's factory head unit, which never speaks Android Auto itself —
only its own phone-mirroring protocol. Touches on the car screen go back to
Android Auto. No dongle, no extra hardware.

## What it does

### 1.0.5 update
- Redesigned the phone home screen as a modern dark dashboard with a connection status card, compact device metrics, and quick actions.
- Added direct access to connection diagnostics from the home screen.
- Added Arabic, French, and English labels for the new dashboard.
- Removed prayer-time and weather features from this distribution.

### 1.0.4 update
- Expanded the connection diagnostics screen with a local readiness check for Android Auto installation, Wi-Fi, permissions, battery optimisation, USB accessory support, and receiver identity loading.
- Added a one-tap share action for the latest local diagnostic log.
- Added build/version and Android API information to the diagnostic report.
- Diagnostics are read-only: they do not silently grant permissions, change system settings, or upload logs.


- **Android Auto on the car screen** — the phone becomes the head unit: real
  TLS handshake, service discovery, channel negotiation, and a live H.264
  video session (Maps, Spotify, messages, the lot), sent to the car.
- **Wireless or cable** — connect over **Wi-Fi Direct** (pick your car once,
  then it reconnects on its own) or plug in a USB cable. Plugging in while
  connected wirelessly switches over without restarting Android Auto.
- **Phone-screen mirroring** — mirror the phone's own screen to the car, with
  touch replayed back, for anything that isn't an Android Auto app.
- **Car home screen** — a clean dashboard shown on the car when nothing else
  is focused on connection status and quick access to core functions.
- **Built-in media** — a YouTube screen (with an on-screen keyboard and
  phone-side sign-in), internet **radio**, a **Quran** player and **prayer
  times**, all on the car without the phone screen on.

Audio reaches the car over its Bluetooth, the same path Android Auto uses.

## Will it work in my car?

X3Pro targets head units that use **CarbitLink**, **EasyConnection** or
**QDLink** (often shown on the car as a "phone link" app). That covers many
units from Geely, Chery, Jetour, BAIC, JAC, GAC, Proton and similar. It is
not possible to guarantee a specific car without testing — if you try it,
open an issue with the car model/year, the phone-link app's name, whether you
used cable or wireless, and the result.

**You need:** an Android 10+ phone with Android Auto, a compatible head unit,
and either a USB data cable or Wi-Fi turned on.

## Setup

The app walks you through this the first time:

1. Grant notifications, location and microphone permissions.
2. Turn on Android Auto developer mode: open Android Auto's settings and tap
   **Version** ten times.
3. In the app, tap **Start head unit server**.
4. Connect:
   - **Wireless:** tap **Connect wirelessly**, pick your car, and keep the car
     screen on its phone-link page.
   - **Cable:** plug the phone into the car and choose X3Pro (and *Always*).

Every drive after that: plug in, or open X3Pro and it finds your car.

## Ground rules

No protocol detail — CarbitLink's or QDLink's wire format, or Android Auto's —
is ever guessed. Every claim traces to a decompiled-source reference, a cited
open-source implementation (`opencardev/aasdk`, `opencardev/openauto`), or a
live capture. Anything unconfirmed is marked `UNKNOWN` rather than filled in
with a plausible guess. This is personal interoperability work on hardware the
owner already owns.

## Project layout

- `app/` — the Android app: wireless/USB transport, the Android Auto receiver
  (`app/src/main/kotlin/app/aadrive/aa/`), the CarbitLink capture/video
  pipeline, the Compose phone UI, the car screens, media, settings, diagnostics.
- `protocol/` — isolated module for the reverse-engineered CarbitLink wire
  protocol.
- `claude/` — working notes: ground rules, roadmap, handoff, AA findings.

## Building

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK installs as `app.x3pro`, alongside any other build.

## Credits & license

X3Pro is a fork of [**CarAALink**](https://github.com/JObersi10/CarAALink),
and builds on its Android Auto receiver and CarbitLink work.

Licensed under **GPL-3.0** — see [LICENSE](LICENSE). As a derived work, this
project stays GPL-3.0.

## X3Pro system information screen

The app now includes a car-screen-only information page. It displays USB accessory
manufacturer/model metadata and the display width/height reported by the head unit
in its `CONFIG_CAPTURE` message. Connection counters/status are shown separately.
It deliberately does not infer the head unit's Android version, CPU, RAM, storage,
or firmware from the phone or USB accessory descriptors; those fields remain
unavailable until the head unit exposes a verified source for them.


## X3Pro system information update

This source package includes the car-screen-only System Information page. It displays only values actually available from the current connection/session (such as USB accessory identity, reported display dimensions, connection state, and byte counters). It does not claim that the phone's own Android/CPU/RAM values belong to the car head unit.

### Resource compilation fix

The `ui_system_info_source_note` string was rewritten in the default, Arabic, and French resource files using plain XML-safe text. This avoids the malformed Unicode escape reported by AAPT in the earlier Windows build log.

### Build on Windows

From the project root, run:

```bat
 gradlew.bat clean
 gradlew.bat :app:assembleDebug
```

The APK, if the build succeeds, is generated at `app\build\outputs\apk\debug\app-debug.apk`.

## 1.0.5 connection-counter correction

The live USB ADB transport now updates the system-information byte counters
when bytes are successfully read from the accessory and when outbound ADB
packets are successfully flushed. The counters are reset when a new USB
session starts. Previously, the displayed counters were updated by the
standalone diagnostic sniffer/probe only, so they could remain `0 B` during a
normal session even when the transport was active. These counters measure raw
ADB transport traffic; they do not by themselves prove that video frames are
being decoded or displayed by the head unit.


## 1.0.10 build-pipeline correction

- Kept the project on Gradle 8.9, which satisfies Android Gradle Plugin 8.5.2.
- Replaced the CI action references with stable major versions (`checkout@v4`,
  `setup-java@v4`, `setup-gradle@v4`, `setup-android@v3`, and
  `upload-artifact@v4`).
- Added manual workflow dispatch, explicit SDK installation, wrapper
  verification, unit-test execution, and failure diagnostics.
- The CI build now uses the checked-in Gradle wrapper instead of relying on a
  runner-installed Gradle version.

Build from the repository root:

```bash
chmod +x ./gradlew
./gradlew --version
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The required toolchain is JDK 17, Gradle 8.9 via the wrapper, Android SDK
platform 34, and Android build-tools 34.0.0.

## TITAN Intelligence Suite (v1.1.0)

The home screen now includes **TITAN Intelligence Center** with nine workspaces:

1. **TITAN Deep Scanner** — opens the existing read-only deep diagnostics collector.
2. **TITAN USB Forensics** — inspects Android USB Host/Accessory visibility and interface descriptors through the supported Android APIs.
3. **TITAN PXC Protocol Analyzer** — parses the locally cached, redacted PXC `CLIENT_INFO` metadata. This is not a raw USB packet capture.
4. **TITAN ADB Discovery** — detects observable ADB interface hints; it does not guess credentials or bypass pairing.
5. **TITAN Capability Discovery** — displays PXC-advertised features and separates them from verified access.
6. **TITAN Control Center** — shortcuts to existing preview/developer functions; remote head-unit control is not claimed unless a supported interface is confirmed.
7. **TITAN APK Deployment** — opens Android's document picker and official package installer. The user must grant the source permission and approve installation. This installs on the phone; it does not remotely install to the head unit.
8. **TITAN AI Intelligence** — local rule-based evidence assessment; no cloud AI service is called.
9. **TITAN Reports & Export** — shares redacted TXT and JSON evidence reports.

All modules are evidence-first. USB/PXC visibility is not proof of ADB shell, root, head-unit APK installation, or remote touch control. Arbitrary USB bus sniffing and undocumented commands are not performed.
