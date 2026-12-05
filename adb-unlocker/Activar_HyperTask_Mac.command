#!/usr/bin/env bash
set -u

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

PKG="com.rachosol.hypertask"
PT_URL="https://dl.google.com/android/repository/platform-tools-latest-darwin.zip"
PT_ZIP="$SCRIPT_DIR/platform-tools.zip"
PT_TMP="$SCRIPT_DIR/platform-tools-tmp"
ADB_BIN=""

echo "============================================================================"
echo "  HyperTask ($PKG) - Activador de Modo Avanzado (ADB)"
echo "  Compatible con HyperOS 4.0+ / Android (macOS Intel y Apple Silicon)"
echo "============================================================================"
echo ""
echo "  AVISO DE RESPONSABILIDAD: Este script modifica permisos del sistema"
echo "  mediante ADB bajo tu propio riesgo. El autor de HyperTask no asume"
echo "  responsabilidad por danos, fallos de configuracion o mal uso de las"
echo "  automatizaciones en el dispositivo."
echo ""

# 1. Verificar si adb esta disponible en la carpeta actual o en el PATH
if [ -x "$SCRIPT_DIR/adb" ]; then
  ADB_BIN="$SCRIPT_DIR/adb"
  echo "[OK] Se encontro adb en la carpeta actual."
elif command -v adb >/dev/null 2>&1; then
  ADB_BIN="$(command -v adb)"
  echo "[OK] Se encontro adb en el sistema: $ADB_BIN"
else
  echo "[INFO] adb no encontrado. Descargando Android Platform Tools oficiales de Google..."
  echo "       Origen: $PT_URL"
  echo ""

  if ! curl -fL "$PT_URL" -o "$PT_ZIP"; then
    echo "[ERROR] No se pudo descargar Platform Tools. Revisa tu conexion a Internet."
    read -r -p "Presiona Enter para cerrar..."
    exit 1
  fi

  rm -rf "$PT_TMP"
  if ! unzip -q "$PT_ZIP" "platform-tools/adb" -d "$PT_TMP"; then
    echo "[ERROR] No se pudo descomprimir platform-tools.zip."
    rm -f "$PT_ZIP"
    read -r -p "Presiona Enter para cerrar..."
    exit 1
  fi

  mv -f "$PT_TMP/platform-tools/adb" "$SCRIPT_DIR/adb"
  chmod +x "$SCRIPT_DIR/adb"
  xattr -d com.apple.quarantine "$SCRIPT_DIR/adb" >/dev/null 2>&1 || true
  rm -rf "$PT_TMP" "$PT_ZIP"
  ADB_BIN="$SCRIPT_DIR/adb"
  echo "[OK] adb instalado localmente y archivo .zip temporal eliminado."
fi

echo ""
echo "----------------------------------------------------------------------------"
echo "  PREPARACION OBLIGATORIA EN TU TELEFONO HYPEROS:"
echo "  1. Ajustes -> Acerca del telefono -> Toca 7 veces en 'Version del SO'."
echo "  2. Ajustes -> Ajustes adicionales -> Opciones de desarrollador:"
echo "       - Activa 'Depuracion USB'"
echo "       - Activa 'Depuracion USB (Ajustes de seguridad)'  [INDISPENSABLE]"
echo "  3. Conecta el telefono por USB y acepta el aviso de confianza en pantalla."
echo "----------------------------------------------------------------------------"
echo ""
read -r -p "Cuando estes listo, presiona Enter para continuar..."

echo ""
echo "[PASO 1/5] Buscando dispositivos Android conectados..."
"$ADB_BIN" start-server >/dev/null 2>&1 || true
"$ADB_BIN" devices
echo ""

if ! "$ADB_BIN" get-state >/dev/null 2>&1; then
  echo "[ERROR] No se detecto ningun dispositivo autorizado."
  echo "        - Revisa el cable USB y acepta 'Permitir depuracion USB' en el telefono."
  echo ""
  read -r -p "Presiona Enter para cerrar..."
  exit 1
fi

ERRORS=0

echo "[PASO 2/5] Concediendo WRITE_SECURE_SETTINGS..."
if "$ADB_BIN" shell pm grant "$PKG" android.permission.WRITE_SECURE_SETTINGS; then
  echo "  [OK] WRITE_SECURE_SETTINGS concedido."
else
  echo "  [ERROR] Fallo al conceder WRITE_SECURE_SETTINGS."
  echo "          Verifica que 'Depuracion USB (Ajustes de seguridad)' este activa en HyperOS"
  echo "          y que HyperTask ($PKG) este instalada."
  ERRORS=$((ERRORS + 1))
fi

echo ""
echo "[PASO 3/5] Concediendo PACKAGE_USAGE_STATS..."
if "$ADB_BIN" shell pm grant "$PKG" android.permission.PACKAGE_USAGE_STATS; then
  echo "  [OK] PACKAGE_USAGE_STATS concedido."
else
  echo "  [ERROR] Fallo al conceder PACKAGE_USAGE_STATS."
  ERRORS=$((ERRORS + 1))
fi

echo ""
echo "[PASO 4/5] Concediendo DUMP..."
if "$ADB_BIN" shell pm grant "$PKG" android.permission.DUMP; then
  echo "  [OK] DUMP concedido."
else
  echo "  [ERROR] Fallo al conceder DUMP."
  ERRORS=$((ERRORS + 1))
fi

echo ""
echo "[PASO 5/5] Agregando HyperTask a la lista blanca de ahorro de bateria..."
if "$ADB_BIN" shell dumpsys deviceidle whitelist +"$PKG"; then
  echo "  [OK] Exclusion de ahorro de bateria aplicada."
else
  echo "  [AVISO] No se pudo aplicar la lista blanca de bateria automaticamente."
  echo "          Configurala manualmente en Ajustes -> Aplicaciones -> HyperTask -> Bateria."
  ERRORS=$((ERRORS + 1))
fi

echo ""
echo "============================================================================"
if [ "$ERRORS" -eq 0 ]; then
  echo "  [EXITO] Modo Avanzado ADB activado correctamente para HyperTask."
  echo "  Abre HyperTask -> pestana Monitor y toca 'Verificar'."
else
  echo "  [ATENCION] Se detectaron $ERRORS error(es) durante la activacion."
  echo "  En HyperOS revisa especialmente:"
  echo "    1. 'Depuracion USB (Ajustes de seguridad)' activada."
  echo "    2. HyperTask instalada ($PKG)."
  echo "    3. Cuenta Mi iniciada si HyperOS la requiere para activar ajustes de seguridad."
fi
echo "============================================================================"
echo ""
echo "  NOTA DE SEGURIDAD: Ya puedes desconectar el cable y desactivar la"
echo "  'Depuracion USB' en Opciones de Desarrollador. Los permisos concedidos"
echo "  a HyperTask permaneceran activos incluso despues de reiniciar el dispositivo."
echo ""
echo "  AVISO DE RESPONSABILIDAD: Este script modifica permisos del sistema"
echo "  mediante ADB bajo tu propio riesgo. El autor de HyperTask no asume"
echo "  responsabilidad por danos, fallos de configuracion o mal uso de las"
echo "  automatizaciones en el dispositivo."
echo ""
read -r -p "Presiona Enter para cerrar..."
exit "$ERRORS"
