package com.example.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppEventMode
import com.example.model.ChargingTargetType
import com.example.model.DeviceStateConditionType
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.MobileDataMode
import com.example.model.OrientationMode
import com.example.model.ScreenConditionMode
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TriggerConfigBottomSheet(
  trigger: TriggerBlock,
  telemetry: DeviceTelemetry,
  installedApps: List<InstalledAppInfo>,
  isCapturingLocation: Boolean,
  onCaptureLocation: (String) -> Unit,
  onRefreshTelemetry: () -> Unit,
  onDismiss: () -> Unit,
  onSave: (TriggerBlock) -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember(trigger.id) { mutableStateOf(trigger) }

  val locationPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      onRefreshTelemetry()
      if (draft.type == TriggerType.LOCATION_ZONE) {
        onCaptureLocation(draft.id)
      }
    }

  val bgLocationPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshTelemetry()
    }

  val btPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshTelemetry()
    }

  val phonePermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshTelemetry()
    }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = draft.type.accentColor().copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(44.dp),
        ) {
          Icon(
            imageVector = draft.type.icon(),
            contentDescription = null,
            tint = draft.type.accentColor(),
            modifier = Modifier.padding(10.dp),
          )
        }
        Column {
          Text(stringResource(draft.type.titleRes), style = MaterialTheme.typography.titleLarge)
          Text(
            stringResource(draft.type.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      when (draft.type) {
        TriggerType.TIME_WINDOW -> TimeWindowConfig(draft) { draft = it }
        TriggerType.LOCATION_ZONE ->
          LocationZoneConfig(
            draft = draft,
            telemetry = telemetry,
            isCapturing = isCapturingLocation,
            onCapture = {
              if (telemetry.hasLocationPermission) {
                onCaptureLocation(draft.id)
              } else {
                locationPermLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  )
                )
              }
            },
            onRequestBackgroundLocation = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                bgLocationPermLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
              }
            },
            onUpdate = { draft = it },
          )
        TriggerType.WIFI_NETWORK ->
          WifiConfig(
            draft = draft,
            telemetry = telemetry,
            onRequestForegroundLocation = {
              locationPermLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_FINE_LOCATION,
                  Manifest.permission.ACCESS_COARSE_LOCATION,
                )
              )
            },
            onRequestBackgroundLocation = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                bgLocationPermLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
              }
            },
            onUpdate = { draft = it },
          )
        TriggerType.HOTSPOT_STATE ->
          BinaryConditionConfig(
            isEnabled = draft.requireEnabled,
            onLabel = stringResource(R.string.summary_hotspot_on),
            offLabel = stringResource(R.string.summary_hotspot_off),
            onToggle = { draft = draft.copy(requireEnabled = it) },
          )
        TriggerType.MOBILE_DATA -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MobileDataMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.mobileDataMode == mode,
                onClick = { draft = draft.copy(mobileDataMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
          if (
            (draft.mobileDataMode == MobileDataMode.NETWORK_4G ||
              draft.mobileDataMode == MobileDataMode.NETWORK_5G) &&
              !telemetry.hasPhoneStatePermission
          ) {
            OutlinedButton(
              onClick = { phonePermLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.Security, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(stringResource(R.string.btn_grant_phone_perm))
            }
          }
        }
        TriggerType.AIRPLANE_MODE ->
          BinaryConditionConfig(
            isEnabled = draft.requireEnabled,
            onLabel = stringResource(R.string.summary_airplane_on),
            offLabel = stringResource(R.string.summary_airplane_off),
            onToggle = { draft = draft.copy(requireEnabled = it) },
          )
        TriggerType.VPN_STATE ->
          BinaryConditionConfig(
            isEnabled = draft.requireEnabled,
            onLabel = stringResource(R.string.summary_vpn_on),
            offLabel = stringResource(R.string.summary_vpn_off),
            onToggle = { draft = draft.copy(requireEnabled = it) },
          )
        TriggerType.NFC_STATE ->
          BinaryConditionConfig(
            isEnabled = draft.requireEnabled,
            onLabel = stringResource(R.string.summary_nfc_on),
            offLabel = stringResource(R.string.summary_nfc_off),
            onToggle = { draft = draft.copy(requireEnabled = it) },
          )
        TriggerType.BLUETOOTH_DEVICE ->
          BluetoothConfig(
            draft = draft,
            telemetry = telemetry,
            onRequestBtPerm = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
              }
            },
            onUpdate = { draft = it },
          )
        TriggerType.WIRED_HEADSET ->
          BinaryConditionConfig(
            isEnabled = draft.requireEnabled,
            onLabel = stringResource(R.string.summary_headset_on),
            offLabel = stringResource(R.string.summary_headset_off),
            onToggle = { draft = draft.copy(requireEnabled = it) },
          )
        TriggerType.MEDIA_PLAYBACK ->
          BinaryConditionConfig(
            isEnabled = draft.requireEnabled,
            onLabel = stringResource(R.string.summary_media_playing),
            offLabel = stringResource(R.string.summary_media_paused),
            onToggle = { draft = draft.copy(requireEnabled = it) },
          )
        TriggerType.BATTERY_LEVEL -> BatteryConfig(draft) { draft = it }
        TriggerType.CHARGING_STATE -> {
          val selectedTarget = draft.effectiveChargingTarget()
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ChargingTargetType.entries.forEach { target ->
              FilterChip(
                selected = selectedTarget == target,
                onClick = {
                  draft =
                    draft.copy(
                      chargingTarget = target,
                      requireCharging = target != ChargingTargetType.DISCONNECTED,
                    )
                },
                label = { Text(stringResource(target.labelRes)) },
              )
            }
          }
        }
        TriggerType.SCREEN_STATE -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ScreenConditionMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.screenMode == mode,
                onClick = { draft = draft.copy(screenMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
        }
        TriggerType.ORIENTATION_STATE -> {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrientationMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.orientationMode == mode,
                onClick = { draft = draft.copy(orientationMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
        }
        TriggerType.BRIGHTNESS_LEVEL -> {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = draft.triggerBelowBrightness,
                onClick = { draft = draft.copy(triggerBelowBrightness = true) },
                label = { Text(stringResource(R.string.chip_battery_below)) },
              )
              FilterChip(
                selected = !draft.triggerBelowBrightness,
                onClick = { draft = draft.copy(triggerBelowBrightness = false) },
                label = { Text(stringResource(R.string.chip_battery_above)) },
              )
            }
            Text(
              stringResource(R.string.brightness_threshold_label, draft.brightnessThreshold),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Slider(
              value = draft.brightnessThreshold.toFloat(),
              onValueChange = { draft = draft.copy(brightnessThreshold = it.roundToInt()) },
              valueRange = 5f..100f,
            )
          }
        }
        TriggerType.DEVICE_STATE -> DeviceStateConfig(draft) { draft = it }
        TriggerType.APP_EVENT -> {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              AppEventMode.entries.forEach { mode ->
                FilterChip(
                  selected = draft.appEventMode == mode,
                  onClick = { draft = draft.copy(appEventMode = mode) },
                  label = { Text(stringResource(mode.labelRes)) },
                )
              }
            }
            if (!telemetry.hasUsageStatsPermission) {
              OutlinedButton(
                onClick = {
                  runCatching {
                    context.startActivity(
                      Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      }
                    )
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Rounded.Security, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.btn_grant_usage_access))
              }
            }
            AppPickerSection(
              installedApps = installedApps,
              selectedPackage = draft.targetAppPackage,
              allowAnyApp = false,
              onSelect = { pkg, label ->
                draft = draft.copy(targetAppPackage = pkg, targetAppLabel = label)
              },
            )
          }
        }
        TriggerType.NOTIFICATION_RECEIVED -> {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!telemetry.hasNotificationListenerPermission) {
              OutlinedButton(
                onClick = {
                  runCatching {
                    context.startActivity(
                      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      }
                    )
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Rounded.Security, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.btn_grant_notif_listener))
              }
            }
            OutlinedTextField(
              value = draft.notificationKeyword,
              onValueChange = { draft = draft.copy(notificationKeyword = it) },
              label = { Text(stringResource(R.string.label_notif_keyword)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            AppPickerSection(
              installedApps = installedApps,
              selectedPackage = draft.targetAppPackage,
              allowAnyApp = true,
              onSelect = { pkg, label ->
                draft = draft.copy(targetAppPackage = pkg, targetAppLabel = label)
              },
            )
          }
        }
      }

      Button(
        onClick = { onSave(draft) },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_trigger_config_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Icon(Icons.Rounded.Check, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_save_block))
      }
    }
  }
}

