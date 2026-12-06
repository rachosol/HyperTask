package com.example.model

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.squareup.moshi.JsonClass
import java.util.UUID

enum class LogicOperator(
  @StringRes val labelRes: Int,
  @StringRes val badgeRes: Int,
) {
  ALL(R.string.logic_all_label, R.string.logic_all_badge),
  ANY(R.string.logic_any_label, R.string.logic_any_badge),
}

enum class RoutineAccent(val key: String) {
  HYPER_BLUE("hyper_blue"),
  ELECTRIC_CYAN("cyan"),
  VIOLET("violet"),
  EMERALD("emerald"),
  AMBER("amber"),
  CORAL("coral"),
}

enum class TriggerGroup(@StringRes val labelRes: Int) {
  ALL(R.string.cat_all),
  CONNECTIVITY(R.string.cat_connectivity),
  AUDIO(R.string.cat_audio),
  DEVICE(R.string.cat_device),
  TIME_LOCATION(R.string.cat_time_location),
  APPS_SYSTEM(R.string.cat_apps_system),
}

enum class ActionGroup(@StringRes val labelRes: Int) {
  ALL(R.string.cat_all),
  CONNECTIVITY(R.string.cat_connectivity),
  DISPLAY(R.string.cat_display),
  SOUND_MEDIA(R.string.cat_sound_media),
  UTILITIES(R.string.cat_utilities),
  SYSTEM(R.string.cat_system),
}

enum class TriggerType(
  @StringRes val titleRes: Int,
  @StringRes val categoryRes: Int,
  @StringRes val descriptionRes: Int,
  val group: TriggerGroup,
) {
  // Time & Location
  TIME_WINDOW(
    titleRes = R.string.trigger_time_title,
    categoryRes = R.string.trigger_time_cat,
    descriptionRes = R.string.trigger_time_desc,
    group = TriggerGroup.TIME_LOCATION,
  ),
  LOCATION_ZONE(
    titleRes = R.string.trigger_location_title,
    categoryRes = R.string.trigger_location_cat,
    descriptionRes = R.string.trigger_location_desc,
    group = TriggerGroup.TIME_LOCATION,
  ),

  // Connectivity
  WIFI_NETWORK(
    titleRes = R.string.trigger_wifi_title,
    categoryRes = R.string.trigger_wifi_cat,
    descriptionRes = R.string.trigger_wifi_desc,
    group = TriggerGroup.CONNECTIVITY,
  ),
  HOTSPOT_STATE(
    titleRes = R.string.trigger_hotspot_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.trigger_hotspot_desc,
    group = TriggerGroup.CONNECTIVITY,
  ),
  MOBILE_DATA(
    titleRes = R.string.trigger_mobile_data_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.trigger_mobile_data_desc,
    group = TriggerGroup.CONNECTIVITY,
  ),
  AIRPLANE_MODE(
    titleRes = R.string.trigger_airplane_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.trigger_airplane_desc,
    group = TriggerGroup.CONNECTIVITY,
  ),
  VPN_STATE(
    titleRes = R.string.trigger_vpn_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.trigger_vpn_desc,
    group = TriggerGroup.CONNECTIVITY,
  ),
  NFC_STATE(
    titleRes = R.string.trigger_nfc_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.trigger_nfc_desc,
    group = TriggerGroup.CONNECTIVITY,
  ),

  // Audio & Media
  BLUETOOTH_DEVICE(
    titleRes = R.string.trigger_bt_title,
    categoryRes = R.string.cat_audio,
    descriptionRes = R.string.trigger_bt_desc,
    group = TriggerGroup.AUDIO,
  ),
  WIRED_HEADSET(
    titleRes = R.string.trigger_headset_title,
    categoryRes = R.string.cat_audio,
    descriptionRes = R.string.trigger_headset_desc,
    group = TriggerGroup.AUDIO,
  ),
  MEDIA_PLAYBACK(
    titleRes = R.string.trigger_media_play_title,
    categoryRes = R.string.cat_audio,
    descriptionRes = R.string.trigger_media_play_desc,
    group = TriggerGroup.AUDIO,
  ),

  // Device & Sensors
  BATTERY_LEVEL(
    titleRes = R.string.trigger_battery_title,
    categoryRes = R.string.trigger_battery_cat,
    descriptionRes = R.string.trigger_battery_desc,
    group = TriggerGroup.DEVICE,
  ),
  CHARGING_STATE(
    titleRes = R.string.trigger_charging_title,
    categoryRes = R.string.trigger_charging_cat,
    descriptionRes = R.string.trigger_charging_desc,
    group = TriggerGroup.DEVICE,
  ),
  SCREEN_STATE(
    titleRes = R.string.trigger_screen_title,
    categoryRes = R.string.cat_device,
    descriptionRes = R.string.trigger_screen_desc,
    group = TriggerGroup.DEVICE,
  ),
  ORIENTATION_STATE(
    titleRes = R.string.trigger_orientation_title,
    categoryRes = R.string.cat_device,
    descriptionRes = R.string.trigger_orientation_desc,
    group = TriggerGroup.DEVICE,
  ),
  BRIGHTNESS_LEVEL(
    titleRes = R.string.trigger_brightness_title,
    categoryRes = R.string.cat_device,
    descriptionRes = R.string.trigger_brightness_desc,
    group = TriggerGroup.DEVICE,
  ),
  DEVICE_STATE(
    titleRes = R.string.trigger_device_state_title,
    categoryRes = R.string.trigger_device_state_cat,
    descriptionRes = R.string.trigger_device_state_desc,
    group = TriggerGroup.DEVICE,
  ),

  // Apps & Notifications
  APP_EVENT(
    titleRes = R.string.trigger_app_event_title,
    categoryRes = R.string.cat_apps_system,
    descriptionRes = R.string.trigger_app_event_desc,
    group = TriggerGroup.APPS_SYSTEM,
  ),
  NOTIFICATION_RECEIVED(
    titleRes = R.string.trigger_notif_recv_title,
    categoryRes = R.string.cat_apps_system,
    descriptionRes = R.string.trigger_notif_recv_desc,
    group = TriggerGroup.APPS_SYSTEM,
  );

  val isContinuousState: Boolean
    get() = this != NOTIFICATION_RECEIVED
}

