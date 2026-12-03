# X3Pro 1.0.3 — Security review and hardening

This review is based on static inspection of the source archive. It is not a malware verdict and does not replace runtime testing on a dedicated device.

## Changes in this hardened source

- YouTube car WebView top-level navigation now requires HTTPS and is limited to `youtube.com` subdomains and `youtu.be`. This reduces the chance that the keyboard JavaScript bridge is carried onto an unrelated website.
- YouTube sign-in WebView top-level navigation now requires HTTPS and is limited to YouTube and Google domains, which are the domains needed for the sign-in flow.
- Update metadata is no longer trusted blindly for navigation/download: the release page and APK URL must use HTTPS on `github.com` before they are opened or passed to DownloadManager.

## Findings that remain / need device validation

1. `app/src/main/kotlin/app/x3pro/aa/AaIdentity.kt` creates a permissive `X509TrustManager` whose trust callbacks accept every peer certificate. This is a real TLS peer-authentication weakness. It appears to have been introduced for Android Auto interoperability diagnostics. Replacing it with normal system trust or a certificate pin without observing the actual Android Auto peer certificate can break the Android Auto handshake. Do not treat this as fixed; capture and validate the real peer certificate on the target phone/head-unit pairing, then implement a narrowly scoped pin/trust policy.
2. `app/src/main/res/xml/network_security_config.xml` permits cleartext traffic globally to support user-selected HTTP radio streams. This broadens exposure. A future change should move radio playback to HTTPS where available and disable global cleartext, or explicitly isolate the HTTP radio exception in the networking layer.
3. `headunit.key` is a publicly circulated Android Auto head-unit interoperability credential according to the accompanying `assets/aa/PROVENANCE.md`; it is not a unique X3Pro secret. Nevertheless, bundling a third-party private key has provenance/licensing and impersonation implications. Replace it with a credential you are authorized to distribute if you publish the app.
4. Accessibility and microphone permissions are powerful but correspond to visible app features (Android Auto server automation, audio capture). Keep their activation user-initiated and explain the purpose in the UI. The accessibility service implementation is armed for a short window rather than continuously automating unrelated screens.
5. The app captures its own process logcat output locally. Review exported diagnostic logs before sharing them because logs can contain device/network metadata.

## Build status

The Android build could not be run in this environment because Gradle 8.9 was not cached and network access to `services.gradle.org` was unavailable. Open the project in Android Studio and run `:app:assembleDebug`, then test YouTube sign-in, car-side YouTube navigation, update checks, and Android Auto pairing on the target hardware.


## 1.0.4 diagnostic update

The connection diagnostics screen now runs read-only checks for common setup prerequisites and offers an explicit Android Sharesheet action for the latest local log. No log is transmitted automatically. Logs may contain device/network metadata; review them before sharing. The existing permissive TLS trust manager remains a known security limitation and was deliberately not changed in this update because its trust policy must be validated against a real Android Auto pairing before changing handshake behavior.