@Composable
private fun BinaryConditionConfig(
  isEnabled: Boolean,
  onLabel: String,
  offLabel: String,
  onToggle: (Boolean) -> Unit,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    FilterChip(
      selected = isEnabled,
      onClick = { onToggle(true) },
      label = { Text(onLabel) },
    )
    FilterChip(
      selected = !isEnabled,
      onClick = { onToggle(false) },
      label = { Text(offLabel) },
    )
  }
}

@Composable
internal fun AppPickerSection(
  installedApps: List<InstalledAppInfo>,
  selectedPackage: String,
  allowAnyApp: Boolean,
  onSelect: (packageName: String, label: String) -> Unit,
) {
  var appQuery by remember { mutableStateOf("") }
  val filtered =
    installedApps.filter {
      appQuery.isBlank() ||
        it.label.contains(appQuery, ignoreCase = true) ||
        it.packageName.contains(appQuery, ignoreCase = true)
    }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = appQuery,
      onValueChange = { appQuery = it },
      label = { Text(stringResource(R.string.label_search_app)) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    LazyColumn(
      modifier = Modifier.heightIn(max = 200.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (allowAnyApp) {
        item(key = "any_app_row") {
          val selected = selectedPackage.isBlank()
          Surface(
            shape = RoundedCornerShape(12.dp),
            border =
              if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().clickable { onSelect("", "") },
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(stringResource(R.string.any_app), style = MaterialTheme.typography.titleSmall)
              if (selected) {
                Icon(
                  Icons.Rounded.Check,
                  contentDescription = stringResource(R.string.cd_selected),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
      items(filtered, key = { it.packageName }) { app ->
        val selected = selectedPackage == app.packageName
        Surface(
          shape = RoundedCornerShape(12.dp),
          border =
            if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier =
            Modifier.fillMaxWidth().clickable { onSelect(app.packageName, app.label) },
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(app.label, style = MaterialTheme.typography.titleSmall)
              Text(app.packageName, style = MaterialTheme.typography.labelSmall)
            }
            if (selected) {
              Icon(
                Icons.Rounded.Check,
                contentDescription = stringResource(R.string.cd_selected),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeWindowConfig(draft: TriggerBlock, onUpdate: (TriggerBlock) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
      TimeStepperCard(
        label = stringResource(R.string.time_start),
        hour = draft.startHour,
        minute = draft.startMinute,
        modifier = Modifier.weight(1f),
        onTimeChange = { h, m -> onUpdate(draft.copy(startHour = h, startMinute = m)) },
      )
      TimeStepperCard(
        label = stringResource(R.string.time_end),
        hour = draft.endHour,
        minute = draft.endMinute,
        modifier = Modifier.weight(1f),
        onTimeChange = { h, m -> onUpdate(draft.copy(endHour = h, endMinute = m)) },
      )
    }
    Text(stringResource(R.string.active_days), style = MaterialTheme.typography.titleSmall)
    val dayNames =
      listOf(
        1 to stringResource(R.string.day_mon),
        2 to stringResource(R.string.day_tue),
        3 to stringResource(R.string.day_wed),
        4 to stringResource(R.string.day_thu),
        5 to stringResource(R.string.day_fri),
        6 to stringResource(R.string.day_sat),
        7 to stringResource(R.string.day_sun),
      )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      dayNames.forEach { (dayInt, label) ->
        val selected = draft.daysOfWeek.contains(dayInt)
        FilterChip(
          selected = selected,
          onClick = {
            val next =
              if (selected) draft.daysOfWeek - dayInt else (draft.daysOfWeek + dayInt).sorted()
            onUpdate(draft.copy(daysOfWeek = next))
          },
          label = { Text(label) },
        )
      }
    }
  }
}

@Composable
private fun TimeStepperCard(
  label: String,
  hour: Int,
  minute: Int,
  modifier: Modifier = Modifier,
  onTimeChange: (Int, Int) -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(label, style = MaterialTheme.typography.labelLarge)
      Text(
        "%02d:%02d".format(hour, minute),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = { onTimeChange((hour + 23) % 24, minute) }) {
          Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.cd_dec_hour))
        }
        IconButton(onClick = { onTimeChange((hour + 1) % 24, minute) }) {
          Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_inc_hour))
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = minute == 0,
          onClick = { onTimeChange(hour, 0) },
          label = { Text(":00") },
        )
        FilterChip(
          selected = minute == 30,
          onClick = { onTimeChange(hour, 30) },
          label = { Text(":30") },
        )
      }
    }
  }
}

@Composable
private fun LocationZoneConfig(
  draft: TriggerBlock,
  telemetry: DeviceTelemetry,
  isCapturing: Boolean,
  onCapture: () -> Unit,
  onRequestBackgroundLocation: () -> Unit,
  onUpdate: (TriggerBlock) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    OutlinedTextField(
      value = draft.zoneName,
      onValueChange = { onUpdate(draft.copy(zoneName = it)) },
      label = { Text(stringResource(R.string.label_zone_name)) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = draft.triggerOnEnter,
        onClick = { onUpdate(draft.copy(triggerOnEnter = true)) },
        label = { Text(stringResource(R.string.chip_on_enter)) },
      )
      FilterChip(
        selected = !draft.triggerOnEnter,
        onClick = { onUpdate(draft.copy(triggerOnEnter = false)) },
        label = { Text(stringResource(R.string.chip_on_exit)) },
      )
    }
    Text(
      stringResource(R.string.detection_radius, draft.radiusMeters),
      style = MaterialTheme.typography.titleSmall,
    )
    Slider(
      value = draft.radiusMeters.toFloat(),
      onValueChange = { onUpdate(draft.copy(radiusMeters = it.roundToInt())) },
      valueRange = 50f..1000f,
    )
    val latText =
      if (draft.latitude == 0.0 && draft.longitude == 0.0) {
        telemetry.latitude?.let {
          "${"%.4f".format(it)}, ${"%.4f".format(telemetry.longitude ?: 0.0)}"
        } ?: stringResource(R.string.coords_none)
      } else {
        "${"%.4f".format(draft.latitude)}, ${"%.4f".format(draft.longitude)}"
      }
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          stringResource(R.string.coords_label, latText),
          style = MaterialTheme.typography.labelMedium,
        )
        FilledTonalButton(
          onClick = onCapture,
          enabled = !isCapturing,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.MyLocation, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            stringResource(
              if (isCapturing) R.string.btn_capturing_gps else R.string.btn_capture_gps
            )
          )
        }
      }
    }
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        telemetry.hasLocationPermission &&
        !telemetry.hasBackgroundLocationPermission
    ) {
      BackgroundLocationNoticeCard(onRequestBackgroundLocation = onRequestBackgroundLocation)
    }
  }
}

