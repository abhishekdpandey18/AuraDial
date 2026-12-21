# AuraDial

AuraDial is an offline-first Android phone dialer built with Kotlin, Jetpack Compose, Material 3, Room, and Preferences DataStore. It declares zero `INTERNET` permission and stores all contacts cache, call notes, speed dials, blocking rules, audit logs, and customization settings strictly on device.

## Architecture Lock

- **DI:** Lightweight manual `AppContainer` initialized lazily in `OneDialApp` (no Hilt).
- **Video Call Backgrounds:** Lifecycle-aware `VideoView` with deferred attach and static-frame fallback on low-RAM devices (no Media3).
- **Callback Reminders:** `AlarmManager` + `BroadcastReceiver` (`CallbackReminderScheduler`, no WorkManager).
- **Serialization & Utilities:** `org.json.JSONObject`, pure-Kotlin vCard QR matrix encoder (`VCardQrEncoder`), and OS `KeyguardManager` device lock (`PrivacyLockGate`) with zero extra third-party dependencies.
- **Icons:** Local Material Vector Drawables via `OneDialIcons.kt` (no `material-icons-core` or `material-icons-extended`).

## Key Features

- **Instant Incoming-Call Wake:** Lazy `AppContainer`, bounded 500-entry `CallerFastCache`, fire-first `OneDialInCallService` with `USE_FULL_SCREEN_INTENT`, pitch-black `Theme.OneDial.InCall`, `InCallActivity` screen wake & high-refresh-rate selection, and deferred `VideoView` crossfade.
- **120Hz Motion Engine:** Shared `OneDialMotion` springs, zero-allocation swipe gestures, `awaitFirstDown` keypad feedback, GPU-transformed header collapse, and mounted top-3 tabs (`Keypad`, `Recents`, `Contacts`).
- **Smart Keypad & T9:** Exact/substring T9 matching, dual-SIM quick calling, DTMF tones, and collapsible keypad density.
- **Recents & History:** Dual-stage swipe gestures (Call, secondary SIM / WhatsApp deep swipe, SMS), grouped call history sheets, and missed-call badges.
- **Contacts & A–Z Scroller:** Canvas-drawn A–Z fast-scroller with floating spring bubble, substring highlighting, duplicate-number detector, ICE emergency banner, favorites reordering, Work/Event badges, pure-Kotlin vCard QR code dialog, and `FileProvider` `.vcf` sharing.
- **Live Caller Studio:** Live `Incoming` / `Ongoing` preview, on-demand in-memory `Test Call` simulator (never writes to Room or system `CallLog`), `VideoView` looping video backgrounds, API 33+ AGSL `RuntimeShader` animated mesh gradients (Canvas fallback on API 24–32), and Dynamic Contrast Guard.
- **Offline Call Protection:** `OneDialCallScreeningService` with wildcard `140*` prefix rules, Contacts-Only mode, Silent Drop vs Reject, Quiet Hours with VIP/starred and repeat-caller (2 calls / 3 min) bypasses, local Blocked Call Audit Log, `FLAG_SECURE` privacy screen, and OS device lock for Notes & Stats.
- **Analytics, Speed Dial & Settings:** Canvas 24-hour Peak Hours chart with SQL aggregates, visual 3×3 Speed Dial grid with WhatsApp/Telegram/Signal actions, zero-clutter 10-layer Settings with live search, 5 built-in presets, atomic `AtomicFile` JSON backup/restore (`auradial_backup_v2.json`), Wipe Local Data, 4 launcher shortcuts (`Keypad`, `Favorites`, `Missed`, `Test Call`), and Diagnostics with `SlowFrameTracker`.

## Real Device Data & Privacy

- Reads exclusively from Android `ContactsContract` and `CallLog.Calls` (synced locally into Room) with zero bundled sample contacts, fake logs, or personal data.
- Declares no `INTERNET` permission and sets `android:allowBackup="false"`.
- Release builds strip `Log.d`, `Log.v`, and `Log.i` via R8 rules.
- No secrets, API keys, or release keystores are committed to this repository.

## Package & Application IDs

- **Release:** `com.auradial.app` (`AuraDial`)
- **Debug:** `com.auradial.app.debug` (`AuraDial Dev`)

## Build & Install

```bash
# Run local JVM unit and Robolectric tests
./gradlew :app:testDebugUnitTest

# Build installable debug APK
./gradlew :app:assembleDebug

# Build shrunk release APK / AAB
./gradlew :app:assembleRelease :app:bundleRelease

# Install debug APK to a connected device
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Inspect release APK size and breakdown (requires Android SDK build-tools / cmdline-tools)
apkanalyzer apk file-size app/build/outputs/apk/release/app-release.apk
apkanalyzer apk summary app/build/outputs/apk/release/app-release.apk
```

## Release Signing (Local / CI)

Generate a private upload keystore outside version control:

```bash
keytool -genkeypair -v -keystore release.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Configure signing via environment variables (used directly by `app/build.gradle.kts`):

- `KEYSTORE_PATH` — path to your `release.jks`
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key password

A template is provided in `keystore.properties.example`. Never commit `*.jks`, `*.keystore`, `keystore.properties`, or `.env` files.
