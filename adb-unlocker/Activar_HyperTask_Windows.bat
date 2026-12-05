@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
title HyperTask - Activador de Modo Avanzado (ADB) para HyperOS

echo ============================================================================
echo   HyperTask (com.rachosol.hypertask) - Activador de Modo Avanzado (ADB)
echo   Compatible con HyperOS 4.0+ / Android (Windows 10 / 11)
echo ============================================================================
echo.
echo   AVISO DE RESPONSABILIDAD: Este script modifica permisos del sistema
echo   mediante ADB bajo tu propio riesgo. El autor de HyperTask no asume
echo   responsabilidad por danos, fallos de configuracion o mal uso de las
echo   automatizaciones en el dispositivo.
echo.

set "SCRIPT_DIR=%~dp0"
set "ADB_EXE="
set "PKG=com.rachosol.hypertask"
set "PT_URL=https://dl.google.com/android/repository/platform-tools-latest-windows.zip"
set "PT_ZIP=%SCRIPT_DIR%platform-tools.zip"
set "PT_TMP=%SCRIPT_DIR%platform-tools-tmp"

REM 1. Verificar si adb.exe existe en la carpeta actual o en el PATH
if exist "%SCRIPT_DIR%adb.exe" (
    set "ADB_EXE=%SCRIPT_DIR%adb.exe"
    echo [OK] Se encontro adb.exe en la carpeta actual.
    goto :ADB_READY
)

where adb >nul 2>&1
if %errorlevel% equ 0 (
    set "ADB_EXE=adb"
    echo [OK] Se encontro adb en el PATH del sistema.
    goto :ADB_READY
)

REM 2. Descargar Android Platform Tools automaticamente si adb.exe no existe
echo [INFO] adb.exe no encontrado. Descargando Android Platform Tools oficiales de Google...
echo        Origen: %PT_URL%
echo.
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference = 'Stop'; Invoke-WebRequest -Uri '%PT_URL%' -OutFile '%PT_ZIP%'; if (Test-Path '%PT_TMP%') { Remove-Item -Recurse -Force '%PT_TMP%' }; Expand-Archive -Path '%PT_ZIP%' -DestinationPath '%PT_TMP%' -Force; Copy-Item '%PT_TMP%\platform-tools\adb.exe' '%SCRIPT_DIR%' -Force; Copy-Item '%PT_TMP%\platform-tools\AdbWinApi.dll' '%SCRIPT_DIR%' -Force; Copy-Item '%PT_TMP%\platform-tools\AdbWinUsbApi.dll' '%SCRIPT_DIR%' -Force; Remove-Item -Force '%PT_ZIP%'; Remove-Item -Recurse -Force '%PT_TMP%'"

if %errorlevel% neq 0 (
    echo.
    echo [ERROR] No se pudo descargar o extraer adb.exe automaticamente.
    echo         Verifica tu conexion a Internet e intentalo de nuevo.
    echo.
    pause
    exit /b 1
)

if exist "%SCRIPT_DIR%adb.exe" (
    set "ADB_EXE=%SCRIPT_DIR%adb.exe"
    echo [OK] adb.exe, AdbWinApi.dll y AdbWinUsbApi.dll listos. Archivo .zip temporal eliminado.
) else (
    echo [ERROR] No se encontro adb.exe tras la extraccion.
    pause
    exit /b 1
)

:ADB_READY
echo.
echo ----------------------------------------------------------------------------
echo   PREPARACION OBLIGATORIA EN TU TELEFONO HYPEROS:
echo   1. Ajustes ^> Acerca del telefono ^> Toca 7 veces en "Version del SO".
echo   2. Ajustes ^> Ajustes adicionales ^> Opciones de desarrollador:
echo        - Activa "Depuracion USB"
echo        - Activa "Depuracion USB (Ajustes de seguridad)"  [INDISPENSABLE]
echo   3. Conecta el telefono por cable USB y acepta el aviso de confianza.
echo ----------------------------------------------------------------------------
echo.
pause