enum class DeviceStateConditionType(@StringRes val labelRes: Int) {
  POWER_SAVE_ON(R.string.device_state_power_save),
  DND_ON(R.string.device_state_dnd),
  DARK_MODE_ON(R.string.device_state_dark_mode),
  RINGER_SILENT_OR_VIBRATE(R.string.device_state_silent_vibrate),
  SCREEN_INTERACTIVE(R.string.device_state_screen_on),
}

enum class ChargingTargetType(@StringRes val labelRes: Int) {
  ANY_CHARGER(R.string.charging_target_any),
  WIRED(R.string.charging_target_wired),
  WIRELESS(R.string.charging_target_wireless),
  DISCONNECTED(R.string.charging_target_off),
}

enum class MobileDataMode(@StringRes val labelRes: Int) {
  ENABLED(R.string.mobile_data_on),
  DISABLED(R.string.mobile_data_off),
  NETWORK_4G(R.string.mobile_data_4g),
  NETWORK_5G(R.string.mobile_data_5g),
}

enum class ScreenConditionMode(@StringRes val labelRes: Int) {
  ON(R.string.screen_mode_on),
  OFF(R.string.screen_mode_off),
  UNLOCKED(R.string.screen_mode_unlocked),
}

enum class OrientationMode(@StringRes val labelRes: Int) {
  PORTRAIT(R.string.orientation_portrait),
  LANDSCAPE(R.string.orientation_landscape),
}

enum class AppEventMode(@StringRes val labelRes: Int) {
  OPENED(R.string.app_event_opened),
  CLOSED(R.string.app_event_closed),
}

