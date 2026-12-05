package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.AccessibilityHealthState
import com.example.engine.AccessibilityStatusSnapshot
import com.example.ui.theme.LocalHyperAccents

@Composable
fun AccessibilityServiceCard(
  status: AccessibilityStatusSnapshot,
  isRepairing: Boolean,
  onRepairService: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val accents = LocalHyperAccents.current

  val statusColor =
    when (status.health) {
      AccessibilityHealthState.CONNECTED -> accents.emerald
      AccessibilityHealthState.FROZEN -> accents.amber
      AccessibilityHealthState.DISABLED -> accents.coral
    }

  val statusIcon =
    when (status.health) {
      AccessibilityHealthState.CONNECTED -> Icons.Rounded.CheckCircle
      AccessibilityHealthState.FROZEN -> Icons.Rounded.WarningAmber
      AccessibilityHealthState.DISABLED -> Icons.Rounded.Cancel
    }

  val statusLabelRes =
    when (status.health) {
      AccessibilityHealthState.CONNECTED -> R.string.a11y_status_connected
      AccessibilityHealthState.FROZEN -> R.string.a11y_status_frozen
      AccessibilityHealthState.DISABLED -> R.string.a11y_status_disabled
    }

  val statusDescRes =
    when (status.health) {
      AccessibilityHealthState.CONNECTED -> R.string.a11y_desc_connected
      AccessibilityHealthState.FROZEN -> R.string.a11y_desc_frozen
      AccessibilityHealthState.DISABLED -> R.string.a11y_desc_disabled
    }

  val openAccessibilitySettings: () -> Unit = {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
      .onFailure { onShowMessage(context.getString(R.string.a11y_msg_settings_error)) }
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (status.health == AccessibilityHealthState.FROZEN) 1.5.dp else 1.dp,
        color = statusColor.copy(alpha = 0.48f),
      ),
    modifier = modifier.fillMaxWidth().testTag("accessibility_service_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header: Icon + Title + Subtitle
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = statusColor.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(44.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccessibilityNew,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.padding(10.dp),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.a11y_card_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = stringResource(R.string.a11y_card_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Live process state panel (Green / Amber / Red)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = statusColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("a11y_status_badge"),
          ) {
            Icon(
              imageVector = statusIcon,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(statusLabelRes),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = statusColor,
            )
          }
          Text(
            text = stringResource(statusDescRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Action 1: Repair / Restart service (uses WRITE_SECURE_SETTINGS or falls back to Settings)
      Button(
        onClick = {
          if (status.hasWriteSecureSettings) {
            onRepairService()
          } else {
            onShowMessage(context.getString(R.string.a11y_msg_open_settings_no_adb))
            openAccessibilitySettings()
          }
        },
        enabled = !isRepairing,
        modifier =
          Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("a11y_repair_service_button"),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              when (status.health) {
                AccessibilityHealthState.FROZEN -> accents.amber
                AccessibilityHealthState.CONNECTED -> accents.emerald
                AccessibilityHealthState.DISABLED -> MaterialTheme.colorScheme.primary
              },
            contentColor =
              if (status.health == AccessibilityHealthState.FROZEN) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.onPrimary
              },
          ),
      ) {
        if (isRepairing) {
          CircularProgressIndicator(
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(Modifier.width(8.dp))
        Text(
          text =
            stringResource(
              if (isRepairing) R.string.a11y_btn_repairing else R.string.a11y_btn_repair
            ),
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Action 2: Direct shortcut to Android Accessibility Settings
      OutlinedButton(
        onClick = openAccessibilitySettings,
        modifier =
          Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("a11y_open_settings_button"),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.a11y_btn_open_settings),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
