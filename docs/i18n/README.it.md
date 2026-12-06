<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="Logo HyperTask" />

# HyperTask

**Motore visivo di automazione 100% locale `SE → ALLORA → IN USCITA` progettato per Xiaomi HyperOS e Android**

[![Piattaforma](https://img.shields.io/badge/Piattaforma-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![SDK Minimo](https://img.shields.io/badge/SDK%20Minimo-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![Licenza](https://img.shields.io/badge/Licenza-MIT-00C853?style=flat-square)](#autore-e-licenza)
[![Ultima Release](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md"><strong>Italiano</strong></a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## Screenshot

<div align="center">

| Routine e Modelli Rapidi | Studio Blocchi (`SE → ALLORA → IN USCITA`) | Monitor, Sensori e Modalità ADB |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask Home - Routine e Modelli" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask Studio - Editor visivo di blocchi" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask Monitor - Sensori dal vivo e Modalità ADB" /> |

</div>

---

## Funzionalità principali

- **45 blocchi modulari di automazione (19 Condizioni + 26 Azioni):** Combina Orario e giorni (comprese fasce notturne oltre la mezzanotte), Geofence GPS, SSID Wi-Fi, Hotspot, Dati mobili 4G/5G, Modalità aereo, VPN, NFC, dispositivi Bluetooth, Cuffie con cavo, Riproduzione multimediale, Batteria, tipo di Ricarica, Schermo/Orientamento/Luminosità, App in primo piano (`UsageStats`) e parole chiave nelle Notifiche con azioni di sistema, audio, schermo, media, voce TTS e controllo del flusso.
- **Studio visivo Drag & Drop:** Costruisci routine trascinando i blocchi da una tavolozza compatta ed espandibile a 2 colonne con ricerca istantanea, filtri per categoria, logica **E / O** ed etichette colorate.
- **Azioni inverse e di uscita automatiche (`IN USCITA`):** Attiva **Ripristina al termine** per annullare automaticamente le azioni reversibili (Hotspot, Wi-Fi, Bluetooth, Audio, Volume, Luminosità, Modalità scura, Non disturbare, Rotazione) appena le condizioni cessano, oppure aggiungi azioni di uscita personalizzate — con modalità live **Testa ingresso** e **Simula uscita**.
- **Integrazione nativa HyperOS, Modalità ADB opzionale e Accessibilità autoriparante:** Funziona subito in Modalità Standard aprendo in sicurezza i pannelli rapidi di sistema. Sblocca attivazioni silenziose in background — incluso un Servizio di Accessibilità nativo autonomo per l'Hotspot (attivazione e ripristino `IN USCITA`) senza dipendenze esterne, ripristino automatico `AccessibilityWatchdog` dopo aggiornamenti APK e scheda stato/riavvio in **Monitor** — eseguendo gli script Windows/macOS in [`adb-unlocker/`](../../adb-unlocker/).
- **10 lingue e Lingua per singola app (Android 13+):** Localizzazione completa in italiano, inglese, spagnolo, portoghese, francese, tedesco, cinese semplificato, giapponese, coreano e russo, con plurali grammaticali e aggiornamento a caldo al cambio lingua.
- **100% locale, privato e portatile:** Nessun account, nessun server cloud, nessuna telemetria. Esporta e importa tutte le routine in formato JSON portatile dalla scheda **Monitor**.

---

## Permessi e Privacy

**Tutta l'elaborazione avviene al 100% in locale sul tuo dispositivo.** HyperTask non include SDK di tracciamento, non invia analisi e non si connette mai a server esterni. I permessi sensibili vengono richiesti solo su domanda quando aggiungi un blocco che li richiede.

| Permesso | Scopo | Opzionale? |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | Mantiene attivo il motore locale 24/7 con notifica persistente in background e lo ripristina al riavvio. | Opzionale (solo se il Motore 24/7 è attivo) |
| `POST_NOTIFICATIONS` | Mostra lo stato persistente del motore e le notifiche personalizzate delle routine. | Opzionale |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Valuta le zone GPS e legge l'SSID della rete Wi-Fi connessa anche a schermo spento (requisito Android). | Opzionale |
| `BLUETOOTH_CONNECT` | Elenca i dispositivi Bluetooth associati e rileva connessioni/disconnessioni. | Opzionale |
| `READ_PHONE_STATE` | Rileva se la rete mobile attiva è 4G/LTE o 5G NR. | Opzionale |
| `ACCESS_NOTIFICATION_POLICY` | Consente di modificare Non disturbare e la modalità Silenzioso totale. | Opzionale |
| `WRITE_SETTINGS` | Regola luminosità dello schermo, sospensione display e blocco rotazione. | Opzionale |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Avvia routine alla ricezione di notifiche da app specifiche o con parole chiave. | Opzionale |
| `PACKAGE_USAGE_STATS` | Rileva l'apertura/chiusura delle app senza richiedere l'Accessibilità per il tracciamento app. | Opzionale |
| `WRITE_SECURE_SETTINGS` e `DUMP` *(ADB)* | Sblocca i comandi silenziosi in background (Modalità aereo, Dati mobili, GPS, Hotspot, Modalità scura, Modalità lettura) e abilita l'helper nativo per Hotspot. | Opzionale (Modalità Avanzata ADB) |
| `BIND_ACCESSIBILITY_SERVICE` | Usato esclusivamente per automatizzare interruttori protetti di HyperOS come l'Hotspot portatile. | Opzionale |

> **Sicurezza Debug USB e Esclusione di responsabilità:** Se attivi la **Modalità Avanzata ADB** opzionale, una volta visualizzato il badge verde **Modalità ADB Attiva** nella scheda **Monitor**, puoi disattivare il **Debug USB** per sicurezza; i permessi restano permanenti anche dopo riavvii o aggiornamenti dell'app. HyperTask e gli script in `adb-unlocker/` sono forniti **«così come sono» (*as-is*)**, senza garanzie; la Modalità Avanzata ADB e le automazioni di sistema sono strumenti opzionali a esclusivo rischio dell'utente.

---

## Installazione e Requisiti

- **Versione minima di Android:** Android 7.0 Nougat (**API 24+**)
- **Ambiente consigliato:** **Xiaomi HyperOS 4.0+** / Android 13+ (Lingua per singola app)
- **Scarica l'APK:** Ottieni l'ultima release firmata su [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases).

### Configurazione consigliata in background su HyperOS
1. Tieni premuta l'icona di **HyperTask** → **Informazioni app**.
2. Attiva **Avvio automatico in background**.
3. Imposta **Risparmio energetico** su **Nessuna restrizione**.
4. *(Consigliato)* Blocca HyperTask con il lucchetto nella schermata delle app recenti.
5. *(Opzionale)* Esegui lo script autonomo Windows o macOS in [`adb-unlocker/`](../../adb-unlocker/) per attivare la modalità ADB silenziosa e tocca **Verifica** in **Monitor → Modalità Avanzata (ADB)**.

---

## Architettura e Stack Tecnico

- **Linguaggio e concorrenza:** Kotlin 2.4, Kotlin Coroutines e flussi reattivi `StateFlow` / `Flow`.
- **UI e Design System:** 100% Jetpack Compose con Material Design 3, layout adattivo (`NavigationBar` / `NavigationRail`), `<plurals>` localizzati e hot-reload tramite `localeConfig`.
- **Architettura:** MVVM pulito (`MainViewModel` + DI manuale in `AppContainer`) con motore modulare (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **Persistenza:** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, migrazioni esplicite), Jetpack DataStore Preferences e Moshi codegen per backup/ripristino JSON portatili.
- **API di sistema:** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager` (torcia), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService` e `AccessibilityService` nativo.

---

## Autore e Licenza

Creato e mantenuto da **Ramiro Choperena** — [github.com/rachosol](https://github.com/rachosol).

Distribuito sotto **Licenza MIT**. Consulta i termini di licenza del repository per tutti i dettagli.