@JsonClass(generateAdapter = true)
data class TriggerBlock(
  val id: String = UUID.randomUUID().toString(),
  val type: TriggerType,
  // TIME_WINDOW
  val startHour: Int = 22,
  val startMinute: Int = 0,
  val endHour: Int = 7,
  val endMinute: Int = 0,
  val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
  // LOCATION_ZONE
  val zoneName: String = "",
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val radiusMeters: Int = 200,
  val triggerOnEnter: Boolean = true,
  // WIFI_NETWORK
  val wifiSsid: String = "",
  val requireWifiConnected: Boolean = true,
  // BLUETOOTH_DEVICE
  val btDeviceName: String = "",
  val btDeviceAddress: String = "",
  val requireBtConnected: Boolean = true,
  // BATTERY_LEVEL
  val batteryThreshold: Int = 25,
  val triggerBelowBattery: Boolean = true,
  // CHARGING_STATE
  val requireCharging: Boolean = true,
  val chargingTarget: ChargingTargetType? = null,
  // DEVICE_STATE
  val deviceStateType: DeviceStateConditionType = DeviceStateConditionType.POWER_SAVE_ON,
  // Generic boolean state (Hotspot, Airplane, VPN, NFC, Wired Headset, Media Playback)
  val requireEnabled: Boolean = true,
  // MOBILE_DATA
  val mobileDataMode: MobileDataMode = MobileDataMode.ENABLED,
  // SCREEN_STATE
  val screenMode: ScreenConditionMode = ScreenConditionMode.UNLOCKED,
  // ORIENTATION_STATE
  val orientationMode: OrientationMode = OrientationMode.LANDSCAPE,
  // BRIGHTNESS_LEVEL
  val brightnessThreshold: Int = 50,
  val triggerBelowBrightness: Boolean = true,
  // APP_EVENT & NOTIFICATION_RECEIVED
  val targetAppPackage: String = "",
  val targetAppLabel: String = "",
  val appEventMode: AppEventMode = AppEventMode.OPENED,
  val notificationKeyword: String = "",
) {
  fun effectiveChargingTarget(): ChargingTargetType =
    chargingTarget
      ?: if (requireCharging) ChargingTargetType.ANY_CHARGER else ChargingTargetType.DISCONNECTED

  fun summary(context: Context): String =
    when (type) {
      TriggerType.TIME_WINDOW -> {
        val start = "%02d:%02d".format(startHour, startMinute)
        val end = "%02d:%02d".format(endHour, endMinute)
        val days =
          if (daysOfWeek.size == 7) context.getString(R.string.summary_all_days)
          else context.resources.getQuantityString(R.plurals.plural_days, daysOfWeek.size, daysOfWeek.size)
        context.getString(R.string.summary_time_window, start, end, days)
      }
      TriggerType.LOCATION_ZONE -> {
        val dir =
          context.getString(
            if (triggerOnEnter) R.string.summary_enter_prefix else R.string.summary_exit_prefix
          )
        val name = zoneName.ifBlank { context.getString(R.string.default_zone_name) }
        if (latitude == 0.0 && longitude == 0.0) {
          context.getString(R.string.summary_location_no_coords, dir, name)
        } else {
          context.getString(R.string.summary_location_coords, dir, name, radiusMeters)
        }
      }
      TriggerType.WIFI_NETWORK -> {
        val verb =
          context.getString(
            if (requireWifiConnected) R.string.summary_wifi_connected
            else R.string.summary_wifi_disconnected
          )
        val net = wifiSsid.ifBlank { context.getString(R.string.summary_wifi_any) }
        context.getString(R.string.format_two_parts_space, verb, net)
      }
      TriggerType.HOTSPOT_STATE ->
        context.getString(
          if (requireEnabled) R.string.summary_hotspot_on else R.string.summary_hotspot_off
        )
      TriggerType.MOBILE_DATA -> context.getString(mobileDataMode.labelRes)
      TriggerType.AIRPLANE_MODE ->
        context.getString(
          if (requireEnabled) R.string.summary_airplane_on else R.string.summary_airplane_off
        )
      TriggerType.VPN_STATE ->
        context.getString(if (requireEnabled) R.string.summary_vpn_on else R.string.summary_vpn_off)
      TriggerType.NFC_STATE ->
        context.getString(if (requireEnabled) R.string.summary_nfc_on else R.string.summary_nfc_off)
      TriggerType.BLUETOOTH_DEVICE -> {
        val verb =
          context.getString(
            if (requireBtConnected) R.string.summary_bt_connected
            else R.string.summary_bt_disconnected
          )
        val dev = btDeviceName.ifBlank { context.getString(R.string.summary_bt_any) }
        context.getString(R.string.format_two_parts_space, verb, dev)
      }
      TriggerType.WIRED_HEADSET ->
        context.getString(
          if (requireEnabled) R.string.summary_headset_on else R.string.summary_headset_off
        )
      TriggerType.MEDIA_PLAYBACK ->
        context.getString(
          if (requireEnabled) R.string.summary_media_playing else R.string.summary_media_paused
        )
      TriggerType.BATTERY_LEVEL -> {
        val comp =
          context.getString(
            if (triggerBelowBattery) R.string.summary_battery_below
            else R.string.summary_battery_above
          )
        context.getString(R.string.summary_battery_format, comp, batteryThreshold)
      }
      TriggerType.CHARGING_STATE -> context.getString(effectiveChargingTarget().labelRes)
      TriggerType.SCREEN_STATE -> context.getString(screenMode.labelRes)
      TriggerType.ORIENTATION_STATE -> context.getString(orientationMode.labelRes)
      TriggerType.BRIGHTNESS_LEVEL -> {
        val comp =
          context.getString(
            if (triggerBelowBrightness) R.string.summary_battery_below
            else R.string.summary_battery_above
          )
        context.getString(R.string.summary_brightness_format, comp, brightnessThreshold)
      }
      TriggerType.DEVICE_STATE -> context.getString(deviceStateType.labelRes)
      TriggerType.APP_EVENT -> {
        val app = targetAppLabel.ifBlank { context.getString(R.string.default_select_app) }
        context.getString(
          if (appEventMode == AppEventMode.OPENED) R.string.summary_app_opened
          else R.string.summary_app_closed,
          app,
        )
      }
      TriggerType.NOTIFICATION_RECEIVED -> {
        val app = targetAppLabel.ifBlank { context.getString(R.string.any_app) }
        if (notificationKeyword.isBlank()) {
          context.getString(R.string.summary_notif_from_app, app)
        } else {
          context.getString(R.string.summary_notif_keyword, app, notificationKeyword)
        }
      }
    }
}