echo.
echo [PASO 1/5] Buscando dispositivos Android conectados...
"%ADB_EXE%" start-server >nul 2>&1
"%ADB_EXE%" devices
echo.

"%ADB_EXE%" get-state >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] No se detecto ningun dispositivo autorizado.
    echo         - Revisa el cable USB y usa modo Transferencia de archivos.
    echo         - Acepta la ventana "Permitir depuracion USB" en la pantalla del telefono.
    echo.
    pause
    exit /b 1
)

set "ERRORS=0"

echo [PASO 2/5] Concediendo WRITE_SECURE_SETTINGS...
"%ADB_EXE%" shell pm grant %PKG% android.permission.WRITE_SECURE_SETTINGS
if !errorlevel! equ 0 (
    echo   [OK] WRITE_SECURE_SETTINGS concedido.
) else (
    echo   [ERROR] Fallo al conceder WRITE_SECURE_SETTINGS.
    echo           Asegurate de activar "Depuracion USB (Ajustes de seguridad)" en HyperOS
    echo           y de tener instalada la app HyperTask [%PKG%].
    set /a ERRORS+=1
)

echo.
echo [PASO 3/5] Concediendo PACKAGE_USAGE_STATS...
"%ADB_EXE%" shell pm grant %PKG% android.permission.PACKAGE_USAGE_STATS
if !errorlevel! equ 0 (
    echo   [OK] PACKAGE_USAGE_STATS concedido.
) else (
    echo   [ERROR] Fallo al conceder PACKAGE_USAGE_STATS.
    set /a ERRORS+=1
)

echo.
echo [PASO 4/5] Concediendo DUMP...
"%ADB_EXE%" shell pm grant %PKG% android.permission.DUMP
if !errorlevel! equ 0 (
    echo   [OK] DUMP concedido.
) else (
    echo   [ERROR] Fallo al conceder DUMP.
    set /a ERRORS+=1
)

echo.
echo [PASO 5/5] Agregando HyperTask a la lista blanca de ahorro de bateria...
"%ADB_EXE%" shell dumpsys deviceidle whitelist +%PKG%
if !errorlevel! equ 0 (
    echo   [OK] Exclusion de ahorro de bateria aplicada.
) else (
    echo   [AVISO] No se pudo aplicar la lista blanca de bateria automaticamente.
    echo           Puedes configurarla manualmente en Ajustes ^> Aplicaciones ^> HyperTask ^> Bateria.
    set /a ERRORS+=1
)

echo.
echo ============================================================================
if !ERRORS! equ 0 (
    echo   [EXITO] Modo Avanzado ADB activado correctamente para HyperTask.
    echo   Abre HyperTask ^> pestana Monitor y toca "Verificar".
) else (
    echo   [ATENCION] Se detectaron !ERRORS! errores durante la configuracion.
    echo   En HyperOS verifica especialmente:
    echo     1. "Depuracion USB (Ajustes de seguridad)" activada en Opciones de desarrollador.
    echo     2. HyperTask instalada [%PKG%].
    echo     3. Sesion de cuenta Mi iniciada si HyperOS la solicita para habilitar ajustes de seguridad.
)
echo ============================================================================
echo.
echo   NOTA DE SEGURIDAD: Ya puedes desconectar el cable y desactivar la
echo   'Depuracion USB' en Opciones de Desarrollador. Los permisos concedidos
echo   a HyperTask permaneceran activos incluso despues de reiniciar el dispositivo.
echo.
echo   AVISO DE RESPONSABILIDAD: Este script modifica permisos del sistema
echo   mediante ADB bajo tu propio riesgo. El autor de HyperTask no asume
echo   responsabilidad por danos, fallos de configuracion o mal uso de las
echo   automatizaciones en el dispositivo.
echo.
pause
exit /b !ERRORS!
