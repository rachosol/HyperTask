<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="HyperTask Logo" />

# HyperTask

**100% local `IF → THEN → ON EXIT` visual automation engine crafted for Xiaomi HyperOS & Android**

[![Platform](https://img.shields.io/badge/Platform-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![License](https://img.shields.io/badge/License-MIT-00C853?style=flat-square)](#author--license)
[![Latest Release](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="README.md"><strong>English</strong></a> ·
  <a href="docs/i18n/README.es.md">Español</a> ·
  <a href="docs/i18n/README.pt.md">Português</a> ·
  <a href="docs/i18n/README.fr.md">Français</a> ·
  <a href="docs/i18n/README.de.md">Deutsch</a> ·
  <a href="docs/i18n/README.it.md">Italiano</a> ·
  <a href="docs/i18n/README.zh-CN.md">简体中文</a> ·
  <a href="docs/i18n/README.ja.md">日本語</a> ·
  <a href="docs/i18n/README.ko.md">한국어</a> ·
  <a href="docs/i18n/README.ru.md">Русский</a>
</p>

</div>

---

## Screenshots

<div align="center">

| Routines & Quick Templates | Block Studio (`IF → THEN → ON EXIT`) | Monitor, Sensors & ADB Mode |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01_home.png" width="240" alt="HyperTask Home - Routines and Templates" /> | <img src="docs/screenshots/02_studio.png" width="240" alt="HyperTask Studio - Visual Block Builder" /> | <img src="docs/screenshots/03_monitor.png" width="240" alt="HyperTask Monitor - Live Sensors and ADB Mode" /> |

</div>

---

## Key Features

- **45 Modular Automation Blocks (19 Conditions + 26 Actions):** Combine Time & Days (including overnight windows), GPS Geofences, Wi-Fi SSID, Portable Hotspot, 4G/5G Mobile Data, Airplane Mode, VPN, NFC, Bluetooth devices, Wired Headset, Media Playback, Battery, Charging type, Screen/Orientation/Brightness, Foreground App (`UsageStats`), and Notification keywords with rich system, audio, display, media, TTS voice, and flow-control actions.
- **Visual Drag-and-Drop Block Studio:** Build routines effortlessly using a compact, expandable 2-column palette with instant search and category filters, **AND / OR** logic switching, and color-coded routine tags.
- **Automatic Reverse & Exit Actions (`ON EXIT`):** Enable **Revert on exit** to automatically undo reversible toggles (Hotspot, Wi-Fi, Bluetooth, Sound, Volume, Brightness, Dark Mode, DND, Rotation) the moment conditions stop matching, or chain custom exit actions—plus live **Test entry** and **Simulate exit** execution modes.
- **Native HyperOS Integration, Optional ADB Mode & Self-Healing Accessibility:** Works out of the box in Standard Mode using safe system quick-panel fallbacks. Unlock silent background toggles—including an autonomous native Accessibility Service for Portable Hotspot (entry & `ON EXIT` revert) with zero external dependencies, automatic post-APK-update `AccessibilityWatchdog` recovery, and a live status/repair card in **Monitor**—via one-click Windows/macOS scripts in [`adb-unlocker/`](adb-unlocker/).
- **10 Languages & Android 13+ Per-App Language:** Full localization in English, Spanish, Portuguese, French, German, Italian, Simplified Chinese, Japanese, Korean, and Russian, with grammatical pluralization and live hot-reload on language change.
- **100% Local, Private & Portable:** Zero accounts, zero cloud servers, zero analytics. Export and import all routines anytime as portable JSON backups directly from the **Monitor** tab.

---

## Permissions & Privacy

**All processing happens 100% locally on your device.** HyperTask contains no tracking SDKs, sends no telemetry, and never connects to external servers. Sensitive permissions are requested strictly on demand when you add a block that requires them.

| Permission | Purpose | Optional? |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | Keeps the 24/7 local routine monitor alive with a persistent foreground notification and restores it after reboot. | Optional (only if 24/7 Engine is enabled) |
| `POST_NOTIFICATIONS` | Displays the persistent engine status indicator and custom routine alert notifications. | Optional |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Evaluates GPS geofences and reads the connected Wi-Fi SSID, including while the screen is off (Android OS requirement). | Optional |
| `BLUETOOTH_CONNECT` | Lists paired Bluetooth devices and detects device connect/disconnect triggers. | Optional |
| `READ_PHONE_STATE` | Detects active 4G/LTE vs. 5G NR cellular network conditions. | Optional |
| `ACCESS_NOTIFICATION_POLICY` | Allows changing Do Not Disturb and Silent ringer modes. | Optional |
| `WRITE_SETTINGS` | Adjusts screen brightness, screen timeout, and auto-rotation lock. | Optional |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Triggers routines when notifications arrive from specific apps or match keywords. | Optional |
| `PACKAGE_USAGE_STATS` | Detects foreground app open/close events without requiring Accessibility for app tracking. | Optional |
| `WRITE_SECURE_SETTINGS` & `DUMP` *(ADB)* | Unlocks silent background toggles (Airplane Mode, Mobile Data, GPS, Hotspot, Dark Mode, Reading Mode) and auto-enables the native Hotspot Accessibility helper. | Optional (ADB Advanced Mode) |
| `BIND_ACCESSIBILITY_SERVICE` | Used exclusively to automate protected HyperOS toggles such as Portable Hotspot when routines run. | Optional |

> **USB Debugging Safety & Disclaimer:** If you enable optional **ADB Advanced Mode**, once you see the green **ADB Mode Active** badge in the **Monitor** tab, you may safely turn off **USB Debugging** on your phone—granted privileges persist permanently across reboots and app updates. HyperTask and the `adb-unlocker/` scripts are provided **"as-is"** without warranty; ADB Advanced Mode and system automations are optional tools used solely at the user's own risk.

---

## Installation & Requirements

- **Minimum Android Version:** Android 7.0 Nougat (**API 24+**)
- **Recommended Environment:** **Xiaomi HyperOS 4.0+** / Android 13+ (for Per-App Language settings)
- **Download APK:** Grab the latest signed release from [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases).

### Recommended HyperOS Background Setup
1. Long-press the **HyperTask** icon → **App info**.
2. Enable **Autostart** (*Background autostart*).
3. Set **Battery saver** to **No restrictions**.
4. *(Recommended)* Lock HyperTask in the Recents overview to prevent aggressive RAM cleanup.
5. *(Optional)* Run the autonomous Windows or macOS script in [`adb-unlocker/`](adb-unlocker/) to unlock silent ADB mode, then tap **Verify** in **Monitor → Advanced Mode (ADB)**.

---

## Architecture & Tech Stack

- **Language & Concurrency:** Kotlin 2.4, Kotlin Coroutines, and `StateFlow` / `Flow` reactive pipelines.
- **UI & Design System:** 100% Jetpack Compose with Material Design 3, adaptive `NavigationBar` / `NavigationRail` layouts, and localized `plurals` + `localeConfig` hot-reload.
- **Architecture:** Clean MVVM (`MainViewModel` + `AppContainer` manual constructor DI) with modular automation engine (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **Persistence:** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, explicit schema migrations), Jetpack DataStore Preferences, and Moshi codegen for portable JSON backup/restore.
- **System APIs:** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager` (flashlight), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService`, and native `AccessibilityService`.

---

## Author & License

Created and maintained by **Ramiro Choperena** — [github.com/rachosol](https://github.com/rachosol).

Distributed under the **MIT License**. See the repository license terms for full details.
