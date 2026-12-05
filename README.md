<div align="center">

# ⚡ HyperTask

**Motor de automatización local `SI → ENTONCES` diseñado nativamente para HyperOS y Android**

[![Android / HyperOS 4.0+](https://img.shields.io/badge/Android%20%2F%20HyperOS-4.0%2B-00C853?style=for-the-badge&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask/releases)
[![100% Local / Sin Nube](https://img.shields.io/badge/100%25%20Local-Sin%20Nube-2962FF?style=for-the-badge&logo=shield&logoColor=white)](#privacidad-y-seguridad)
[![9 Idiomas](https://img.shields.io/badge/Idiomas-9%20Locales-7C4DFF?style=for-the-badge&logo=googletranslate&logoColor=white)](#qué-es-hypertask)
[![Releases](https://img.shields.io/github/v/release/rachosol/HyperTask?style=for-the-badge&label=Releases&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

[Instalación en HyperOS](#instalación-y-configuración-en-hyperos) · [Catálogo de Bloques](#tabla-de-bloques-disponibles) · [Modo Avanzado ADB](./adb-unlocker) · [Releases](https://github.com/rachosol/HyperTask/releases)

</div>

---

## ¿Qué es HyperTask?

**HyperTask** (`com.rachosol.hypertask`) lleva la experiencia intuitiva de **Atajos de iOS** y **Modos y Rutinas de Samsung** de forma nativa a dispositivos **Xiaomi HyperOS** y **Android**, ejecutándose **100 % en local y sin conexión**.

- **Estudio visual Drag & Drop:** Construye rutinas arrastrando bloques desde una paleta compacta de 2 columnas (expandible, con buscador rápido y filtro por categoría) hacia los carriles **SI (Condiciones)** y **ENTONCES (Acciones)**, con soporte para lógica **Y (Todas)** u **O (Cualquiera)**.
- **Prueba en vivo paso a paso:** El botón **Probar** ejecuta la secuencia en tiempo real iluminando cada bloque de acción conforme se completa.
- **Modo Estándar y Modo Avanzado (ADB):** Funciona desde el primer minuto sin configuración adicional (usando paneles rápidos del sistema cuando Android restringe cambios silenciosos), y desbloquea ejecución silenciosa en segundo plano al activar el **Modo Avanzado ADB** opcional.
- **9 idiomas integrados:** Español, Inglés, Chino Simplificado, Portugués (Brasil), Francés, Alemán, Italiano, Japonés y Coreano.

---

## Tabla de Bloques Disponibles

Las acciones marcadas con **`[ADB]`** se ejecutan silenciosamente en segundo plano cuando el **Modo Avanzado ADB** está activo; en **Modo Estándar** hacen *fallback* seguro abriendo el panel rápido del sistema para no fallar nunca.

| Condiciones (`SI`) — 19 bloques | Acciones (`ENTONCES`) — 26 bloques |
| :--- | :--- |
| **Horario y Días** (incluye ventanas nocturnas que cruzan medianoche) | **Modo Avión** `[ADB]` (Activar / Desactivar / Alternar) |
| **Ubicación / Geocerca GPS** (al entrar o salir de un radio) | **Datos Móviles** `[ADB]` (Activar / Desactivar / Alternar) |
| **Red Wi-Fi** (conectado/desconectado o SSID específico) | **Ubicación GPS** `[ADB]` (Alta precisión / Desactivar / Alternar) |
| **Punto de Acceso (Hotspot)** (encendido o apagado) | **Punto de Acceso (Hotspot)** `[ADB]` (directo o panel rápido) |
| **Datos Móviles** (activados, desactivados, red **4G** o **5G**) | **Wi-Fi** `[ADB]` (Activar / Desactivar / Alternar) |
| **Modo Avión** (activo o desactivado) | **Bluetooth** `[ADB]` (Activar / Desactivar / Alternar) |
| **VPN Activa** (túnel VPN conectado o desconectado) | **Abrir Panel de Ajustes** (Wi-Fi, BT, Datos, Avión, Hotspot, NFC, Batería, Pantalla) |
| **Estado de NFC** (activado o desactivado) | **Nivel de Brillo** `[ADB]` (exacto 5–100 % o automático) |
| **Dispositivo Bluetooth** (conectado/desconectado por equipo) | **Tiempo de Espera de Pantalla** `[ADB]` (15 s a 30 min) |
| **Auriculares con Cable** (jack 3.5 mm / USB-C) | **Modo Oscuro** `[ADB]` (Activar / Desactivar / Alternar) |
| **Reproducción Multimedia** (música o vídeo reproduciéndose) | **Modo Lectura / Luz Nocturna** `[ADB]` (Activar / Desactivar / Alternar) |
| **Nivel de Batería** (por debajo o por encima de un umbral %) | **Bloqueo de Rotación** `[ADB]` (Auto / Vertical / Horizontal) |
| **Estado de Carga** (cualquier cargador, cable, inalámbrico o desconectado) | **Control Multimedia** (Reproducir/Pausar, Siguiente, Anterior, Detener) |
| **Estado de Pantalla** (encendida, apagada o desbloqueada) | **Modo No Molestar** (Desactivado, Prioridad, Alarmas, Silencio total) |
| **Orientación del Teléfono** (vertical u horizontal) | **Modo de Sonido** (Normal, Vibración, Silencio) |
| **Nivel de Brillo** (por debajo o por encima de un umbral %) | **Volumen Independiente** (Multimedia, Tono, Notificaciones, Alarma) |
| **Estado del Dispositivo** (Ahorro de batería, No Molestar, Modo Oscuro, Timbre) | **Linterna LED** (Encender / Apagar / Alternar) |
| **App Abierta / Cerrada** (basado en `UsageStats`, sin Accesibilidad) | **Vibración Háptica** (Corta, Doble, Latido, Alerta larga) |
| **Notificación Recibida** (por app específica y/o palabra clave) | **Leer Texto en Voz Alta (TTS)** con variables `{time}`, `{battery}`, `{wifi}`, `{date}` |
| | **Notificación Local** (título y mensaje con variables dinámicas) |
| | **Abrir Aplicación** (selector de apps instaladas) |
| | **Abrir URL en Navegador** |
| | **Copiar al Portapapeles** (con soporte de variables dinámicas) |
| | **Perfil Rápido HyperOS** (Noche, Gaming, Ahorro, Trabajo) |
| | **Esperar / Pausa** (segundos o minutos) |
| | **Ejecutar Otra Rutina** (encadenado con protección contra bucles) |

---

## Instalación y Configuración en HyperOS

1. **Descargar el APK:**
   Ve a la sección [**Releases**](https://github.com/rachosol/HyperTask/releases), descarga el último archivo `HyperTask-vX.X.apk` e instálalo en tu dispositivo.
2. **Optimizar ejecución en segundo plano en HyperOS:**
   Mantén pulsado el icono de **HyperTask → Información de la app** y configura:
   - **Inicio automático en segundo plano:** *Activado*
   - **Ahorro de batería:** *Sin restricciones*
   - *(Recomendado)* Bloquea la app con el candado en la vista de apps recientes.
3. **(Opcional) Activar el Modo Avanzado ADB:**
   Para habilitar cambios silenciosos en segundo plano (Modo Avión, Datos Móviles, GPS, Modo Oscuro, etc.), descarga y ejecuta el script autónomo de Windows o macOS disponible en la carpeta [**`/adb-unlocker`**](./adb-unlocker). Después abre **HyperTask → Monitor → Comprobar permisos** para confirmar la insignia verde **Modo ADB Activo**.

---

## Galería de Capturas de Pantalla

| Estudio Drag & Drop | Rutinas y Plantillas | Monitor y Modo ADB |
| :---: | :---: | :---: |
| ![Estudio de Bloques](docs/screenshots/estudio.png) | ![Lista de Rutinas](docs/screenshots/rutinas.png) | ![Monitor y Estado ADB](docs/screenshots/monitor.png) |

---

## Privacidad y Seguridad

- **100 % Local y Offline:** Todas tus rutinas, sensores, registros de ejecución y preferencias residen exclusivamente en tu dispositivo (Room + DataStore). HyperTask no requiere cuenta, no incluye analíticas ni se conecta a servidores externos.
- **Permisos bajo demanda:** Los permisos sensibles (Ubicación, Bluetooth, Notificaciones, No Molestar, Uso de Apps, Modificar Ajustes) se solicitan únicamente cuando añades un bloque que los necesita.
- **Respaldos portables en JSON:** Exporta e importa todas tus rutinas en formato `.json` desde la pestaña **Monitor** para conservarlas al cambiar de teléfono o actualizar tu ROM de HyperOS.
