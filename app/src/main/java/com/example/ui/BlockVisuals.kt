package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.ActionType
import com.example.model.RoutineAccent
import com.example.model.TriggerType
import com.example.ui.theme.LocalHyperAccents

@Composable
fun RoutineAccent.resolveColor(): Color {
  val accents = LocalHyperAccents.current
  return when (this) {
    RoutineAccent.HYPER_BLUE -> accents.azure
    RoutineAccent.ELECTRIC_CYAN -> accents.cyan
    RoutineAccent.VIOLET -> accents.violet
    RoutineAccent.EMERALD -> accents.emerald
    RoutineAccent.AMBER -> accents.amber
    RoutineAccent.CORAL -> accents.coral
  }
}

fun TriggerType.icon(): ImageVector =
  when (this) {
    TriggerType.TIME_WINDOW -> Icons.Rounded.AccessTime
    TriggerType.LOCATION_ZONE -> Icons.Rounded.LocationOn
    TriggerType.WIFI_NETWORK -> Icons.Rounded.Wifi
    TriggerType.HOTSPOT_STATE -> Icons.Rounded.WifiTethering
    TriggerType.MOBILE_DATA -> Icons.Rounded.SignalCellularAlt
    TriggerType.AIRPLANE_MODE -> Icons.Rounded.AirplanemodeActive
    TriggerType.VPN_STATE -> Icons.Rounded.VpnKey
    TriggerType.NFC_STATE -> Icons.Rounded.Nfc
    TriggerType.BLUETOOTH_DEVICE -> Icons.Rounded.Bluetooth
    TriggerType.WIRED_HEADSET -> Icons.Rounded.Headphones
    TriggerType.MEDIA_PLAYBACK -> Icons.Rounded.MusicNote
    TriggerType.BATTERY_LEVEL -> Icons.Rounded.BatteryStd
    TriggerType.CHARGING_STATE -> Icons.Rounded.BatteryChargingFull
    TriggerType.SCREEN_STATE -> Icons.Rounded.Smartphone
    TriggerType.ORIENTATION_STATE -> Icons.Rounded.ScreenRotation
    TriggerType.BRIGHTNESS_LEVEL -> Icons.Rounded.Brightness6
    TriggerType.DEVICE_STATE -> Icons.Rounded.PhoneAndroid
    TriggerType.APP_EVENT -> Icons.Rounded.Apps
    TriggerType.NOTIFICATION_RECEIVED -> Icons.Rounded.NotificationsNone
  }

@Composable
fun TriggerType.accentColor(): Color {
  val accents = LocalHyperAccents.current
  return when (this) {
    TriggerType.TIME_WINDOW -> accents.violet
    TriggerType.LOCATION_ZONE -> accents.emerald
    TriggerType.WIFI_NETWORK -> accents.azure
    TriggerType.HOTSPOT_STATE -> accents.cyan
    TriggerType.MOBILE_DATA -> accents.emerald
    TriggerType.AIRPLANE_MODE -> accents.amber
    TriggerType.VPN_STATE -> accents.violet
    TriggerType.NFC_STATE -> accents.azure
    TriggerType.BLUETOOTH_DEVICE -> accents.cyan
    TriggerType.WIRED_HEADSET -> accents.violet
    TriggerType.MEDIA_PLAYBACK -> accents.coral
    TriggerType.BATTERY_LEVEL -> accents.amber
    TriggerType.CHARGING_STATE -> accents.emerald
    TriggerType.SCREEN_STATE -> accents.azure
    TriggerType.ORIENTATION_STATE -> accents.cyan
    TriggerType.BRIGHTNESS_LEVEL -> accents.amber
    TriggerType.DEVICE_STATE -> accents.azure
    TriggerType.APP_EVENT -> accents.violet
    TriggerType.NOTIFICATION_RECEIVED -> accents.coral
  }
}