@Composable
private fun BackgroundLocationNoticeCard(onRequestBackgroundLocation: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = stringResource(R.string.bg_location_notice_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = onRequestBackgroundLocation,
        modifier = Modifier.fillMaxWidth().testTag("grant_bg_location_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_grant_bg_location))
      }
    }
  }
}

@Composable
private fun WifiConfig(
  draft: TriggerBlock,
  telemetry: DeviceTelemetry,
  onRequestForegroundLocation: () -> Unit,
  onRequestBackgroundLocation: () -> Unit,
  onUpdate: (TriggerBlock) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = draft.requireWifiConnected,
        onClick = { onUpdate(draft.copy(requireWifiConnected = true)) },
        label = { Text(stringResource(R.string.chip_wifi_connected)) },
      )
      FilterChip(
        selected = !draft.requireWifiConnected,
        onClick = { onUpdate(draft.copy(requireWifiConnected = false)) },
        label = { Text(stringResource(R.string.chip_wifi_disconnected)) },
      )
    }
    OutlinedTextField(
      value = draft.wifiSsid,
      onValueChange = { onUpdate(draft.copy(wifiSsid = it)) },
      label = { Text(stringResource(R.string.label_wifi_ssid)) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    if (telemetry.wifiSsid.isNotBlank()) {
      FilledTonalButton(
        onClick = { onUpdate(draft.copy(wifiSsid = telemetry.wifiSsid)) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(R.string.btn_use_current_wifi, telemetry.wifiSsid))
      }
    }
    if (!telemetry.hasLocationPermission) {
      OutlinedButton(
        onClick = onRequestForegroundLocation,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_grant_sensor_perms))
      }
    } else if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !telemetry.hasBackgroundLocationPermission
    ) {
      BackgroundLocationNoticeCard(onRequestBackgroundLocation = onRequestBackgroundLocation)
    }
  }
}

