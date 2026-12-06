<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="Logo HyperTask" />

# HyperTask

**Moteur visuel d'automatisation 100 % local `SI → ALORS → À LA SORTIE` conçu pour Xiaomi HyperOS et Android**

[![Plateforme](https://img.shields.io/badge/Plateforme-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![SDK Min](https://img.shields.io/badge/SDK%20Min-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![Licence](https://img.shields.io/badge/Licence-MIT-00C853?style=flat-square)](#auteur-et-licence)
[![Dernière version](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md"><strong>Français</strong></a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## Captures d'écran

<div align="center">

| Routines et Modèles rapides | Studio de Blocs (`SI → ALORS → À LA SORTIE`) | Moniteur, Capteurs et Mode ADB |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask Accueil - Routines et Modèles" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask Studio - Éditeur visuel de blocs" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask Moniteur - Capteurs en direct et Mode ADB" /> |

</div>

---

## Fonctionnalités principales

- **45 blocs d'automatisation modulaires (19 Conditions + 26 Actions) :** Combinez Heure et jours (y compris les plages nocturnes), Géorepérage GPS, SSID Wi-Fi, Point d'accès, Données mobiles 4G/5G, Mode Avion, VPN, NFC, appareils Bluetooth, Casque filaire, Lecture média, Batterie, type de Charge, Écran/Orientation/Luminosité, App au premier plan (`UsageStats`) et mots-clés de Notifications avec des actions système, audio, affichage, média, synthèse vocale TTS et contrôle de flux.
- **Studio visuel Drag & Drop :** Créez vos routines à l'aide d'une palette compacte et extensible sur 2 colonnes avec recherche instantanée, filtres par catégorie, logique **ET / OU** et couleurs d'étiquette personnalisables.
- **Actions inverses et de sortie automatiques (`À LA SORTIE`) :** Activez **Rétablir à la fin** pour annuler automatiquement les réglages réversibles (Point d'accès, Wi-Fi, Bluetooth, Son, Volume, Luminosité, Mode sombre, Ne pas déranger, Rotation) dès que les conditions ne sont plus réunies, ou ajoutez des actions de sortie personnalisées — avec modes **Tester l'entrée** et **Simuler la sortie** en direct.
- **Intégration native HyperOS, Mode ADB optionnel et Accessibilité auto-réparatrice :** Fonctionne immédiatement en Mode Standard avec ouverture sécurisée des panneaux système rapides. Débloquez les bascules silencieuses en arrière-plan — dont un Service d'Accessibilité natif autonome pour le Point d'accès (activation et retour `À LA SORTIE`) sans dépendance externe, l'auto-réparation `AccessibilityWatchdog` après mise à jour APK et une carte d'état/redémarrage dans **Moniteur** — via les scripts Windows/macOS dans [`adb-unlocker/`](../../adb-unlocker/).
- **10 langues et Langue par application (Android 13+) :** Localisation complète en français, anglais, espagnol, portugais, allemand, italien, chinois simplifié, japonais, coréen et russe, avec pluriels grammaticaux et rechargement à chaud lors du changement de langue.
- **100 % local, privé et portable :** Aucun compte, aucun cloud, aucune télémétrie. Exportez et importez vos routines au format JSON portable depuis l'onglet **Moniteur**.

---

## Autorisations et Confidentialité

**Tout le traitement s'effectue 100 % localement sur votre appareil.** HyperTask n'inclut aucun SDK de suivi, n'envoie aucune analyse et ne contacte jamais de serveur externe. Les autorisations sensibles ne sont demandées qu'à la demande, lorsque vous ajoutez un bloc qui en a besoin.

| Autorisation | Objectif | Optionnelle ? |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | Maintient le moteur local 24/7 actif en arrière-plan avec une notification persistante et le relance après un redémarrage. | Optionnelle (uniquement si le Moteur 24/7 est activé) |
| `POST_NOTIFICATIONS` | Affiche l'indicateur persistant du moteur ainsi que les alertes générées par vos routines. | Optionnelle |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Évalue les zones GPS et lit le SSID du réseau Wi-Fi connecté, même écran éteint (exigence d'Android). | Optionnelle |
| `BLUETOOTH_CONNECT` | Liste les appareils Bluetooth associés et détecte les connexions/déconnexions. | Optionnelle |
| `READ_PHONE_STATE` | Détecte si le réseau mobile actif est en 4G/LTE ou 5G NR. | Optionnelle |
| `ACCESS_NOTIFICATION_POLICY` | Permet d'activer Ne pas déranger et le mode Silence total. | Optionnelle |
| `WRITE_SETTINGS` | Modifie la luminosité de l'écran, la mise en veille et le verrouillage de rotation. | Optionnelle |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Déclenche des routines lors de la réception de notifications d'apps spécifiques ou par mot-clé. | Optionnelle |
| `PACKAGE_USAGE_STATS` | Détecte l'ouverture/fermeture d'applications sans nécessiter l'Accessibilité pour le suivi d'apps. | Optionnelle |
| `WRITE_SECURE_SETTINGS` & `DUMP` *(ADB)* | Débloque les bascules silencieuses (Mode Avion, Données mobiles, GPS, Point d'accès, Mode sombre, Mode lecture) et active automatiquement l'assistant Point d'accès. | Optionnelle (Mode Avancé ADB) |
| `BIND_ACCESSIBILITY_SERVICE` | Utilisé exclusivement pour automatiser les interrupteurs protégés d'HyperOS tels que le Point d'accès Wi-Fi. | Optionnelle |

> **Sécurité du débogage USB et Clause de non-responsabilité :** Si vous activez le **Mode Avancé ADB** optionnel, dès que le badge vert **Mode ADB Actif** apparaît dans l'onglet **Moniteur**, vous pouvez désactiver le **Débogage USB** par sécurité ; les privilèges accordés persistent même après redémarrage ou mise à jour. HyperTask et les scripts `adb-unlocker/` sont fournis **« en l'état » (*as-is*)**, sans garantie ; le Mode Avancé ADB et les automatisations système sont des outils optionnels utilisés sous l'entière responsabilité de l'utilisateur.

---

## Installation et Prérequis

- **Version Android minimale :** Android 7.0 Nougat (**API 24+**)
- **Environnement recommandé :** **Xiaomi HyperOS 4.0+** / Android 13+ (Langue par application)
- **Télécharger l'APK :** Récupérez la dernière version signée dans [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases).

### Réglages recommandés en arrière-plan sur HyperOS
1. Appuyez longuement sur l'icône **HyperTask** → **Informations sur l'application**.
2. Activez **Démarrage automatique en arrière-plan**.
3. Définissez **Économiseur de batterie** sur **Aucune restriction**.
4. *(Recommandé)* Verrouillez HyperTask avec le cadenas dans les applications récentes.
5. *(Optionnel)* Lancez le script autonome Windows ou macOS dans [`adb-unlocker/`](../../adb-unlocker/) pour activer le mode ADB silencieux, puis touchez **Vérifier** dans **Moniteur → Mode Avancé (ADB)**.

---

## Architecture et Stack Technique

- **Langage et concurrence :** Kotlin 2.4, Kotlin Coroutines et flux réactifs `StateFlow` / `Flow`.
- **UI et Design System :** 100 % Jetpack Compose avec Material Design 3, navigation adaptative (`NavigationBar` / `NavigationRail`), gestion native des `<plurals>` et rechargement à chaud via `localeConfig`.
- **Architecture :** MVVM propre (`MainViewModel` + injection manuelle dans `AppContainer`) et moteur modulaire (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **Persistance :** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, migrations explicites), Jetpack DataStore Preferences et Moshi codegen pour les sauvegardes JSON portables.
- **APIs système :** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager` (lampe torche), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService` et `AccessibilityService` natif.

---

## Auteur et Licence

Créé et maintenu par **Ramiro Choperena** — [github.com/rachosol](https://github.com/rachosol).

Distribué sous **Licence MIT**. Consultez les termes de licence du dépôt pour plus de détails.