enum class ActionType(
  @StringRes val titleRes: Int,
  @StringRes val categoryRes: Int,
  @StringRes val descriptionRes: Int,
  val group: ActionGroup,
) {
  // Connectivity
  TOGGLE_HOTSPOT(
    titleRes = R.string.action_hotspot_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.action_hotspot_desc,
    group = ActionGroup.CONNECTIVITY,
  ),
  TOGGLE_WIFI(
    titleRes = R.string.action_wifi_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.action_wifi_desc,
    group = ActionGroup.CONNECTIVITY,
  ),
  TOGGLE_BLUETOOTH(
    titleRes = R.string.action_bt_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.action_bt_desc,
    group = ActionGroup.CONNECTIVITY,
  ),
  TOGGLE_AIRPLANE_MODE(
    titleRes = R.string.action_airplane_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.action_airplane_desc,
    group = ActionGroup.CONNECTIVITY,
  ),
  TOGGLE_MOBILE_DATA(
    titleRes = R.string.action_mobile_data_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.action_mobile_data_desc,
    group = ActionGroup.CONNECTIVITY,
  ),
  TOGGLE_GPS(
    titleRes = R.string.action_gps_title,
    categoryRes = R.string.cat_connectivity,
    descriptionRes = R.string.action_gps_desc,
    group = ActionGroup.CONNECTIVITY,
  ),
  OPEN_SYSTEM_PANEL(
    titleRes = R.string.action_panel_title,
    categoryRes = R.string.action_panel_cat,
    descriptionRes = R.string.action_panel_desc,
    group = ActionGroup.CONNECTIVITY,
  ),

  // Display & Appearance
  SET_BRIGHTNESS(
    titleRes = R.string.action_brightness_title,
    categoryRes = R.string.cat_display,
    descriptionRes = R.string.action_brightness_desc,
    group = ActionGroup.DISPLAY,
  ),
  SCREEN_TIMEOUT(
    titleRes = R.string.action_timeout_title,
    categoryRes = R.string.cat_display,
    descriptionRes = R.string.action_timeout_desc,
    group = ActionGroup.DISPLAY,
  ),
  DARK_MODE(
    titleRes = R.string.action_dark_mode_title,
    categoryRes = R.string.cat_display,
    descriptionRes = R.string.action_dark_mode_desc,
    group = ActionGroup.DISPLAY,
  ),
  READING_MODE(
    titleRes = R.string.action_reading_mode_title,
    categoryRes = R.string.cat_display,
    descriptionRes = R.string.action_reading_mode_desc,
    group = ActionGroup.DISPLAY,
  ),
  ROTATION_LOCK(
    titleRes = R.string.action_rotation_title,
    categoryRes = R.string.cat_display,
    descriptionRes = R.string.action_rotation_desc,
    group = ActionGroup.DISPLAY,
  ),

  // Sound & Media
  MEDIA_CONTROL(
    titleRes = R.string.action_media_ctrl_title,
    categoryRes = R.string.cat_sound_media,
    descriptionRes = R.string.action_media_ctrl_desc,
    group = ActionGroup.SOUND_MEDIA,
  ),
  DND_MODE(
    titleRes = R.string.action_dnd_title,
    categoryRes = R.string.cat_sound_media,
    descriptionRes = R.string.action_dnd_desc,
    group = ActionGroup.SOUND_MEDIA,
  ),
  RINGER_MODE(
    titleRes = R.string.action_ringer_title,
    categoryRes = R.string.action_ringer_cat,
    descriptionRes = R.string.action_ringer_desc,
    group = ActionGroup.SOUND_MEDIA,
  ),
  MEDIA_VOLUME(
    titleRes = R.string.action_volume_title,
    categoryRes = R.string.action_volume_cat,
    descriptionRes = R.string.action_volume_desc,
    group = ActionGroup.SOUND_MEDIA,
  ),

  // Utilities
  FLASHLIGHT(
    titleRes = R.string.action_flashlight_title,
    categoryRes = R.string.cat_utilities,
    descriptionRes = R.string.action_flashlight_desc,
    group = ActionGroup.UTILITIES,
  ),
  VIBRATE_PATTERN(
    titleRes = R.string.action_vibrate_title,
    categoryRes = R.string.cat_utilities,
    descriptionRes = R.string.action_vibrate_desc,
    group = ActionGroup.UTILITIES,
  ),
  SPEAK_TEXT(
    titleRes = R.string.action_speak_title,
    categoryRes = R.string.cat_utilities,
    descriptionRes = R.string.action_speak_desc,
    group = ActionGroup.UTILITIES,
  ),
  OPEN_URL(
    titleRes = R.string.action_open_url_title,
    categoryRes = R.string.cat_utilities,
    descriptionRes = R.string.action_open_url_desc,
    group = ActionGroup.UTILITIES,
  ),
  COPY_CLIPBOARD(
    titleRes = R.string.action_clipboard_title,
    categoryRes = R.string.cat_utilities,
    descriptionRes = R.string.action_clipboard_desc,
    group = ActionGroup.UTILITIES,
  ),

  // System & Flow Control
  LAUNCH_APP(
    titleRes = R.string.action_launch_app_title,
    categoryRes = R.string.action_launch_app_cat,
    descriptionRes = R.string.action_launch_app_desc,
    group = ActionGroup.SYSTEM,
  ),
  NOTIFICATION(
    titleRes = R.string.action_notification_title,
    categoryRes = R.string.action_notification_cat,
    descriptionRes = R.string.action_notification_desc,
    group = ActionGroup.SYSTEM,
  ),
  HYPER_MODE_PROFILE(
    titleRes = R.string.action_hyper_profile_title,
    categoryRes = R.string.action_hyper_profile_cat,
    descriptionRes = R.string.action_hyper_profile_desc,
    group = ActionGroup.SYSTEM,
  ),
  DELAY(
    titleRes = R.string.action_delay_title,
    categoryRes = R.string.action_delay_cat,
    descriptionRes = R.string.action_delay_desc,
    group = ActionGroup.SYSTEM,
  ),
  RUN_ROUTINE(
    titleRes = R.string.action_run_routine_title,
    categoryRes = R.string.cat_system,
    descriptionRes = R.string.action_run_routine_desc,
    group = ActionGroup.SYSTEM,
  );

  val supportsAdbSilentMode: Boolean
    get() =
      when (this) {
        TOGGLE_AIRPLANE_MODE,
        TOGGLE_MOBILE_DATA,
        TOGGLE_GPS,
        TOGGLE_HOTSPOT,
        TOGGLE_WIFI,
        TOGGLE_BLUETOOTH,
        SET_BRIGHTNESS,
        SCREEN_TIMEOUT,
        DARK_MODE,
        READING_MODE,
        ROTATION_LOCK -> true
        else -> false
      }
}

