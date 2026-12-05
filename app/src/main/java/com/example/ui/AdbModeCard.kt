package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.AdbPrivilegeManager
import com.example.engine.AdbPrivilegeStatus
import com.example.ui.theme.LocalHyperAccents

@Composable
fun AdbModeCard(
  adbStatus: AdbPrivilegeStatus,
  onCheckPermissions: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val accents = LocalHyperAccents.current
  var guideExpanded by rememberSaveable { mutableStateOf(false) }

  val isActive = adbStatus.isAdbModeActive
  val badgeColor = if (isActive) accents.emerald else accents.amber

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (isActive) 1.5.dp else 1.dp,
        color =
          if (isActive) accents.emerald.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = modifier.fillMaxWidth().testTag("adb_mode_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header row with icon, title, and live green/amber status pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = badgeColor.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(44.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.padding(10.dp),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.adb_card_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = stringResource(R.string.adb_card_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = badgeColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
          modifier = Modifier.testTag("adb_status_badge"),
        ) {
          Text(
            text =
              stringResource(
                if (isActive) R.string.adb_status_active else R.string.adb_status_standard
              ),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      // Live privilege checklist
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PrivilegeStatusItem(
            label = stringResource(R.string.adb_perm_write_secure),
            granted = adbStatus.hasWriteSecureSettings,
          )
          PrivilegeStatusItem(
            label = stringResource(R.string.adb_perm_usage_stats),
            granted = adbStatus.hasPackageUsageStats,
          )
          PrivilegeStatusItem(
            label = stringResource(R.string.adb_perm_dump),
            granted = adbStatus.hasDumpPermission,
          )
          PrivilegeStatusItem(
            label = stringResource(R.string.adb_perm_battery_whitelist),
            granted = adbStatus.isIgnoringBatteryOptimizations,
          )
        }
      }

      // Primary actions: Verify permissions + Copy ADB command
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onCheckPermissions,
          modifier = Modifier.weight(1f).testTag("adb_check_permissions_button"),
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (isActive) accents.emerald else MaterialTheme.colorScheme.primary
            ),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.adb_btn_check),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
          )
        }

        FilledTonalButton(
          onClick = {
            val clipboard =
              context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(
              ClipData.newPlainText("HyperTask ADB", AdbPrivilegeManager.ADB_GRANT_WRITE_SECURE_COMMAND)
            )
            onShowMessage(context.getString(R.string.adb_msg_cmd_copied))
          },
          modifier = Modifier.weight(1f).testTag("adb_copy_command_button"),
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        ) {
          Icon(
            Icons.Rounded.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.adb_btn_copy_cmd),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
          )
        }
      }

      // Secondary action: Download autonomous Windows / macOS scripts from GitHub
      OutlinedButton(
        onClick = {
          val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(AdbPrivilegeManager.GITHUB_ADB_UNLOCKER_URL)).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          runCatching { context.startActivity(intent) }
            .onFailure { onShowMessage(context.getString(R.string.adb_msg_github_error)) }
        },
        modifier = Modifier.fillMaxWidth().testTag("adb_download_scripts_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.adb_btn_download_scripts),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Expandable 3-step HyperOS guide
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { guideExpanded = !guideExpanded }
            .padding(vertical = 4.dp)
            .testTag("adb_guide_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.adb_guide_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector =
            if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = stringResource(R.string.adb_guide_title),
          tint = MaterialTheme.colorScheme.primary,
        )
      }

      AnimatedVisibility(
        visible = guideExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          GuideStepRow(stepNumber = "1", text = stringResource(R.string.adb_guide_step_1))
          GuideStepRow(stepNumber = "2", text = stringResource(R.string.adb_guide_step_2))
          GuideStepRow(stepNumber = "3", text = stringResource(R.string.adb_guide_step_3))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = AdbPrivilegeManager.ADB_GRANT_WRITE_SECURE_COMMAND,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(10.dp),
            )
          }
          GuideStepRow(
            stepNumber = "4",
            text = stringResource(R.string.adb_guide_step_4),
            modifier = Modifier.testTag("adb_guide_step_4"),
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = accents.amber.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, accents.amber.copy(alpha = 0.32f)),
            modifier = Modifier.fillMaxWidth().testTag("adb_disclaimer_card"),
          ) {
            Text(
              text = stringResource(R.string.adb_disclaimer_text),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PrivilegeStatusItem(label: String, granted: Boolean) {
  val accents = LocalHyperAccents.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector =
        if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
      contentDescription = null,
      tint = if (granted) accents.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color =
        if (granted) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
    Text(
      text =
        stringResource(
          if (granted) R.string.adb_perm_granted else R.string.adb_perm_pending
        ),
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Medium,
      color = if (granted) accents.emerald else accents.amber,
    )
  }
}

@Composable
private fun GuideStepRow(stepNumber: String, text: String, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
      modifier = Modifier.size(22.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = stepNumber,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
  }
}
