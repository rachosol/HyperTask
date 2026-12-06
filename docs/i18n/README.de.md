<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="HyperTask Logo" />

# HyperTask

**100 % lokale visuelle `WENN → DANN → BEI ENDE`-Automatisierungs-Engine für Xiaomi HyperOS & Android**

[![Plattform](https://img.shields.io/badge/Plattform-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![Lizenz](https://img.shields.io/badge/Lizenz-MIT-00C853?style=flat-square)](#autor-und-lizenz)
[![Neuestes Release](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md"><strong>Deutsch</strong></a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## Screenshots

<div align="center">

| Routinen & Schnellvorlagen | Baustein-Studio (`WENN → DANN → BEI ENDE`) | Monitor, Sensoren & ADB-Modus |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask Start - Routinen und Vorlagen" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask Studio - Visueller Baustein-Editor" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask Monitor - Live-Sensoren und ADB-Modus" /> |

</div>

---

## Hauptfunktionen

- **45 modulare Automatisierungsblöcke (19 Bedingungen + 26 Aktionen):** Kombiniere Zeit & Tage (inkl. Nachtzeitfenster über Mitternacht), GPS-Geofences, WLAN-SSID, Hotspot, 4G/5G-Mobilfunkdaten, Flugmodus, VPN, NFC, Bluetooth-Geräte, kabelgebundene Kopfhörer, Medienwiedergabe, Akku, Ladeart, Bildschirm/Ausrichtung/Helligkeit, Vordergrund-App (`UsageStats`) und Benachrichtigungs-Schlüsselwörter mit System-, Audio-, Anzeige-, Medien-, TTS-Sprach- und Ablaufaktionen.
- **Visuelles Drag-&-Drop-Studio:** Erstelle Routinen über eine kompakte, erweiterbare 2-Spalten-Palette mit Sofortsuche, Kategoriefiltern, **UND / ODER**-Logik und farbcodierten Routinen-Labels.
- **Automatische Rücksetz- & Beenden-Aktionen (`BEI ENDE`):** Aktiviere **Bei Ende zurücksetzen**, um umkehrbare Schalter (Hotspot, WLAN, Bluetooth, Ton, Lautstärke, Helligkeit, Dunkelmodus, Nicht stören, Drehung) automatisch zurückzusetzen, sobald die Bedingungen nicht mehr zutreffen, oder ergänze eigene Beenden-Aktionen — inklusive Live-Modi **Start testen** und **Ende simulieren**.
- **Native HyperOS-Integration, optionaler ADB-Modus & selbstheilende Bedienungshilfe:** Funktioniert sofort im Standardmodus mit sicheren System-Schnellpanels als Fallback. Schalte stille Hintergrund-Umschaltungen frei — inklusive eigenem nativen Bedienungshilfe-Dienst für den WLAN-Hotspot (Start & `BEIM BEENDEN`-Rücksetzung) ohne externe Abhängigkeiten, automatischer `AccessibilityWatchdog`-Reparatur nach APK-Updates und Live-Status-/Neustart-Karte im **Monitor** — über die Skripte für Windows/macOS in [`adb-unlocker/`](../../adb-unlocker/).
- **10 Sprachen & Android 13+ App-Sprache:** Vollständige Lokalisierung auf Deutsch, Englisch, Spanisch, Portugiesisch, Französisch, Italienisch, Chinesisch (vereinfacht), Japanisch, Koreanisch und Russisch mit grammatikalischen Pluralformen und Live-Hot-Reload beim Sprachwechsel.
- **100 % lokal, privat & portabel:** Keine Konten, keine Cloud-Server, keine Analysen. Exportiere und importiere alle Routinen jederzeit als JSON-Backup im Tab **Monitor**.

---

## Berechtigungen und Datenschutz

**Die gesamte Verarbeitung erfolgt 100 % lokal auf deinem Gerät.** HyperTask enthält keine Tracking-SDKs, sendet keine Telemetrie und verbindet sich nie mit externen Servern. Sensible Berechtigungen werden ausschließlich bei Bedarf angefordert, wenn du einen entsprechenden Block hinzufügst.

| Berechtigung | Zweck | Optional? |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | Hält die lokale 24/7-Engine mit dauerhafter Benachrichtigung im Hintergrund aktiv und startet sie nach einem Neustart wieder. | Optional (nur bei aktivierter 24/7-Engine) |
| `POST_NOTIFICATIONS` | Zeigt die Statusanzeige der Engine sowie benutzerdefinierte Routinen-Benachrichtigungen an. | Optional |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Prüft GPS-Geofences und liest die verbundene WLAN-SSID aus, auch bei ausgeschaltetem Bildschirm (Android-Anforderung). | Optional |
| `BLUETOOTH_CONNECT` | Listet gekoppelte Bluetooth-Geräte auf und erkennt Verbindungs-/Trennungsereignisse. | Optional |
| `READ_PHONE_STATE` | Erkennt aktive 4G/LTE- gegenüber 5G-NR-Mobilfunknetzen. | Optional |
| `ACCESS_NOTIFICATION_POLICY` | Ermöglicht das Umschalten von „Nicht stören“ und vollständigem Lautlos-Modus. | Optional |
| `WRITE_SETTINGS` | Passt Bildschirmhelligkeit, Display-Timeout und Bildschirmdrehung an. | Optional |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Löst Routinen bei Benachrichtigungen bestimmter Apps oder Schlüsselwörter aus. | Optional |
| `PACKAGE_USAGE_STATS` | Erkennt das Öffnen/Schließen von Apps ohne Bedienungshilfe-Berechtigung für App-Tracking. | Optional |
| `WRITE_SECURE_SETTINGS` & `DUMP` *(ADB)* | Ermöglicht stille Hintergrund-Umschaltungen (Flugmodus, Mobile Daten, GPS, Hotspot, Dunkelmodus, Lesemodus) und aktiviert den nativen Hotspot-Helfer. | Optional (Erweiterter ADB-Modus) |
| `BIND_ACCESSIBILITY_SERVICE` | Wird ausschließlich genutzt, um geschützte HyperOS-Schalter wie den mobilen Hotspot zu automatisieren. | Optional |

> **USB-Debugging-Sicherheit & Haftungsausschluss:** Wenn du den optionalen **Erweiterten ADB-Modus** aktivierst, kannst du nach Erscheinen des grünen Status **ADB-Modus aktiv** im Tab **Monitor** das **USB-Debugging** aus Sicherheitsgründen wieder deaktivieren — die Berechtigungen bleiben dauerhaft über Neustarts und App-Updates hinweg erhalten. HyperTask und die Skripte in `adb-unlocker/` werden **„wie besehen“ (*as-is*)** ohne Gewährleistung bereitgestellt; der Erweiterte ADB-Modus und Systemautomatisierungen sind optionale Werkzeuge auf eigene Verantwortung des Nutzers.

---

## Installation & Voraussetzungen

- **Mindestversion Android:** Android 7.0 Nougat (**API 24+**)
- **Empfohlene Umgebung:** **Xiaomi HyperOS 4.0+** / Android 13+ (App-spezifische Spracheinstellungen)
- **APK herunterladen:** Lade das neueste signierte Release unter [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases) herunter.

### Empfohlene Hintergrund-Einstellungen unter HyperOS
1. Tippe lange auf das **HyperTask**-Symbol → **App-Info**.
2. Aktiviere **Autostart im Hintergrund**.
3. Stelle **Energiesparmodus** auf **Keine Beschränkungen**.
4. *(Empfohlen)* Sperre HyperTask mit dem Schloss-Symbol in der Übersicht der zuletzt geöffneten Apps.
5. *(Optional)* Führe das autonome Windows- oder macOS-Skript in [`adb-unlocker/`](../../adb-unlocker/) aus und tippe auf **Prüfen** unter **Monitor → Erweiterter Modus (ADB)**.

---

## Architektur & Tech-Stack

- **Sprache & Nebenläufigkeit:** Kotlin 2.4, Kotlin Coroutines und reaktive `StateFlow`-/ `Flow`-Pipelines.
- **UI & Design System:** 100 % Jetpack Compose mit Material Design 3, adaptiver `NavigationBar` / `NavigationRail`, lokalisierten `<plurals>` und `localeConfig`-Hot-Reload.
- **Architektur:** Sauberes MVVM (`MainViewModel` + manuelle DI im `AppContainer`) mit modularer Engine (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **Persistenz:** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, explizite Migrationen), Jetpack DataStore Preferences und Moshi-Codegen für portable JSON-Backups.
- **System-APIs:** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager` (Taschenlampe), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService` und nativer `AccessibilityService`.

---

## Autor und Lizenz

Erstellt und gepflegt von **Ramiro Choperena** — [github.com/rachosol](https://github.com/rachosol).

Veröffentlicht unter der **MIT-Lizenz**. Weitere Details findest du in den Lizenzbedingungen des Repositorys.
