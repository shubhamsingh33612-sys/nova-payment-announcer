# NOVA Payment Announcer (Native Android)

A free, privacy-first native Android application built with **Kotlin**, **Jetpack Compose**, and **Android Text-to-Speech** to announce supported incoming UPI payment notifications in **Hindi** — even when the UI is closed or the screen is locked.

## Design System — NOVA Aura Fusion
- Crisp white background (`#FFFFFF`)
- Electric Blue primary accent (`#2563EB`)
- Light Blue secondary accent (`#60A5FA`)
- No cyan accents, no subscriptions, no paid APIs, no banking credentials required

## Key Features
1. **Hindi Text-to-Speech** (`HindiTtsManager.kt`) with offline-preferred **female Hindi voice** selection when installed on the device TTS engine.
2. **Test Sound** button right on the Dashboard and Settings screen.
3. **User-Authorized `NotificationListenerService`** (`UpiNotificationListenerService.kt`) listening strictly to supported UPI packages (`PhonePe`, `Google Pay`, `Paytm`, `BHIM`, `Amazon Pay`, `BharatPe`, `CRED`, `Navi`, `super.money`, `WhatsApp`, `MobiKwik`).
4. **Incoming-Only Safety Parser** (`UpiNotificationParser.kt`) that rejects outgoing/debit payments, OTP/PIN/credential messages, promotional offers, and unclear amounts without guessing.
5. **Duplicate Suppression** (`DuplicateGuard.kt`) preventing repeated announcements for updated/grouped notifications inside a configurable window.
6. **Background Operation & Recovery**:
   - `AnnouncerForegroundService` (`foregroundServiceType="specialUse"`)
   - `BootCompletedReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`)
   - Audio focus ducking + brief playback wake lock
   - Setup guidance for Notification Access, Post Notifications (Android 13+), Battery Optimization, and OEM Auto-start.
7. **Local SQLite History** (`PaymentHistoryStore.kt`) — 100% on-device, zero cloud uploads, zero KSP/annotation version mismatch risk.

## Payment Safety Notice
Notifications are **device alerts, not bank verification**. Always confirm credited funds inside your official UPI or bank app before releasing goods or services. This app never asks for your UPI PIN, OTP, passwords, or banking credentials.

## Build & Run (Android Studio)
1. Open this folder in **Android Studio Ladybug (2024.2.1)+** or newer.
2. Let Gradle sync (uses Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, minSdk 26).
3. Run unit tests:
   ```bash
   gradle testDebugUnitTest
   ```
4. Build an installable Debug APK:
   ```bash
   gradle assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
5. Or push to GitHub to run `.github/workflows/android-debug-apk.yml` and download the built APK artifact directly from GitHub Actions.

## Android Background Limitations
- Android does not allow any app to run automatically after a user **Force Stop** until the user opens the app again.
- Aggressive OEM battery killers (Xiaomi MIUI/HyperOS, Realme, Oppo, Vivo, Samsung Sleeping Apps) may pause the listener unless Unrestricted battery mode and Auto-start are enabled.
- Re-toggle Notification Access if Android suspends binding after an OS upgrade.