@Composable
private fun BluetoothConfig(
  draft: TriggerBlock,
  telemetry: DeviceTelemetry,
  onRequestBtPerm: () -> Unit,
  onUpdate: (TriggerBlock) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = draft.requireBtConnected,
        onClick = { onUpdate(draft.copy(requireBtConnected = true)) },
        label = { Text(stringResource(R.string.chip_bt_connect)) },
      )
      FilterChip(
        selected = !draft.requireBtConnected,
        onClick = { onUpdate(draft.copy(requireBtConnected = false)) },
        label = { Text(stringResource(R.string.chip_bt_disconnect)) },
      )
    }
    if (!telemetry.hasBluetoothPermission) {
      OutlinedButton(onClick = onRequestBtPerm, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Security, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_grant_bt_perm))
      }
    } else if (telemetry.pairedBluetoothDevices.isNotEmpty()) {
      Text(stringResource(R.string.paired_devices_title), style = MaterialTheme.typography.titleSmall)
      LazyColumn(
        modifier = Modifier.heightIn(max = 180.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            border =
              if (draft.btDeviceAddress.isBlank()) {
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              } else null,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier =
              Modifier.fillMaxWidth().clickable {
                onUpdate(draft.copy(btDeviceName = "", btDeviceAddress = ""))
              },
          ) {
            Text(
              stringResource(R.string.any_bt_device),
              modifier = Modifier.padding(12.dp),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
        items(telemetry.pairedBluetoothDevices, key = { it.address }) { peer ->
          val selected = draft.btDeviceAddress == peer.address
          Surface(
            shape = RoundedCornerShape(12.dp),
            border =
              if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier =
              Modifier.fillMaxWidth().clickable {
                onUpdate(draft.copy(btDeviceName = peer.name, btDeviceAddress = peer.address))
              },
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(peer.name, style = MaterialTheme.typography.titleSmall)
              Text(peer.address, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    } else {
      OutlinedTextField(
        value = draft.btDeviceName,
        onValueChange = { onUpdate(draft.copy(btDeviceName = it)) },
        label = { Text(stringResource(R.string.label_bt_device_name)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun BatteryConfig(draft: TriggerBlock, onUpdate: (TriggerBlock) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = draft.triggerBelowBattery,
        onClick = { onUpdate(draft.copy(triggerBelowBattery = true)) },
        label = { Text(stringResource(R.string.chip_battery_below)) },
      )
      FilterChip(
        selected = !draft.triggerBelowBattery,
        onClick = { onUpdate(draft.copy(triggerBelowBattery = false)) },
        label = { Text(stringResource(R.string.chip_battery_above)) },
      )
    }
    Text(
      stringResource(R.string.battery_threshold_label, draft.batteryThreshold),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Slider(
      value = draft.batteryThreshold.toFloat(),
      onValueChange = { onUpdate(draft.copy(batteryThreshold = it.roundToInt())) },
      valueRange = 5f..100f,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceStateConfig(draft: TriggerBlock, onUpdate: (TriggerBlock) -> Unit) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    DeviceStateConditionType.entries.forEach { stateType ->
      FilterChip(
        selected = draft.deviceStateType == stateType,
        onClick = { onUpdate(draft.copy(deviceStateType = stateType)) },
        label = { Text(stringResource(stateType.labelRes)) },
      )
    }
  }
}