enum class RingerTargetMode(@StringRes val labelRes: Int) {
  NORMAL(R.string.ringer_normal),
  VIBRATE(R.string.ringer_vibrate),
  SILENT(R.string.ringer_silent),
}

enum class AudioStreamTarget(@StringRes val labelRes: Int) {
  MUSIC(R.string.stream_music),
  RING(R.string.stream_ring),
  NOTIFICATION(R.string.stream_notification),
  ALARM(R.string.stream_alarm),
}

enum class VibrationPatternType(@StringRes val labelRes: Int) {
  SHORT(R.string.vibrate_short),
  DOUBLE(R.string.vibrate_double),
  HEARTBEAT(R.string.vibrate_heartbeat),
  LONG_ALERT(R.string.vibrate_long),
}

enum class SystemPanelTarget(@StringRes val labelRes: Int) {
  WIFI(R.string.panel_wifi),
  BLUETOOTH(R.string.panel_bluetooth),
  MOBILE_DATA(R.string.panel_mobile_data),
  AIRPLANE(R.string.panel_airplane),
  HOTSPOT(R.string.panel_hotspot),
  NFC(R.string.panel_nfc),
  BATTERY(R.string.panel_battery),
  DISPLAY(R.string.panel_display),
}

enum class HyperProfilePreset(@StringRes val labelRes: Int) {
  NOCHE(R.string.profile_night),
  GAMING(R.string.profile_gaming),
  AHORRO(R.string.profile_saver),
  TRABAJO(R.string.profile_work),
}

