<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="108" alt="AuraDial app icon" />

# AuraDial

**An offline-first, 120Hz Android phone dialer with Pro Caller Studio, smart T9 intelligence, One UI Missed Call Alerts, and zero network permissions.**

<sub>✨ Vibecoded using **Google AI Studio**</sub>

[![Android CI](https://github.com/abhishekdpandey18/AuraDial/actions/workflows/android-ci.yml/badge.svg)](https://github.com/abhishekdpandey18/AuraDial/actions/workflows/android-ci.yml)
![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024–37)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Vibecoded](https://img.shields.io/badge/Vibecoded%20with-Google%20AI%20Studio-8E75B2?logo=google&logoColor=white)
![Offline](https://img.shields.io/badge/INTERNET%20Permission-None%20(100%25%20Offline)-00C853)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

[Screenshots](#-screenshots) · [Features](#-key-features) · [Architecture](#-architecture-lock) · [Privacy](#-privacy-by-design) · [Build & Install](#-build--install) · [Releases](https://github.com/abhishekdpandey18/AuraDial/releases)

</div>

---

## 📸 Screenshots

<div align="center">
<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/01_keypad_t9.png" width="205" alt="AuraDial Smart Keypad with T9 search highlighting" />
      <br /><sub><b>Smart Keypad &amp; T9</b><br />Accent-insensitive matching &amp; speed dial hints</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/02_recents.png" width="205" alt="AuraDial Grouped Recents with SIM chips and inline call notes" />
      <br /><sub><b>Grouped Recents</b><br />SIM badges, inline notes &amp; dual-stage swipes</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/03_contacts.png" width="205" alt="AuraDial Contacts with ICE Emergency card, Favorites, and A-Z scroller" />
      <br /><sub><b>Contacts &amp; A–Z Scroller</b><br />ICE banner, favorites strip &amp; Canvas index</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/04_incall_incoming.png" width="205" alt="AuraDial Live Incoming Call Screen with Velvet Violet gradient, pulse ring, and caller note" />
      <br /><sub><b>Incoming Call Screen</b><br />Pulse rings, live gradients &amp; city lookup</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/05_incall_ongoing.png" width="205" alt="AuraDial Ongoing Active Call dock with Aurora Green mesh" />
      <br /><sub><b>Active Call Dock</b><br />Dual-SIM, CallEndpoint routing &amp; live notes</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/06_insights_stats.png" width="205" alt="AuraDial Offline Call Insights with KPI cards and 24-hour peak hours chart" />
      <br /><sub><b>Call Insights &amp; Charts</b><br />7-day trends &amp; 24-hour peak hours Canvas</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/07_caller_studio.png" width="205" alt="AuraDial Live Caller Studio with Contact Call Screens and Framing editor" />
      <br /><sub><b>Live Caller Studio</b><br />Per-contact call screens, swatches &amp; Test Ring</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/08_settings_hub.png" width="205" alt="AuraDial grouped dark Settings Hub" />
      <br /><sub><b>Grouped Settings Hub</b><br />Searchable sections &amp; 10 customization layers</sub>
    </td>
  </tr>
</table>

<br />

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/09_missed_call_alerts.png" width="235" alt="AuraDial One UI Missed Call Alerts customization and live notification preview" />
      <br /><sub><b>One UI Missed Call Alerts</b><br />7 style presets, lock-screen privacy, vibration patterns &amp; quick actions</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/10_framing_studio.png" width="235" alt="AuraDial Pro Framing and Color studio with zoom, pan, rotate, mirror, color grading, and video loop controls" />
      <br /><sub><b>Pro Framing &amp; Video Studio</b><br />Pinch/drag zoom &amp; pan, rotation, mirror, color grading, playback speed &amp; loop trim</sub>
    </td>
  </tr>
</table>
</div>

---

## ✨ Key Features

| Area | What's Built |
| :--- | :--- |
| ⚡ **Instant Call Wake** | Lazy `AppContainer`, bounded 500-entry `CallerFastCache`, `OneDialInCallService` with `USE_FULL_SCREEN_INTENT`, pitch-black `Theme.OneDial.InCall`, high-refresh-rate window selection, and deferred `VideoView` crossfade. |
| 🎨 **Pro Caller & Framing Studio** | Global & per-contact Call Screens manager (`ContactCallScreensSheet`), interactive pinch/drag pan & zoom framing, rotation (`0°–270°`), mirror flip, brightness/contrast/saturation grading, video speed (`0.5x–1.5x`) & loop range trimming, pulse ring styles, API 33+ AGSL `RuntimeShader` gradients (Canvas fallback on API 24–32), and in-memory `Test Ring` simulator. |
| 🔔 **Missed Call Alerts** | Offline `MissedCallNotificationManager` with 7 style presets (`Classic`, `Dark Pill`, `AMOLED`, `Accent Glow`, `Compact`, `VIP Card`, `Stealth`), custom avatar shapes, lock-screen redaction modes, 4 vibration patterns, interactive live preview, and up to 3 quick actions (`Call back`, `Message`, `WhatsApp`, `Remind 15m`). |
| 🔍 **Smart Keypad & T9** | Accent-insensitive NFD T9 matching (`word-prefix`, `acronym`, `fuzzy`), locale-aware formatting, hand-shift alignment modes, configurable DTMF tones/length, dual-SIM quick calling, and collapsible density. |
| 📞 **Recents & Contacts** | Dual-stage `SwipeableOneUiRow` gestures (Call, `SIM 2` / `WhatsApp` / `Video` deep swipe, SMS), grouped timelines, Canvas A–Z fast scroller with spring letter bubble, ICE emergency banner, duplicate detector, offline vCard QR sharing (`VCardQrEncoder`), and `FileProvider` `.vcf` export. |
| 🛡️ **Offline Call Protection** | `OneDialCallScreeningService` with wildcard `140*` rules, Contacts-Only mode, Silent Drop vs Reject, Quiet Hours (with starred VIP & 3-min repeat-caller bypasses), local Blocked Call Audit Log, `FLAG_SECURE`, and OS `KeyguardManager` gate for Notes & Stats. |
| 📊 **10-Layer Settings & Backup** | Grouped searchable Settings hub covering 10 layers (typography, borders, tabs, gestures, scroller, SIMs, protection, motion presets), SQL-backed Insights & 24h Peak Hours chart, 3×3 Speed Dial grid, `AtomicFile` JSON backup/restore (`auradial_backup_v2.json`), Wipe Local Data, and `SlowFrameTracker` diagnostics. |

---

## 🧱 Architecture Lock

AuraDial intentionally avoids heavy frameworks and runtime bloat:

- **Dependency Injection:** Manual lazy `AppContainer` initialized in `OneDialApp` (no Hilt/Dagger).
- **Video Call Backgrounds:** Lifecycle-aware Android `VideoView` with post-frame attach, audio/speed/loop controls, and static gradient fallback on low-RAM devices (no Media3/ExoPlayer).
- **Reminders:** Native `AlarmManager` + `BroadcastReceiver` via `CallbackReminderScheduler` (no WorkManager).
- **Serialization & Utilities:** Stdlib `org.json.JSONObject`, pure-Kotlin `VCardQrEncoder`, offline `OfflineAreaCodeLookup`, and OS `KeyguardManager` via `PrivacyLockGate`.
- **Icons:** Local Material Vector Drawables via `OneDialIcons.kt` (no `material-icons-core` or `material-icons-extended`).

<details>
<summary><b>Tech Stack &amp; Dependency Versions</b></summary>

| Component | Version / Library |
| :--- | :--- |
| Language & JVM | Kotlin `2.4.21` · Java `11` bytecode (`JDK 21` in CI) |
| Android SDK | `minSdk 24` · `compileSdk 37` · `targetSdk 37` |
| UI & Motion | Jetpack Compose BOM `2026.06.01` · Material 3 · Custom `OneDialMotion` |
| Local Storage | Room `2.7.0` (KSP) · Preferences DataStore `1.1.7` |
| Image Loading | Coil Compose `2.7.0` |
| Testing | JUnit 4 · Robolectric `4.16.1` · Compose UI Test · Room in-memory tests (55 tests across 13 suites) |

</details>

---

## 🔒 Privacy by Design

- **Zero `INTERNET` permission** declared in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) — nothing can leave your device over the network.
- **`android:allowBackup="false"`** prevents unencrypted OS/cloud auto-backups of call logs, notes, and rules.
- **100% Real Device Data:** Reads strictly from local `ContactsContract` and `CallLog.Calls` into Room, with zero bundled fake contacts or telemetry.
- **Hardened Release Builds:** R8 minification & resource shrinking strip `Log.d`, `Log.v`, and `Log.i` calls.
- **Clean Local Wipe:** Erase Room caches, saved call studio media, and DataStore settings in one tap from Settings.

---

## 📦 Package IDs

| Variant | Application ID | Display Name |
| :--- | :--- | :--- |
| **Release** | `com.auradial.app` | `AuraDial` |
| **Debug** | `com.auradial.app.debug` | `AuraDial Dev` |

---

## 🛠️ Build & Install

```bash
# Run unit tests (JVM + Robolectric + Room)
./gradlew :app:testDebugUnitTest

# Build an installable debug APK
./gradlew :app:assembleDebug

# Run Android Lint verification
./gradlew :app:lintDebug

# Install debug APK onto a connected device
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Build shrunk & obfuscated release APK / AAB (requires signing config)
./gradlew :app:assembleRelease :app:bundleRelease
```

### Release Signing (Local / CI)

Generate a private upload keystore outside version control:

```bash
keytool -genkeypair -v -keystore release.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Configure environment variables read by [`app/build.gradle.kts`](app/build.gradle.kts):

- `KEYSTORE_PATH` — path to your `.jks` keystore file
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key password

A template is provided in [`keystore.properties.example`](keystore.properties.example). Never commit `*.jks`, `*.keystore`, `keystore.properties`, or `.env` files.

---

<div align="center">
  <sub>Vibecoded using Google AI Studio · Built with Kotlin &amp; Jetpack Compose · Licensed under <a href="LICENSE">MIT</a></sub>
</div>
