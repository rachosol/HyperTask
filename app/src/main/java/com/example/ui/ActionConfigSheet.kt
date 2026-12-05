package com.example.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.AudioStreamTarget
import com.example.model.DelayUnit
import com.example.model.DeviceTelemetry
import com.example.model.DndTargetMode
import com.example.model.HyperProfilePreset
import com.example.model.InstalledAppInfo
import com.example.model.MediaControlAction
import com.example.model.RingerTargetMode
import com.example.model.RotationTargetMode
import com.example.model.Routine
import com.example.model.SystemPanelTarget
import com.example.model.ToggleMode
import com.example.model.VibrationPatternType
import com.example.ui.theme.LocalHyperAccents
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActionConfigBottomSheet(
  action: ActionBlock,
  telemetry: DeviceTelemetry,
  isAdbModeActive: Boolean,
  installedApps: List<InstalledAppInfo>,
  availableRoutines: List<Routine>,
  onRefreshTelemetry: () -> Unit,
  onDismiss: () -> Unit,
  onSave: (ActionBlock) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember(action.id) { mutableStateOf(action) }
  val context = LocalContext.current

  val openWriteSettings: () -> Unit = {
    runCatching {
      context.startActivity(
        Intent(
          Settings.ACTION_MANAGE_WRITE_SETTINGS,
          Uri.parse("package:${context.packageName}"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      )
    }
    onRefreshTelemetry()
  }

  val openDndSettings: () -> Unit = {
    runCatching {
      context.startActivity(
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    }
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

      if (draft.type.supportsAdbSilentMode) {
        AdbExecutionModeBanner(isAdbModeActive = isAdbModeActive)
      }

      when (draft.type) {
        ActionType.TOGGLE_HOTSPOT,
        ActionType.TOGGLE_WIFI,
        ActionType.TOGGLE_BLUETOOTH,
        ActionType.TOGGLE_AIRPLANE_MODE,
        ActionType.TOGGLE_MOBILE_DATA,
        ActionType.TOGGLE_GPS,
        ActionType.DARK_MODE,
        ActionType.READING_MODE -> {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.toggleMode == mode,
                onClick = { draft = draft.copy(toggleMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
        }
        ActionType.SET_BRIGHTNESS -> {
          if (!telemetry.canWriteSettings && !isAdbModeActive) {
            WriteSettingsPermissionCard(onOpen = openWriteSettings)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(stringResource(R.string.label_brightness_auto), style = MaterialTheme.typography.titleSmall)
            Switch(
              checked = draft.brightnessAuto,
              onCheckedChange = { draft = draft.copy(brightnessAuto = it) },
            )
          }
          if (!draft.brightnessAuto) {
            Text(
              stringResource(R.string.target_brightness_label, draft.brightnessPercent),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Slider(
              value = draft.brightnessPercent.toFloat(),
              onValueChange = { draft = draft.copy(brightnessPercent = it.roundToInt()) },
              valueRange = 5f..100f,
            )
          }
        }
        ActionType.SCREEN_TIMEOUT -> {
          if (!telemetry.canWriteSettings && !isAdbModeActive) {
            WriteSettingsPermissionCard(onOpen = openWriteSettings)
          }
          val presets = listOf(15, 30, 60, 120, 300, 600, 1800)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            presets.forEach { sec ->
              val label =
                if (sec >= 60) stringResource(R.string.timeout_min_short, sec / 60)
                else stringResource(R.string.timeout_sec_short, sec)
              FilterChip(
                selected = draft.screenTimeoutSeconds == sec,
                onClick = { draft = draft.copy(screenTimeoutSeconds = sec) },
                label = { Text(label) },
              )
            }
          }
        }
        ActionType.ROTATION_LOCK -> {
          if (!telemetry.canWriteSettings && !isAdbModeActive) {
            WriteSettingsPermissionCard(onOpen = openWriteSettings)
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RotationTargetMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.rotationMode == mode,
                onClick = { draft = draft.copy(rotationMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
        }
        ActionType.MEDIA_CONTROL -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MediaControlAction.entries.forEach { ctrl ->
              FilterChip(
                selected = draft.mediaControl == ctrl,
                onClick = { draft = draft.copy(mediaControl = ctrl) },
                label = { Text(stringResource(ctrl.labelRes)) },
              )
            }
          }
        }
        ActionType.DND_MODE -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DndTargetMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.dndMode == mode,
                onClick = { draft = draft.copy(dndMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
          if (!telemetry.hasDndPolicyAccess) {
            OutlinedButton(onClick = openDndSettings, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Rounded.Security, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(stringResource(R.string.btn_open_dnd_settings))
            }
          }
        }
        ActionType.NOTIFICATION -> {
          OutlinedTextField(
            value = draft.notificationTitle,
            onValueChange = { draft = draft.copy(notificationTitle = it) },
            label = { Text(stringResource(R.string.label_notif_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = draft.notificationMessage,
            onValueChange = { draft = draft.copy(notificationMessage = it) },
            label = { Text(stringResource(R.string.label_notif_msg)) },
            modifier = Modifier.fillMaxWidth(),
          )
          DynamicVariablesRow { token ->
            draft = draft.copy(notificationMessage = "${draft.notificationMessage} $token".trim())
          }
        }
        ActionType.RINGER_MODE -> {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RingerTargetMode.entries.forEach { mode ->
              FilterChip(
                selected = draft.ringerMode == mode,
                onClick = { draft = draft.copy(ringerMode = mode) },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
          if (draft.ringerMode == RingerTargetMode.SILENT && !telemetry.hasDndPolicyAccess) {
            OutlinedButton(onClick = openDndSettings, modifier = Modifier.fillMaxWidth()) {
              Text(stringResource(R.string.btn_open_dnd_settings))
            }
          }
        }
        ActionType.MEDIA_VOLUME -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AudioStreamTarget.entries.forEach { stream ->
              FilterChip(
                selected = draft.audioStream == stream,
                onClick = { draft = draft.copy(audioStream = stream) },
                label = { Text(stringResource(stream.labelRes)) },
              )
            }
          }
          Text(
            stringResource(R.string.target_volume_label, draft.volumePercent),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Slider(
            value = draft.volumePercent.toFloat(),
            onValueChange = { draft = draft.copy(volumePercent = it.roundToInt()) },
            valueRange = 0f..100f,
          )
        }
        ActionType.FLASHLIGHT -> {
          val curMode = draft.effectiveFlashlightMode()
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleMode.entries.forEach { mode ->
              FilterChip(
                selected = curMode == mode,
                onClick = {
                  draft = draft.copy(flashlightMode = mode, flashlightOn = mode != ToggleMode.OFF)
                },
                label = { Text(stringResource(mode.labelRes)) },
              )
            }
          }
        }
        ActionType.VIBRATE_PATTERN -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            VibrationPatternType.entries.forEach { pattern ->
              FilterChip(
                selected = draft.vibrationPattern == pattern,
                onClick = { draft = draft.copy(vibrationPattern = pattern) },
                label = { Text(stringResource(pattern.labelRes)) },
              )
            }
          }
        }
        ActionType.LAUNCH_APP -> {
          AppPickerSection(
            installedApps = installedApps,
            selectedPackage = draft.targetPackageName,
            allowAnyApp = false,
            onSelect = { pkg, label ->
              draft = draft.copy(targetPackageName = pkg, targetAppLabel = label)
            },
          )
        }
        ActionType.SPEAK_TEXT -> {
          OutlinedTextField(
            value = draft.speechText,
            onValueChange = { draft = draft.copy(speechText = it) },
            label = { Text(stringResource(R.string.label_speech_phrase)) },
            modifier = Modifier.fillMaxWidth(),
          )
          DynamicVariablesRow { token ->
            draft = draft.copy(speechText = "${draft.speechText} $token".trim())
          }
        }
        ActionType.OPEN_URL -> {
          OutlinedTextField(
            value = draft.urlToOpen,
            onValueChange = { draft = draft.copy(urlToOpen = it) },
            label = { Text(stringResource(R.string.label_url_input)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        ActionType.COPY_CLIPBOARD -> {
          OutlinedTextField(
            value = draft.clipboardText,
            onValueChange = { draft = draft.copy(clipboardText = it) },
            label = { Text(stringResource(R.string.label_clipboard_input)) },
            modifier = Modifier.fillMaxWidth(),
          )
          DynamicVariablesRow { token ->
            draft = draft.copy(clipboardText = "${draft.clipboardText} $token".trim())
          }
        }
        ActionType.OPEN_SYSTEM_PANEL -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SystemPanelTarget.entries.forEach { panel ->
              FilterChip(
                selected = draft.systemPanel == panel,
                onClick = { draft = draft.copy(systemPanel = panel) },
                label = { Text(stringResource(panel.labelRes)) },
              )
            }
          }
        }
        ActionType.HYPER_MODE_PROFILE -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HyperProfilePreset.entries.forEach { preset ->
              FilterChip(
                selected = draft.hyperProfile == preset,
                onClick = { draft = draft.copy(hyperProfile = preset) },
                label = { Text(stringResource(preset.labelRes)) },
              )
            }
          }
        }
        ActionType.DELAY -> {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DelayUnit.entries.forEach { unit ->
              FilterChip(
                selected = draft.delayUnit == unit,
                onClick = {
                  val clamped =
                    if (unit == DelayUnit.MINUTES) draft.delaySeconds.coerceIn(1, 30)
                    else draft.delaySeconds.coerceIn(1, 59)
                  draft = draft.copy(delayUnit = unit, delaySeconds = clamped)
                },
                label = { Text(stringResource(unit.shortLabelRes)) },
              )
            }
          }
          val maxVal = if (draft.delayUnit == DelayUnit.MINUTES) 30f else 59f
          Text(
            text =
              if (draft.delayUnit == DelayUnit.MINUTES) {
                stringResource(R.string.pause_duration_min_label, draft.delaySeconds)
              } else {
                stringResource(R.string.pause_duration_label, draft.delaySeconds)
              },
            style = MaterialTheme.typography.titleSmall,
          )
          Slider(
            value = draft.delaySeconds.toFloat().coerceIn(1f, maxVal),
            onValueChange = { draft = draft.copy(delaySeconds = it.roundToInt()) },
            valueRange = 1f..maxVal,
          )
        }
        ActionType.RUN_ROUTINE -> {
          if (availableRoutines.isEmpty()) {
            Text(
              text = stringResource(R.string.no_other_routines_hint),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            LazyColumn(
              modifier = Modifier.heightIn(max = 200.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(availableRoutines, key = { it.id }) { item ->
                val selected = draft.targetRoutineId == item.id
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  border =
                    if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null,
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  modifier =
                    Modifier.fillMaxWidth().clickable {
                      draft = draft.copy(targetRoutineId = item.id, targetRoutineName = item.name)
                    },
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                    if (selected) {
                      Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.cd_selected),
                        tint = MaterialTheme.colorScheme.secondary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      Button(
        onClick = { onSave(draft) },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_action_config_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
      ) {
        Icon(Icons.Rounded.Check, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_save_action))
      }
    }
  }
}

@Composable
private fun AdbExecutionModeBanner(isAdbModeActive: Boolean) {
  val accents = LocalHyperAccents.current
  val accent = if (isAdbModeActive) accents.emerald else accents.amber
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().testTag("action_adb_mode_banner"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (isAdbModeActive) Icons.Rounded.Bolt else Icons.Rounded.Info,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text =
          stringResource(
            if (isAdbModeActive) R.string.adb_action_badge_active
            else R.string.adb_action_badge_fallback
          ),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = accent,
      )
    }
  }
}

@Composable
private fun WriteSettingsPermissionCard(onOpen: () -> Unit) {
  OutlinedButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
    Icon(Icons.Rounded.Security, contentDescription = null)
    Spacer(Modifier.width(8.dp))
    Text(stringResource(R.string.btn_grant_write_settings))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DynamicVariablesRow(onInsert: (String) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.label_insert_variable),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      listOf("{time}", "{battery}", "{wifi}", "{date}").forEach { token ->
        AssistChip(
          onClick = { onInsert(token) },
          label = { Text(token, style = MaterialTheme.typography.labelSmall) },
        )
      }
    }
  }
}
