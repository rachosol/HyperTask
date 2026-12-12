package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Routine
import com.example.model.RoutineTemplate
import com.example.ui.theme.LocalHyperAccents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RoutinesScreen(
  uiState: MainUiState,
  onCreateNewRoutine: () -> Unit,
  onEditRoutine: (Routine) -> Unit,
  onRunRoutineNow: (Routine) -> Unit,
  onToggleRoutine: (Routine) -> Unit,
  onDeleteRoutine: (Routine) -> Unit,
  onInstallTemplate: (RoutineTemplate) -> Unit,
  onCustomizeTemplate: (RoutineTemplate) -> Unit,
  onEvaluateNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accents = LocalHyperAccents.current
  val telemetry = uiState.telemetry
  val activeCount = uiState.routines.count { it.isEnabled }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item(key = "hero_banner") {
        Surface(
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth(),
          shadowElevation = 4.dp,
        ) {
          Box(modifier = Modifier.fillMaxWidth().height(196.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_hyperos_hero),
              contentDescription = stringResource(R.string.hero_banner_cd),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.horizontalGradient(
                      colors =
                        listOf(
                          Color(0xE6091224),
                          Color(0xB80B1830),
                          Color(0x700B1830),
                        )
                    )
                  )
            )
            Column(
              modifier = Modifier.fillMaxSize().padding(20.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = Color.White.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    pluralStringResource(R.plurals.plural_active_routines, activeCount, activeCount),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                  )
                }
                Surface(
                  color =
                    if (uiState.isEngineEnabled) accents.emerald.copy(alpha = 0.9f)
                    else Color.White.copy(alpha = 0.2f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    stringResource(
                      if (uiState.isEngineEnabled) R.string.hero_engine_on
                      else R.string.hero_engine_manual
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                  )
                }
              }

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HomeBrandTitleRow()
                Text(
                  stringResource(R.string.hero_subtitle),
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = onCreateNewRoutine,
                  modifier = Modifier.testTag("hero_create_routine_button"),
                  colors = ButtonDefaults.buttonColors(containerColor = accents.azure),
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.btn_create_routine))
                }
                FilledTonalButton(
                  onClick = onEvaluateNow,
                  modifier = Modifier.testTag("evaluate_now_button"),
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.filledTonalButtonColors(
                      containerColor = Color.White.copy(alpha = 0.18f),
                      contentColor = Color.White,
                    ),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.btn_evaluate_now))
                }
              }
            }
          }
        }
      }

      item(key = "telemetry_strip") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            TelemetryPill(
              icon =
                if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull
                else Icons.Rounded.BatteryStd,
              label = "${telemetry.batteryPercent}%",
              sublabel =
                telemetry.chargingSource.ifBlank { stringResource(R.string.charging_battery) },
              accent = if (telemetry.isCharging) accents.emerald else accents.amber,
            )
          }
          item {
            TelemetryPill(
              icon = Icons.Rounded.Wifi,
              label =
                when {
                  telemetry.wifiSsid.isNotBlank() -> telemetry.wifiSsid
                  telemetry.wifiConnected -> stringResource(R.string.telemetry_wifi_connected)
                  telemetry.wifiEnabled -> stringResource(R.string.telemetry_wifi_active)
                  else -> stringResource(R.string.telemetry_wifi_off)
                },
              sublabel = stringResource(R.string.telemetry_label_network),
              accent =
                if (telemetry.wifiConnected) accents.azure
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          item {
            TelemetryPill(
              icon = Icons.Rounded.Bluetooth,
              label =
                if (telemetry.bluetoothEnabled) {
                  pluralStringResource(
                    R.plurals.plural_bt_paired_short,
                    telemetry.pairedBluetoothDevices.size,
                    telemetry.pairedBluetoothDevices.size,
                  )
                } else {
                  stringResource(R.string.telemetry_bt_off)
                },
              sublabel = stringResource(R.string.telemetry_label_bluetooth),
              accent =
                if (telemetry.bluetoothEnabled) accents.cyan
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          item {
            TelemetryPill(
              icon = Icons.Rounded.AccessTime,
              label = telemetry.currentTimeFormatted,
              sublabel = stringResource(R.string.telemetry_label_clock),
              accent = accents.violet,
            )
          }
        }
      }

      item(key = "templates_section") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(stringResource(R.string.section_templates), style = MaterialTheme.typography.titleMedium)
            }
            Text(
              stringResource(R.string.templates_hint),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(uiState.templates, key = { it.id }) { template ->
              TemplatePresetCard(
                template = template,
                onInstall = { onInstallTemplate(template) },
                onCustomize = { onCustomizeTemplate(template) },
              )
            }
          }
        }
      }

      item(key = "routines_title") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            stringResource(R.string.section_your_routines, uiState.routines.size),
            style = MaterialTheme.typography.titleMedium,
          )
          if (uiState.routines.isNotEmpty()) {
            Text(
              stringResource(R.string.routines_edit_hint),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (uiState.routines.isEmpty()) {
        item(key = "empty_routines") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_blocks),
                contentDescription = stringResource(R.string.empty_illustration_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(18.dp)),
              )
              Text(
                stringResource(R.string.empty_routines_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                stringResource(R.string.empty_routines_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = onCreateNewRoutine,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_open_studio_button"),
                shape = RoundedCornerShape(16.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.btn_open_studio))
              }
            }
          }
        }
      } else {
        items(uiState.routines, key = { it.id }) { routine ->
          AnimatedVisibility(visible = true) {
            RoutineCard(
              routine = routine,
              onClick = { onEditRoutine(routine) },
              onRunNow = { onRunRoutineNow(routine) },
              onToggle = { onToggleRoutine(routine) },
              onDelete = { onDeleteRoutine(routine) },
            )
          }
        }
      }

      item(key = "bottom_space") { Spacer(Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun TelemetryPill(
  icon: ImageVector,
  label: String,
  sublabel: String,
  accent: Color,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(32.dp),
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(6.dp))
      }
      Column {
        Text(
          label,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          sublabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun TemplatePresetCard(
  template: RoutineTemplate,
  onInstall: () -> Unit,
  onCustomize: () -> Unit,
) {
  val accent = template.accent.resolveColor()
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    modifier = Modifier.width(248.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          color = accent.copy(alpha = 0.14f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.size(34.dp),
        ) {
          Icon(
            template.triggers.firstOrNull()?.type?.icon() ?: defaultRoutineIcon(),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.padding(7.dp),
          )
        }
        Text(
          template.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        template.subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
          onClick = onInstall,
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        ) {
          Text(stringResource(R.string.btn_use), maxLines = 1)
        }
        Button(
          onClick = onCustomize,
          modifier = Modifier.weight(1f),
          colors = ButtonDefaults.buttonColors(containerColor = accent),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        ) {
          Text(stringResource(R.string.btn_edit), maxLines = 1)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineCard(
  routine: Routine,
  onClick: () -> Unit,
  onRunNow: () -> Unit,
  onToggle: () -> Unit,
  onDelete: () -> Unit,
) {
  val accent = routine.accent.resolveColor()
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (routine.isEnabled) accent.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("routine_card_${routine.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            color = accent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(44.dp),
          ) {
            Icon(
              routine.triggers.firstOrNull()?.type?.icon() ?: defaultRoutineIcon(),
              contentDescription = null,
              tint = accent,
              modifier = Modifier.padding(10.dp),
            )
          }
          Column {
            Text(
              routine.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val metaText =
              if (routine.lastRunAt != null) {
                val fmt = SimpleDateFormat("HH:mm · dd/MM", Locale.getDefault())
                pluralStringResource(
                  R.plurals.plural_routine_runs,
                  routine.runCount,
                  routine.runCount,
                  fmt.format(Date(routine.lastRunAt)),
                )
              } else {
                val condText =
                  pluralStringResource(
                    R.plurals.plural_conditions_count,
                    routine.triggers.size,
                    routine.triggers.size,
                  )
                val actText =
                  pluralStringResource(
                    R.plurals.plural_actions_count,
                    routine.actions.size,
                    routine.actions.size,
                  )
                stringResource(R.string.format_dot_pair, condText, actText)
              }
            Text(
              metaText,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = routine.isEnabled,
          onCheckedChange = { onToggle() },
          modifier = Modifier.testTag("toggle_routine_${routine.id}"),
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        routine.triggers.forEach { trig ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = trig.type.accentColor().copy(alpha = 0.12f),
          ) {
            Text(
              stringResource(R.string.chip_if_prefix, stringResource(trig.type.titleRes)),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              style = MaterialTheme.typography.labelSmall,
              color = trig.type.accentColor(),
            )
          }
        }
        routine.actions.forEach { act ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = act.type.accentColor().copy(alpha = 0.12f),
          ) {
            Text(
              stringResource(R.string.chip_then_prefix, stringResource(act.type.titleRes)),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              style = MaterialTheme.typography.labelSmall,
              color = act.type.accentColor(),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = onRunNow,
          modifier = Modifier.testTag("run_routine_${routine.id}"),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_run_now))
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_routine_${routine.id}"),
        ) {
          Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.cd_delete_routine),
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun HomeBrandTitleRow(modifier: Modifier = Modifier) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Image(
      painter = painterResource(id = R.drawable.hypertask_icon_fg),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.size(28.dp)
          .clip(CircleShape)
          .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
          .testTag("home_brand_icon"),
    )
    Text(
      text = stringResource(R.string.app_name),
      style = MaterialTheme.typography.headlineLarge,
      color = Color.White,
    )
  }
}