enum class ToggleMode(@StringRes val labelRes: Int) {
  ON(R.string.toggle_on),
  OFF(R.string.toggle_off),
  TOGGLE(R.string.toggle_switch),
}

enum class MediaControlAction(@StringRes val labelRes: Int) {
  PLAY_PAUSE(R.string.media_ctrl_play_pause),
  NEXT(R.string.media_ctrl_next),
  PREVIOUS(R.string.media_ctrl_prev),
  STOP(R.string.media_ctrl_stop),
}

enum class DndTargetMode(@StringRes val labelRes: Int) {
  OFF(R.string.dnd_off),
  PRIORITY(R.string.dnd_priority),
  ALARMS_ONLY(R.string.dnd_alarms),
  TOTAL_SILENCE(R.string.dnd_total),
}

enum class RotationTargetMode(@StringRes val labelRes: Int) {
  AUTO(R.string.rotation_auto),
  LOCK_PORTRAIT(R.string.rotation_portrait),
  LOCK_LANDSCAPE(R.string.rotation_landscape),
}

enum class DelayUnit(@StringRes val shortLabelRes: Int) {
  SECONDS(R.string.unit_seconds),
  MINUTES(R.string.unit_minutes),
}

@JsonClass(generateAdapter = true)
data class ActionBlock(
  val id: String = UUID.randomUUID().toString(),
  val type: ActionType,
  // NOTIFICATION
  val notificationTitle: String = "HyperTask",
  val notificationMessage: String = "",
  // RINGER_MODE
  val ringerMode: RingerTargetMode = RingerTargetMode.VIBRATE,
  // MEDIA_VOLUME
  val audioStream: AudioStreamTarget = AudioStreamTarget.MUSIC,
  val volumePercent: Int = 50,
  // FLASHLIGHT (compatible with older JSON via flashlightOn)
  val flashlightOn: Boolean = true,
  val flashlightMode: ToggleMode? = null,
  // VIBRATE_PATTERN
  val vibrationPattern: VibrationPatternType = VibrationPatternType.DOUBLE,
  // LAUNCH_APP
  val targetPackageName: String = "",
  val targetAppLabel: String = "",
  // SPEAK_TEXT
  val speechText: String = "",
  // OPEN_SYSTEM_PANEL
  val systemPanel: SystemPanelTarget = SystemPanelTarget.WIFI,
  // HYPER_MODE_PROFILE
  val hyperProfile: HyperProfilePreset = HyperProfilePreset.NOCHE,
  // DELAY
  val delaySeconds: Int = 2,
  val delayUnit: DelayUnit = DelayUnit.SECONDS,
  // TOGGLE_WIFI / TOGGLE_BLUETOOTH / TOGGLE_HOTSPOT / DARK_MODE / READING_MODE
  val toggleMode: ToggleMode = ToggleMode.ON,
  // SET_BRIGHTNESS
  val brightnessAuto: Boolean = false,
  val brightnessPercent: Int = 60,
  // SCREEN_TIMEOUT (seconds: 15, 30, 60, 120, 300, 600, 1800)
  val screenTimeoutSeconds: Int = 60,
  // ROTATION_LOCK
  val rotationMode: RotationTargetMode = RotationTargetMode.LOCK_PORTRAIT,
  // MEDIA_CONTROL
  val mediaControl: MediaControlAction = MediaControlAction.PLAY_PAUSE,
  // DND_MODE
  val dndMode: DndTargetMode = DndTargetMode.PRIORITY,
  // OPEN_URL
  val urlToOpen: String = "https://",
  // COPY_CLIPBOARD
  val clipboardText: String = "",
  // RUN_ROUTINE
  val targetRoutineId: String = "",
  val targetRoutineName: String = "",
) {
  fun effectiveFlashlightMode(): ToggleMode =
    flashlightMode ?: if (flashlightOn) ToggleMode.ON else ToggleMode.OFF

  fun summary(context: Context): String =
    when (type) {
      ActionType.NOTIFICATION -> {
        val msg = notificationMessage.ifBlank { context.getString(R.string.default_notif_message) }
        context.getString(R.string.summary_action_notification, notificationTitle, msg)
      }
      ActionType.RINGER_MODE ->
        context.getString(R.string.summary_action_ringer, context.getString(ringerMode.labelRes))
      ActionType.MEDIA_VOLUME ->
        context.getString(
          R.string.summary_action_volume,
          context.getString(audioStream.labelRes),
          volumePercent,
        )
      ActionType.FLASHLIGHT ->
        when (effectiveFlashlightMode()) {
          ToggleMode.ON -> context.getString(R.string.summary_action_flash_on)
          ToggleMode.OFF -> context.getString(R.string.summary_action_flash_off)
          ToggleMode.TOGGLE -> context.getString(R.string.summary_action_flash_toggle)
        }
      ActionType.VIBRATE_PATTERN ->
        context.getString(
          R.string.summary_action_vibrate,
          context.getString(vibrationPattern.labelRes),
        )
      ActionType.LAUNCH_APP ->
        if (targetPackageName.isBlank()) context.getString(R.string.summary_action_launch_pick)
        else context.getString(R.string.summary_action_launch_app, targetAppLabel)
      ActionType.SPEAK_TEXT -> {
        val txt = speechText.ifBlank { context.getString(R.string.default_speech_text) }
        context.getString(R.string.summary_action_speak, txt)
      }
      ActionType.OPEN_SYSTEM_PANEL ->
        context.getString(R.string.summary_action_panel, context.getString(systemPanel.labelRes))
      ActionType.HYPER_MODE_PROFILE ->
        context.getString(
          R.string.summary_action_profile,
          context.getString(hyperProfile.labelRes),
        )
      ActionType.DELAY ->
        if (delayUnit == DelayUnit.MINUTES) {
          context.getString(R.string.summary_action_delay_min, delaySeconds)
        } else {
          context.getString(R.string.summary_action_delay, delaySeconds)
        }
      ActionType.TOGGLE_HOTSPOT ->
        context.getString(R.string.summary_action_hotspot, context.getString(toggleMode.labelRes))
      ActionType.TOGGLE_WIFI ->
        context.getString(R.string.summary_action_wifi, context.getString(toggleMode.labelRes))
      ActionType.TOGGLE_BLUETOOTH ->
        context.getString(R.string.summary_action_bt, context.getString(toggleMode.labelRes))
      ActionType.TOGGLE_AIRPLANE_MODE ->
        context.getString(R.string.summary_action_airplane, context.getString(toggleMode.labelRes))
      ActionType.TOGGLE_MOBILE_DATA ->
        context.getString(
          R.string.summary_action_mobile_data,
          context.getString(toggleMode.labelRes),
        )
      ActionType.TOGGLE_GPS ->
        context.getString(R.string.summary_action_gps, context.getString(toggleMode.labelRes))
      ActionType.SET_BRIGHTNESS ->
        if (brightnessAuto) context.getString(R.string.summary_action_brightness_auto)
        else context.getString(R.string.summary_action_brightness, brightnessPercent)
      ActionType.SCREEN_TIMEOUT ->
        if (screenTimeoutSeconds >= 60) {
          context.getString(R.string.summary_action_timeout_min, screenTimeoutSeconds / 60)
        } else {
          context.getString(R.string.summary_action_timeout_sec, screenTimeoutSeconds)
        }
      ActionType.DARK_MODE ->
        context.getString(R.string.summary_action_dark_mode, context.getString(toggleMode.labelRes))
      ActionType.READING_MODE ->
        context.getString(
          R.string.summary_action_reading_mode,
          context.getString(toggleMode.labelRes),
        )
      ActionType.ROTATION_LOCK -> context.getString(rotationMode.labelRes)
      ActionType.MEDIA_CONTROL -> context.getString(mediaControl.labelRes)
      ActionType.DND_MODE ->
        context.getString(R.string.summary_action_dnd, context.getString(dndMode.labelRes))
      ActionType.OPEN_URL ->
        context.getString(
          R.string.summary_action_url,
          urlToOpen.ifBlank { "https://" },
        )
      ActionType.COPY_CLIPBOARD ->
        context.getString(
          R.string.summary_action_clipboard,
          clipboardText.ifBlank { context.getString(R.string.default_clipboard_text) },
        )
      ActionType.RUN_ROUTINE ->
        if (targetRoutineId.isBlank()) context.getString(R.string.summary_action_routine_pick)
        else context.getString(R.string.summary_action_run_routine, targetRoutineName)
    }
}