fun ActionType.icon(): ImageVector =
  when (this) {
    ActionType.TOGGLE_HOTSPOT -> Icons.Rounded.WifiTethering
    ActionType.TOGGLE_WIFI -> Icons.Rounded.Wifi
    ActionType.TOGGLE_BLUETOOTH -> Icons.Rounded.Bluetooth
    ActionType.TOGGLE_AIRPLANE_MODE -> Icons.Rounded.AirplanemodeActive
    ActionType.TOGGLE_MOBILE_DATA -> Icons.Rounded.SignalCellularAlt
    ActionType.TOGGLE_GPS -> Icons.Rounded.LocationOn
    ActionType.OPEN_SYSTEM_PANEL -> Icons.Rounded.Tune
    ActionType.SET_BRIGHTNESS -> Icons.Rounded.Brightness6
    ActionType.SCREEN_TIMEOUT -> Icons.Rounded.Timer
    ActionType.DARK_MODE -> Icons.Rounded.DarkMode
    ActionType.READING_MODE -> Icons.Rounded.MenuBook
    ActionType.ROTATION_LOCK -> Icons.Rounded.ScreenLockPortrait
    ActionType.MEDIA_CONTROL -> Icons.Rounded.PlayCircle
    ActionType.DND_MODE -> Icons.Rounded.DoNotDisturbOn
    ActionType.RINGER_MODE -> Icons.Rounded.GraphicEq
    ActionType.MEDIA_VOLUME -> Icons.Rounded.VolumeUp
    ActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    ActionType.VIBRATE_PATTERN -> Icons.Rounded.Vibration
    ActionType.SPEAK_TEXT -> Icons.Rounded.RecordVoiceOver
    ActionType.OPEN_URL -> Icons.Rounded.Language
    ActionType.COPY_CLIPBOARD -> Icons.Rounded.ContentCopy
    ActionType.LAUNCH_APP -> Icons.Rounded.Launch
    ActionType.NOTIFICATION -> Icons.Rounded.NotificationsActive
    ActionType.HYPER_MODE_PROFILE -> Icons.Rounded.AutoAwesome
    ActionType.DELAY -> Icons.Rounded.HourglassTop
    ActionType.RUN_ROUTINE -> Icons.Rounded.Bolt
  }

@Composable
fun ActionType.accentColor(): Color {
  val accents = LocalHyperAccents.current
  return when (this) {
    ActionType.TOGGLE_HOTSPOT -> accents.cyan
    ActionType.TOGGLE_WIFI -> accents.azure
    ActionType.TOGGLE_BLUETOOTH -> accents.cyan
    ActionType.TOGGLE_AIRPLANE_MODE -> accents.amber
    ActionType.TOGGLE_MOBILE_DATA -> accents.emerald
    ActionType.TOGGLE_GPS -> accents.emerald
    ActionType.OPEN_SYSTEM_PANEL -> accents.azure
    ActionType.SET_BRIGHTNESS -> accents.amber
    ActionType.SCREEN_TIMEOUT -> accents.amber
    ActionType.DARK_MODE -> accents.violet
    ActionType.READING_MODE -> accents.amber
    ActionType.ROTATION_LOCK -> accents.cyan
    ActionType.MEDIA_CONTROL -> accents.coral
    ActionType.DND_MODE -> accents.violet
    ActionType.RINGER_MODE -> accents.violet
    ActionType.MEDIA_VOLUME -> accents.cyan
    ActionType.FLASHLIGHT -> accents.amber
    ActionType.VIBRATE_PATTERN -> accents.coral
    ActionType.SPEAK_TEXT -> accents.violet
    ActionType.OPEN_URL -> accents.azure
    ActionType.COPY_CLIPBOARD -> accents.emerald
    ActionType.LAUNCH_APP -> accents.emerald
    ActionType.NOTIFICATION -> accents.azure
    ActionType.HYPER_MODE_PROFILE -> accents.azure
    ActionType.DELAY -> accents.amber
    ActionType.RUN_ROUTINE -> accents.emerald
  }
}

fun defaultRoutineIcon(): ImageVector = Icons.Rounded.Bolt
