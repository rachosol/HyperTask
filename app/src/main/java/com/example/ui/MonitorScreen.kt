package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExecutionLog
import com.example.ui.theme.LocalHyperAccents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonitorScreen(
  uiState: MainUiState,
  onRefreshTelemetry: () -> Unit,
  onCheckAdbPermissions: () -> Unit,
  onToggleBackgroundEngine: (Boolean) -> Unit,
  onClearLogs: () -> Unit,
  onExportJson: () -> String,
  onImportJson: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val accents = LocalHyperAccents.current
  val telemetry = uiState.telemetry

  val notifPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshTelemetry()
      onToggleBackgroundEngine(true)
    }

  val sensorsPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      onRefreshTelemetry()
    }

  val exportDocLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(onExportJson().toByteArray(Charsets.UTF_8))
          }
          onShowMessage(context.getString(R.string.msg_backup_exported))
        }.onFailure { onShowMessage(context.getString(R.string.msg_backup_save_error)) }
      }
    }

  val importDocLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        runCatching {
          val text =
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
              .orEmpty()
          onImportJson(text)
        }.onFailure { onShowMessage(context.getString(R.string.msg_backup_read_error)) }
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "engine_card") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  color = accents.emerald.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.size(44.dp),
                ) {
                  Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = accents.emerald,
                    modifier = Modifier.padding(10.dp),
                  )
                }
                Column {
                  Text(stringResource(R.string.engine_card_title), style = MaterialTheme.typography.titleMedium)
                  Text(
                    stringResource(R.string.engine_card_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = uiState.isEngineEnabled,
                onCheckedChange = { wantEnable ->
                  if (wantEnable && !telemetry.hasNotificationPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                  ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    onToggleBackgroundEngine(wantEnable)
                  }
                },
                modifier = Modifier.testTag("background_engine_switch"),
              )
            }
          }
        }
      }

      item(key = "adb_mode_card") {
        AdbModeCard(
          adbStatus = uiState.adbStatus,
          onCheckPermissions = onCheckAdbPermissions,
          onShowMessage = onShowMessage,
        )
      }

      item(key = "sensors_card") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(stringResource(R.string.sensors_card_title), style = MaterialTheme.typography.titleMedium)
              IconButton(
                onClick = onRefreshTelemetry,
                modifier = Modifier.testTag("refresh_telemetry_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.cd_refresh_sensors))
              }
            }

            SensorStatusRow(
              icon = Icons.Rounded.BatteryChargingFull,
              title = stringResource(R.string.sensor_power_title),
              value =
                stringResource(
                  R.string.sensor_power_value,
                  telemetry.batteryPercent,
                  telemetry.chargingSource.ifBlank { stringResource(R.string.charging_battery) },
                ),
              accent = accents.amber,
            )
            SensorStatusRow(
              icon = Icons.Rounded.Wifi,
              title = stringResource(R.string.sensor_wifi_title),
              value =
                when {
                  telemetry.wifiSsid.isNotBlank() ->
                    stringResource(R.string.sensor_wifi_ssid, telemetry.wifiSsid)
                  telemetry.wifiConnected -> stringResource(R.string.sensor_wifi_no_ssid)
                  telemetry.wifiEnabled -> stringResource(R.string.sensor_wifi_enabled)
                  else -> stringResource(R.string.sensor_wifi_off)
                },
              accent = accents.azure,
            )
            SensorStatusRow(
              icon = Icons.Rounded.Bluetooth,
              title = stringResource(R.string.sensor_bt_title),
              value =
                if (telemetry.bluetoothEnabled) {
                  stringResource(R.string.sensor_bt_on, telemetry.pairedBluetoothDevices.size)
                } else {
                  stringResource(R.string.sensor_bt_off)
                },
              accent = accents.cyan,
            )
            SensorStatusRow(
              icon = Icons.Rounded.LocationOn,
              title = stringResource(R.string.sensor_location_title),
              value =
                if (telemetry.latitude != null && telemetry.longitude != null) {
                  "${"%.4f".format(telemetry.latitude)}, ${"%.4f".format(telemetry.longitude)}"
                } else if (telemetry.hasLocationPermission) {
                  stringResource(R.string.sensor_location_waiting)
                } else {
                  stringResource(R.string.sensor_location_pending)
                },
              accent = accents.emerald,
            )
            val yesLabel = stringResource(R.string.bool_yes)
            val noLabel = stringResource(R.string.bool_no)
            SensorStatusRow(
              icon = Icons.Rounded.PhoneAndroid,
              title = stringResource(R.string.sensor_hyperos_title),
              value =
                stringResource(
                  R.string.sensor_hyperos_value,
                  stringResource(telemetry.ringerMode.labelRes),
                  if (telemetry.isPowerSave) yesLabel else noLabel,
                  if (telemetry.isDarkMode) yesLabel else noLabel,
                ),
              accent = accents.violet,
            )
            SensorStatusRow(
              icon = Icons.Rounded.Wifi,
              title = stringResource(R.string.sensor_net_extras_title),
              value =
                stringResource(
                  R.string.sensor_net_extras_value,
                  if (telemetry.isHotspotEnabled) yesLabel else noLabel,
                  if (telemetry.isMobileDataEnabled) yesLabel else noLabel,
                  if (telemetry.isVpnActive) yesLabel else noLabel,
                  if (telemetry.isNfcEnabled) yesLabel else noLabel,
                ),
              accent = accents.cyan,
            )
            SensorStatusRow(
              icon = Icons.Rounded.NotificationsActive,
              title = stringResource(R.string.sensor_media_display_title),
              value =
                stringResource(
                  R.string.sensor_media_display_value,
                  telemetry.brightnessPercent,
                  if (telemetry.isWiredHeadsetConnected) yesLabel else noLabel,
                  if (telemetry.isMediaPlaying) yesLabel else noLabel,
                ),
              accent = accents.coral,
            )

            if (!telemetry.hasLocationPermission || !telemetry.hasBluetoothPermission) {
              Button(
                onClick = {
                  val perms =
                    mutableListOf(
                      Manifest.permission.ACCESS_FINE_LOCATION,
                      Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    perms.add(Manifest.permission.BLUETOOTH_CONNECT)
                  }
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                  }
                  sensorsPermLauncher.launch(perms.toTypedArray())
                },
                modifier = Modifier.fillMaxWidth().testTag("grant_sensor_permissions_button"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text(stringResource(R.string.btn_grant_sensor_perms))
              }
            }
          }
        }
      }

      item(key = "backup_card") {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.backup_card_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              FilledTonalButton(
                onClick = { exportDocLauncher.launch("hypertask_routines.json") },
                enabled = uiState.routines.isNotEmpty(),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_export))
              }
              OutlinedButton(
                onClick = { importDocLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_import))
              }
            }
          }
        }
      }

      item(key = "logs_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            stringResource(R.string.logs_title, uiState.logs.size),
            style = MaterialTheme.typography.titleMedium,
          )
          if (uiState.logs.isNotEmpty()) {
            IconButton(onClick = onClearLogs) {
              Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.cd_clear_logs))
            }
          }
        }
      }

      if (uiState.logs.isEmpty()) {
        item(key = "empty_logs") {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              stringResource(R.string.logs_empty),
              modifier = Modifier.padding(16.dp),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(uiState.logs, key = { it.id }) { log ->
          ExecutionLogRow(log = log)
        }
      }

      item(key = "monitor_bottom_space") { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun SensorStatusRow(
  icon: ImageVector,
  title: String,
  value: String,
  accent: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      color = accent.copy(alpha = 0.14f),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.size(38.dp),
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(8.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ExecutionLogRow(log: ExecutionLog) {
  val accents = LocalHyperAccents.current
  val fmt = SimpleDateFormat("HH:mm:ss · dd/MM", Locale.getDefault())
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (log.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = if (log.success) accents.emerald else accents.coral,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            log.routineName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            fmt.format(Date(log.executedAt)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          log.triggerSource,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          log.summary,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
