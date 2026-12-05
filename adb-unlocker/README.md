# HyperTask ADB Unlocker (`adb-unlocker`)

Scripts autónomos para **Windows** y **macOS** que activan el **Modo Avanzado (ADB)** de **HyperTask (`com.rachosol.hypertask`)** en dispositivos **HyperOS / Android** sin necesidad de instalar Android Studio ni el Android SDK manualmente.

> **Nota de seguridad:** No requiere Root, no modifica archivos del sistema y descarga únicamente las herramientas oficiales de Google (*Android SDK Platform-Tools*) si `adb` no está presente en tu equipo.

---

## Preparación previa en tu teléfono HyperOS

1. Abre **Ajustes → Acerca del teléfono** y toca **7 veces** sobre **Versión del SO** hasta activar las *Opciones de desarrollador*.
2. Ve a **Ajustes → Ajustes adicionales → Opciones de desarrollador** y activa ambos interruptores:
   - **Depuración USB**
   - **Depuración USB (Ajustes de seguridad)** *(obligatorio en HyperOS/Xiaomi para permitir `pm grant`)*
3. Conecta tu teléfono al PC o Mac mediante cable USB y pulsa **Permitir** cuando aparezca el diálogo *"¿Permitir depuración USB?"*.

---

## Uso en Windows (`Activar_HyperTask_Windows.bat`)

1. Descarga el archivo `Activar_HyperTask_Windows.bat` en una carpeta cualquiera (por ejemplo, tu Escritorio).
2. Haz **doble clic** sobre `Activar_HyperTask_Windows.bat`.
   - Si Windows Defender SmartScreen muestra un aviso, pulsa **Más información → Ejecutar de todas formas**.
3. Si no tienes `adb.exe`, el script lo descargará automáticamente desde los servidores oficiales de Google, extraerá `adb.exe`, `AdbWinApi.dll` y `AdbWinUsbApi.dll`, y borrará el archivo `.zip` temporal.
4. Sigue las indicaciones en pantalla. Al terminar, abre **HyperTask → pestaña Monitor** y pulsa **Comprobar permisos** para ver la insignia verde **Modo ADB Activo**.

---

## Uso en macOS (`Activar_HyperTask_Mac.command`)

1. Descarga `Activar_HyperTask_Mac.command` en tu Mac.
2. Si macOS bloquea la apertura por primera vez (Gatekeeper), usa una de estas dos opciones:
   - **Opción A (Finder):** Haz **clic derecho** sobre `Activar_HyperTask_Mac.command` → **Abrir** → confirmar **Abrir**.
   - **Opción B (Terminal):** Concede permiso de ejecución una sola vez:
     ```bash
     chmod +x Activar_HyperTask_Mac.command
     ./Activar_HyperTask_Mac.command
     ```
3. Si `adb` no está instalado en tu Mac, el script descargará la versión oficial de Google para macOS (compatible con Intel y Apple Silicon), aplicará `chmod +x` y eliminará el `.zip` temporal.
4. Al finalizar, abre **HyperTask → pestaña Monitor** y toca **Comprobar permisos**.

---

## Permisos exactos que se otorgan

| Comando ejecutado | Propósito en HyperTask |
| :--- | :--- |
| `adb shell pm grant com.rachosol.hypertask android.permission.WRITE_SECURE_SETTINGS` | Permite alternar en segundo plano (sin abrir paneles) Modo Avión, Datos Móviles, GPS, Wi-Fi, Bluetooth, Modo Oscuro, Modo Lectura, brillo y suspensión de pantalla. |
| `adb shell pm grant com.rachosol.hypertask android.permission.PACKAGE_USAGE_STATS` | Habilita las condiciones **Al abrir o cerrar una app** sin necesidad de habilitar Servicios de Accesibilidad. |
| `adb shell pm grant com.rachosol.hypertask android.permission.DUMP` | Permite lectura diagnóstica avanzada de estados del sistema en HyperOS. |
| `adb shell dumpsys deviceidle whitelist +com.rachosol.hypertask` | Excluye a HyperTask de las restricciones agresivas de ahorro de batería (Doze) para que tus rutinas se disparen puntualmente. |

Los permisos **se conservan al reiniciar el teléfono**. Solo se restablecen si desinstalas la aplicación.

---

## Cómo revocar los permisos en cualquier momento

Si deseas volver al **Modo Estándar**, conecta tu dispositivo por USB y ejecuta:

```bash
adb shell pm revoke com.rachosol.hypertask android.permission.WRITE_SECURE_SETTINGS
adb shell pm revoke com.rachosol.hypertask android.permission.PACKAGE_USAGE_STATS
adb shell pm revoke com.rachosol.hypertask android.permission.DUMP
adb shell dumpsys deviceidle whitelist -com.rachosol.hypertask
```

También puedes revocarlos desinstalando HyperTask (recuerda exportar tus rutinas en JSON desde **Monitor** antes si quieres conservarlas).

---

## Seguridad y Exención de Responsabilidad

- **Desactiva la Depuración USB al terminar:** Una vez que confirmes la insignia verde **Modo ADB Activo** en la pestaña **Monitor**, desconecta el cable USB y desactiva **Depuración USB** en *Opciones de desarrollador* para mantener tu teléfono protegido. Los permisos concedidos a HyperTask son permanentes y se conservan aunque reinicies el dispositivo o actualices la app.
- **Descargo de responsabilidad (*as-is*):** Estos scripts y el Modo Avanzado ADB se proporcionan **"tal cual" (*as-is*)**, sin garantías explícitas ni implícitas. Modificar permisos del sistema mediante ADB y ejecutar automatizaciones avanzadas se realiza bajo responsabilidad exclusiva del usuario. El autor de HyperTask no asume responsabilidad alguna por daños, configuraciones erróneas, bucles de ejecución, consumo adicional de batería, pérdida de datos o comportamientos inesperados derivados del uso de estas herramientas. Es responsabilidad del usuario revisar las rutinas que crea y los permisos que concede en su dispositivo.
