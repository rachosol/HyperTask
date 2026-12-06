<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="Logo de HyperTask" />

# HyperTask

**Motor visual de automatización 100 % local `SI → ENTONCES → AL SALIR` diseñado para Xiaomi HyperOS y Android**

[![Plataforma](https://img.shields.io/badge/Plataforma-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![SDK Mínimo](https://img.shields.io/badge/SDK%20M%C3%ADnimo-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![Licencia](https://img.shields.io/badge/Licencia-MIT-00C853?style=flat-square)](#autor-y-licencia)
[![Último Release](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md"><strong>Español</strong></a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## Capturas de pantalla

<div align="center">

| Rutinas y Plantillas Rápidas | Estudio de Bloques (`SI → ENTONCES → AL SALIR`) | Monitor, Sensores y Modo ADB |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask Inicio - Rutinas y Plantillas" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask Estudio - Editor visual de bloques" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask Monitor - Sensores en vivo y Modo ADB" /> |

</div>

---

## Características principales

- **45 bloques modulares de automatización (19 Condiciones + 26 Acciones):** Combina Horario y Días (incluyendo rangos nocturnos que cruzan medianoche), Geocercas GPS, SSID Wi-Fi, Punto de Acceso, Datos Móviles 4G/5G, Modo Avión, VPN, NFC, dispositivos Bluetooth, Auriculares con cable, Reproducción multimedia, Batería, tipo de Carga, Pantalla/Orientación/Brillo, App en primer plano (`UsageStats`) y palabras clave en Notificaciones con acciones de sistema, audio, pantalla, multimedia, voz TTS y control de flujo.
- **Estudio visual Drag & Drop:** Construye rutinas arrastrando bloques desde una paleta compacta y expandible de 2 columnas con buscador instantáneo y filtros por categoría, lógica **Y / O** y colores de etiqueta personalizables.
- **Acciones inversas y de salida automáticas (`AL SALIR`):** Activa **Revertir al finalizar** para deshacer automáticamente los cambios reversibles (Hotspot, Wi-Fi, Bluetooth, Sonido, Volumen, Brillo, Modo Oscuro, No Molestar, Rotación) en cuanto las condiciones dejen de cumplirse, o añade acciones de salida personalizadas — con simulación en vivo de **Probar entrada** y **Simular salida**.
- **Integración nativa con HyperOS, Modo ADB opcional y Accesibilidad autorreparable:** Funciona desde el primer momento en Modo Estándar con paneles rápidos del sistema como respaldo seguro. Desbloquea cambios silenciosos en segundo plano —incluyendo un Servicio de Accesibilidad nativo autónomo para el Punto de Acceso (encendido y reversión `AL SALIR`) sin dependencias externas, auto-reparación `AccessibilityWatchdog` tras actualizar el APK y tarjeta de estado/reinicio en **Monitor**— ejecutando los scripts de Windows/macOS en [`adb-unlocker/`](../../adb-unlocker/).
- **10 idiomas e Idioma por Aplicación (Android 13+):** Localización completa en español, inglés, portugués, francés, alemán, italiano, chino simplificado, japonés, coreano y ruso, con pluralización gramatical y recarga instantánea al cambiar de idioma.
- **100 % local, privado y portable:** Sin cuentas, sin nube y sin analíticas. Exporta e importa todas tus rutinas en formato JSON portable desde la pestaña **Monitor**.

---

## Permisos y Privacidad

**Todo el procesamiento se ejecuta 100 % en local dentro de tu dispositivo.** HyperTask no incluye SDKs de rastreo, no envía telemetría y no se conecta a servidores externos. Los permisos sensibles se solicitan estrictamente bajo demanda cuando añades un bloque que los requiere.

| Permiso | Finalidad | ¿Es opcional? |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | Mantiene activo el motor local 24/7 con notificación persistente en segundo plano y lo reactiva al reiniciar el dispositivo. | Opcional (solo si activas el Motor 24/7) |
| `POST_NOTIFICATIONS` | Muestra la notificación de estado del motor y las alertas generadas por tus rutinas. | Opcional |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Evalúa geocercas GPS y lee el SSID de la red Wi-Fi conectada, incluso con la pantalla apagada (requisito de Android). | Opcional |
| `BLUETOOTH_CONNECT` | Lista dispositivos Bluetooth vinculados y detecta conexiones o desconexiones. | Opcional |
| `READ_PHONE_STATE` | Identifica si la conexión móvil activa está en red 4G/LTE o 5G NR. | Opcional |
| `ACCESS_NOTIFICATION_POLICY` | Permite modificar el modo No Molestar y el modo Silencio total. | Opcional |
| `WRITE_SETTINGS` | Ajusta el brillo de pantalla, el tiempo de espera y el bloqueo de rotación. | Opcional |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Dispara rutinas al recibir notificaciones de apps específicas o con palabras clave. | Opcional |
| `PACKAGE_USAGE_STATS` | Detecta la apertura y cierre de aplicaciones sin requerir Accesibilidad para ello. | Opcional |
| `WRITE_SECURE_SETTINGS` y `DUMP` *(ADB)* | Desbloquea cambios silenciosos en segundo plano (Modo Avión, Datos Móviles, GPS, Hotspot, Modo Oscuro, Modo Lectura) y habilita el asistente de Accesibilidad para Hotspot. | Opcional (Modo Avanzado ADB) |
| `BIND_ACCESSIBILITY_SERVICE` | Se utiliza exclusivamente para automatizar interruptores protegidos de HyperOS como el Punto de Acceso Wi-Fi. | Opcional |

> **Seguridad de Depuración USB y Descargo de responsabilidad:** Si activas el **Modo Avanzado ADB** opcional, una vez que veas la insignia verde **Modo ADB Activo** en la pestaña **Monitor**, puedes desactivar la **Depuración USB** en tu teléfono por seguridad; los permisos concedidos son permanentes y se conservan tras reiniciar o actualizar la app. HyperTask y los scripts de `adb-unlocker/` se proporcionan **«tal cual» (*as-is*)** sin garantías; el Modo Avanzado ADB y las automatizaciones del sistema son herramientas opcionales bajo responsabilidad exclusiva del usuario.

---

## Instalación y Requisitos

- **Versión mínima de Android:** Android 7.0 Nougat (**API 24+**)
- **Entorno recomendado:** **Xiaomi HyperOS 4.0+** / Android 13+ (soporte nativo de idioma por aplicación)
- **Descarga del APK:** Obtén la última versión firmada en [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases).

### Configuración recomendada en HyperOS
1. Mantén pulsado el icono de **HyperTask** → **Información de la aplicación**.
2. Activa **Inicio automático en segundo plano**.
3. Configura **Ahorro de batería** en **Sin restricciones**.
4. *(Recomendado)* Fija HyperTask con el candado en la vista de aplicaciones recientes.
5. *(Opcional)* Ejecuta el script autónomo de Windows o macOS en [`adb-unlocker/`](../../adb-unlocker/) para activar el modo ADB silencioso y pulsa **Comprobar** en **Monitor → Modo Avanzado (ADB)**.

---

## Arquitectura y Stack Técnico

- **Lenguaje y concurrencia:** Kotlin 2.4, Kotlin Coroutines y flujos reactivos `StateFlow` / `Flow`.
- **Interfaz y diseño:** 100 % Jetpack Compose con Material Design 3, navegación adaptable (`NavigationBar` / `NavigationRail`), recursos `<plurals>` y recarga en caliente con `localeConfig`.
- **Arquitectura:** MVVM limpio (`MainViewModel` + inyección manual en `AppContainer`) con motor de automatización modular (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **Persistencia:** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, migraciones explícitas de esquema), Jetpack DataStore Preferences y Moshi con generación de código para copias de seguridad JSON.
- **APIs del sistema:** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager` (linterna), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService` y `AccessibilityService` nativo.

---

## Autor y Licencia

Creado y mantenido por **Ramiro Choperena** — [github.com/rachosol](https://github.com/rachosol).

Distribuido bajo la **Licencia MIT**. Consulta los términos de licencia del repositorio para más detalles.
