# HyperTask

**Automatización Visual por Bloques y Rutinas para HyperOS 4.0.3.0**

[English](README.md) · [Español](README.es.md)

[![Plataforma](https://img.shields.io/badge/Plataforma-Android%20(minSdk%2024%20%7C%20targetSdk%2036)-0D84FF.svg)](https://developer.android.com)
[![Paquete](https://img.shields.io/badge/Paquete-com.rachosol.hypertask-7C3AED.svg)](#)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20Material%203-10B981.svg)](#)

HyperTask es una aplicación local de automatización para Android inspirada en los Atajos de iOS y Rutinas de Samsung, diseñada para **HyperOS 4.0.3.0**. Permite construir flujos **SI → ENTONCES** mediante un estudio visual intuitivo de bloques arrastrar y soltar conectado a los sensores reales del dispositivo.

---

## Características Principales

### Estudio Visual de Bloques Drag & Drop
- **Arrastrar de la Paleta al Lienzo:** Mantén pulsado y arrastra cualquier bloque de condición o acción directamente hacia las zonas **SI** o **ENTONCES** (o toca `+` para añadirlo rápidamente).
- **Reordenación Táctil:** Mantén pulsado cualquier bloque conectado en el lienzo para moverlo hacia arriba o abajo con respuesta háptica.
- **Lógica Y / O:** Combina múltiples disparadores exigiendo que se cumplan **Todas (Y)** o **Cualquiera (O)**.
- **Prueba Paso a Paso en Vivo:** Ejecuta tu flujo directamente desde el estudio mientras cada bloque activo se ilumina secuencialmente.
- **Diseño Adaptativo:** Paleta inferior en teléfonos y diseño de panel lateral (*Supporting Pane*) en tablets y plegables.

### Condiciones Soportadas (SI)
- **Hora y Días:** Franjas horarias (incluyendo rangos nocturnos como `23:00–07:00`) y días de la semana activos.
- **Ubicación GPS:** Geocercas con radio configurable (`50m–1000m`) al llegar o salir, con captura de coordenadas actuales en un toque.
- **Red Wi-Fi:** Conexión o desconexión a un SSID específico o a cualquier red Wi-Fi.
- **Bluetooth:** Conexión o desconexión de dispositivos Bluetooth emparejados o audio BT activo.
- **Nivel de Batería:** Disparadores por umbral (`<=` o `>=` de 5% a 100%).
- **Estado de Carga:** Cargador conectado o funcionando con batería.
- **Estado HyperOS:** Ahorro de batería activo, modo oscuro activo, silencio/vibración o pantalla encendida.

### Acciones Soportadas (ENTONCES)
- **Alerta HyperOS:** Notificaciones personalizadas de alta prioridad en el sistema.
- **Modo de Sonido:** Cambia entre Normal, Vibración o Silencio (con acceso directo al permiso de No Molestar).
- **Ajustar Volumen:** Configura el volumen Multimedia, Alarma o Llamadas (`0%–100%`).
- **Linterna / Flash:** Enciende o apaga el flash LED mediante `CameraManager`.
- **Vibración Háptica:** Patrones de pulso corto, doble toque o latido HyperOS.
- **Abrir Aplicación:** Busca y lanza directamente cualquier app instalada en el teléfono.
- **Leer en Voz Alta (TTS):** Anuncia mensajes personalizados usando `TextToSpeech` en el idioma del sistema.
- **Panel de Sistema:** Abre los paneles rápidos de Wi-Fi, Bluetooth, Batería o Pantalla.
- **Perfil HyperOS:** Ajustes combinados para Modo Noche, Modo Gaming, Ahorro Máximo y Modo Enfoque.
- **Esperar:** Pausas programadas (`1s–30s`) entre bloques encadenados.

### Plantillas, Monitorización y Respaldo
- **Plantillas Rápidas HyperOS:** Rutinas listas en 1 toque (*Modo Noche HyperOS*, *Ahorro Extremo <20%*, *Audio Bluetooth*, *Llegada a Casa*).
- **Monitor de Sensores en Vivo:** Consulta en tiempo real batería, SSID Wi-Fi, dispositivos BT vinculados, coordenadas GPS y estado HyperOS.
- **Motor 24/7 en Segundo Plano:** Servicio opcional en primer plano (`AutomationMonitorService`) con arranque automático tras reiniciar y protección anti-bucles.
- **Historial y Respaldo JSON:** Persistencia local con Room y exportación/importación de rutinas en formato `.json` mediante el selector nativo de Android.

---

## Idiomas Disponibles

HyperTask está completamente localizado (interfaz, resúmenes de bloques, plantillas y motor de ejecución) en 9 idiomas:
- Español (`values-es`)
- English (`values`)
- 简体中文 (`values-zh-rCN`)
- Português (`values-pt-rBR`)
- Français (`values-fr`)
- Deutsch (`values-de`)
- Italiano (`values-it`)
- 日本語 (`values-ja`)
- 한국어 (`values-ko`)

---

## Arquitectura y Tecnologías

- **Nombre del paquete (`applicationId`):** `com.rachosol.hypertask`
- **Interfaz:** Jetpack Compose, Material Design 3, Navigation Compose, `NavigationBar` / `NavigationRail` adaptativos
- **Tipografía:** Fuentes locales `Plus Jakarta Sans` y `JetBrains Mono`
- **Arquitectura:** MVVM (`MainViewModel` + `StateFlow`) + patrón Repository
- **Persistencia:** Room (`routines`, `execution_logs`), Jetpack DataStore Preferences, Moshi JSON
- **Motor de Automatización:** `DeviceTelemetryMonitor`, `ConditionEvaluator`, `ActionExecutor`, `AutomationCoordinator`, `AutomationMonitorService`, `SystemEventReceiver`

---

## Permisos

HyperTask cumple con las políticas de mínimo privilegio de Android y Google Play:
- Permisos normales (`ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `VIBRATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `RECEIVE_BOOT_COMPLETED`).
- Permisos en tiempo de ejecución solicitados solo bajo demanda (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`, `BLUETOOTH_CONNECT`, `POST_NOTIFICATIONS`).
- Uso de `<queries>` con `ACTION_MAIN` / `CATEGORY_LAUNCHER` (sin `QUERY_ALL_PACKAGES`) para listar aplicaciones instaladas.

---

## Compilación y Pruebas

```bash
# Compilar APK de depuración
gradle :app:assembleDebug

# Ejecutar pruebas unitarias y Robolectric
gradle :app:testDebugUnitTest
```