@JsonClass(generateAdapter = true)
data class Routine(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val description: String = "",
  val accent: RoutineAccent = RoutineAccent.HYPER_BLUE,
  val isEnabled: Boolean = true,
  val logicOperator: LogicOperator = LogicOperator.ALL,
  val triggers: List<TriggerBlock> = emptyList(),
  val actions: List<ActionBlock> = emptyList(),
  val revertOnExit: Boolean = true,
  val exitActions: List<ActionBlock> = emptyList(),
  val lastRunAt: Long? = null,
  val runCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

data class ExecutionLog(
  val id: Long = 0,
  val routineId: String,
  val routineName: String,
  val triggerSource: String,
  val summary: String,
  val success: Boolean,
  val executedAt: Long = System.currentTimeMillis(),
)

data class BluetoothPeer(
  val name: String,
  val address: String,
)

data class InstalledAppInfo(
  val label: String,
  val packageName: String,
)

data class DeviceTelemetry(
  val batteryPercent: Int = 0,
  val isCharging: Boolean = false,
  val isWiredCharging: Boolean = false,
  val isWirelessCharging: Boolean = false,
  val chargingSource: String = "",
  val wifiEnabled: Boolean = false,
  val wifiConnected: Boolean = false,
  val wifiSsid: String = "",
  val isHotspotEnabled: Boolean = false,
  val isMobileDataEnabled: Boolean = false,
  val mobileNetworkGen: String = "", // "", "4G", "5G"
  val isAirplaneMode: Boolean = false,
  val isVpnActive: Boolean = false,
  val isNfcEnabled: Boolean = false,
  val bluetoothEnabled: Boolean = false,
  val pairedBluetoothDevices: List<BluetoothPeer> = emptyList(),
  val connectedBluetoothDevices: List<BluetoothPeer> = emptyList(),
  val isWiredHeadsetConnected: Boolean = false,
  val isMediaPlaying: Boolean = false,
  val latitude: Double? = null,
  val longitude: Double? = null,
  val ringerMode: RingerTargetMode = RingerTargetMode.NORMAL,
  val isDndActive: Boolean = false,
  val isPowerSave: Boolean = false,
  val isDarkMode: Boolean = false,
  val isScreenOn: Boolean = true,
  val isDeviceUnlocked: Boolean = true,
  val isLandscape: Boolean = false,
  val brightnessPercent: Int = 50,
  val foregroundAppPackage: String = "",
  val currentTimeFormatted: String = "--:--",
  val currentDayOfWeek: Int = 1,
  val hasLocationPermission: Boolean = false,
  val hasBackgroundLocationPermission: Boolean = false,
  val hasBluetoothPermission: Boolean = false,
  val hasNotificationPermission: Boolean = false,
  val canWriteSettings: Boolean = false,
  val hasUsageStatsPermission: Boolean = false,
  val hasNotificationListenerPermission: Boolean = false,
  val hasDndPolicyAccess: Boolean = false,
  val hasPhoneStatePermission: Boolean = false,
)

data class RoutineTemplate(
  val id: String,
  val title: String,
  val subtitle: String,
  val accent: RoutineAccent,
  val logicOperator: LogicOperator,
  val triggers: List<TriggerBlock>,
  val actions: List<ActionBlock>,
  val revertOnExit: Boolean = true,
  val exitActions: List<ActionBlock> = emptyList(),
)
