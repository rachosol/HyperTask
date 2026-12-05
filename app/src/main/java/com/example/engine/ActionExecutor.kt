package com.example.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.UiModeManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import android.view.Surface
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.AudioStreamTarget
import com.example.model.DelayUnit
import com.example.model.DndTargetMode
import com.example.model.HyperProfilePreset
import com.example.model.MediaControlAction
import com.example.model.RingerTargetMode
import com.example.model.RotationTargetMode
import com.example.model.Routine
import com.example.model.SystemPanelTarget
import com.example.model.ToggleMode
import com.example.model.VibrationPatternType
import com.rachosol.hypertask.service.HotspotAutomationBridge
import com.rachosol.hypertask.service.HotspotAutomationOutcome
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class ExecutionReport(
  val success: Boolean,
  val summary: String,
)

class ActionExecutor(
  private val context: Context,
  private val telemetryMonitor: DeviceTelemetryMonitor? = null,
  private val adbPrivilegeManager: AdbPrivilegeManager = AdbPrivilegeManager(context),
) {

  @Volatile private var tts: TextToSpeech? = null
  @Volatile private var ttsReady: Boolean = false
  @Volatile private var isTorchCurrentlyOn: Boolean = false

  init {
    tts =
      TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val targetLocale = Locale.getDefault()
          val res = tts?.setLanguage(targetLocale)
          if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.ENGLISH)
          }
          ttsReady = true
        }
      }
    runCatching {
      val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
      cm?.registerTorchCallback(
        object : CameraManager.TorchCallback() {
          override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            isTorchCurrentlyOn = enabled
          }
        },
        null,
      )
    }
  }

  fun refreshTtsLocale() {
    if (!ttsReady) return
    val targetLocale = Locale.getDefault()
    val res = tts?.setLanguage(targetLocale)
    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
      tts?.setLanguage(Locale.ENGLISH)
    }
  }

  fun resolveVariables(template: String): String {
    if (!template.contains("{")) return template
    val telemetry = telemetryMonitor?.readTelemetrySnapshot()
    val timeStr =
      telemetry?.currentTimeFormatted
        ?: SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
    val batteryStr = "${telemetry?.batteryPercent ?: 0}%"
    val wifiStr =
      telemetry?.wifiSsid?.ifBlank {
        context.getString(
          if (telemetry.wifiConnected) R.string.telemetry_wifi_connected
          else R.string.telemetry_wifi_off
        )
      } ?: ""

    return template
      .replace("{hora}", timeStr, ignoreCase = true)
      .replace("{time}", timeStr, ignoreCase = true)
      .replace("{bateria}", batteryStr, ignoreCase = true)
      .replace("{battery}", batteryStr, ignoreCase = true)
      .replace("{wifi}", wifiStr, ignoreCase = true)
      .replace("{fecha}", dateStr, ignoreCase = true)
      .replace("{date}", dateStr, ignoreCase = true)
  }

  fun captureDeviceSnapshot(): RoutineStateSnapshot {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val ringerMode =
      when (am?.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> RingerTargetMode.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> RingerTargetMode.VIBRATE
        else -> RingerTargetMode.NORMAL
      }

    val streamVolumes = mutableMapOf<AudioStreamTarget, Int>()
    if (am != null) {
      val streamMap =
        listOf(
          AudioStreamTarget.MUSIC to AudioManager.STREAM_MUSIC,
          AudioStreamTarget.RING to AudioManager.STREAM_RING,
          AudioStreamTarget.NOTIFICATION to AudioManager.STREAM_NOTIFICATION,
          AudioStreamTarget.ALARM to AudioManager.STREAM_ALARM,
        )
      for ((target, streamId) in streamMap) {
        runCatching {
          val maxVol = am.getStreamMaxVolume(streamId)
          if (maxVol > 0) {
            val currentVol = am.getStreamVolume(streamId)
            streamVolumes[target] = ((currentVol.toFloat() / maxVol) * 100f).roundToInt().coerceIn(0, 100)
          }
        }
      }
    }

    val cr = context.contentResolver
    val brightnessAuto =
      runCatching {
          Settings.System.getInt(
            cr,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
          ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }
        .getOrDefault(true)
    val brightnessPercent =
      runCatching {
          val raw = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
          ((raw / 255f) * 100f).roundToInt().coerceIn(5, 100)
        }
        .getOrDefault(50)

    val screenTimeoutSeconds =
      runCatching {
          val ms = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60_000)
          (ms / 1000).coerceIn(15, 1800)
        }
        .getOrDefault(60)

    val rotationMode =
      runCatching {
          val accelOn = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
          if (accelOn) {
            RotationTargetMode.AUTO
          } else {
            val userRot = Settings.System.getInt(cr, Settings.System.USER_ROTATION, Surface.ROTATION_0)
            if (userRot == Surface.ROTATION_90 || userRot == Surface.ROTATION_270) {
              RotationTargetMode.LOCK_LANDSCAPE
            } else {
              RotationTargetMode.LOCK_PORTRAIT
            }
          }
        }
        .getOrDefault(RotationTargetMode.AUTO)

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val dndMode =
      runCatching {
          when (nm?.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> DndTargetMode.PRIORITY
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> DndTargetMode.ALARMS_ONLY
            NotificationManager.INTERRUPTION_FILTER_NONE -> DndTargetMode.TOTAL_SILENCE
            else -> DndTargetMode.OFF
          }
        }
        .getOrDefault(DndTargetMode.OFF)

    return RoutineStateSnapshot(
      ringerMode = ringerMode,
      streamVolumesPercent = streamVolumes,
      brightnessAuto = brightnessAuto,
      brightnessPercent = brightnessPercent,
      screenTimeoutSeconds = screenTimeoutSeconds,
      rotationMode = rotationMode,
      dndMode = dndMode,
    )
  }

  suspend fun executeRoutine(
    routine: Routine,
    allowUiIntents: Boolean = true,
    onStepRunning: ((actionId: String?) -> Unit)? = null,
    routineLookup: (suspend (String) -> Routine?)? = null,
    depth: Int = 0,
    visitedIds: Set<String> = emptySet(),
  ): ExecutionReport =
    executeActionList(
      routineId = routine.id,
      actions = routine.actions,
      allowUiIntents = allowUiIntents,
      onStepRunning = onStepRunning,
      routineLookup = routineLookup,
      depth = depth,
      visitedIds = visitedIds,
    )

  suspend fun executeActionList(
    routineId: String,
    actions: List<ActionBlock>,
    allowUiIntents: Boolean = true,
    onStepRunning: ((actionId: String?) -> Unit)? = null,
    routineLookup: (suspend (String) -> Routine?)? = null,
    depth: Int = 0,
    visitedIds: Set<String> = emptySet(),
  ): ExecutionReport {
    if (actions.isEmpty()) {
      return ExecutionReport(false, context.getString(R.string.exec_no_actions))
    }
    val completedSteps = mutableListOf<String>()
    val nextVisited = visitedIds + routineId

    for (action in actions) {
      onStepRunning?.invoke(action.id)
      val stepMsg =
        executeSingleAction(
          action = action,
          allowUiIntents = allowUiIntents,
          routineLookup = routineLookup,
          depth = depth,
          visitedIds = nextVisited,
        )
      completedSteps.add(stepMsg)
    }
    onStepRunning?.invoke(null)

    return ExecutionReport(
      success = true,
      summary = completedSteps.joinToString(" · "),
    )
  }

  private suspend fun executeSingleAction(
    action: ActionBlock,
    allowUiIntents: Boolean,
    routineLookup: (suspend (String) -> Routine?)?,
    depth: Int,
    visitedIds: Set<String>,
  ): String {
    return when (action.type) {
      ActionType.NOTIFICATION -> {
        val rawMsg =
          action.notificationMessage.ifBlank { context.getString(R.string.default_notif_message) }
        postAlertNotification(resolveVariables(action.notificationTitle), resolveVariables(rawMsg))
      }
      ActionType.RINGER_MODE -> applyRingerMode(action.ringerMode)
      ActionType.MEDIA_VOLUME -> applyVolume(action.audioStream, action.volumePercent)
      ActionType.FLASHLIGHT -> applyFlashlight(action.effectiveFlashlightMode())
      ActionType.VIBRATE_PATTERN -> applyVibration(action.vibrationPattern)
      ActionType.LAUNCH_APP -> {
        val appLabel =
          action.targetAppLabel.ifBlank { context.getString(R.string.default_select_app) }
        if (!allowUiIntents) {
          context.getString(R.string.exec_app_bg_skipped, appLabel)
        } else {
          launchTargetApp(action.targetPackageName, appLabel)
        }
      }
      ActionType.SPEAK_TEXT -> {
        val rawSpeech =
          action.speechText.ifBlank { context.getString(R.string.default_speech_text) }
        speakOut(resolveVariables(rawSpeech))
      }
      ActionType.OPEN_SYSTEM_PANEL -> {
        val panelLabel = context.getString(action.systemPanel.labelRes)
        if (!allowUiIntents) {
          context.getString(R.string.exec_panel_bg_skipped, panelLabel)
        } else {
          openSystemPanel(action.systemPanel, panelLabel)
        }
      }
      ActionType.HYPER_MODE_PROFILE -> applyHyperProfile(action.hyperProfile)
      ActionType.DELAY -> {
        val amount = action.delaySeconds.coerceIn(1, 59)
        val totalMs =
          if (action.delayUnit == DelayUnit.MINUTES) {
            (amount.coerceIn(1, 30) * 60_000L)
          } else {
            amount * 1000L
          }
        delay(totalMs)
        if (action.delayUnit == DelayUnit.MINUTES) {
          context.getString(R.string.exec_delay_min, amount.coerceIn(1, 30))
        } else {
          context.getString(R.string.exec_delay, amount)
        }
      }
      ActionType.TOGGLE_HOTSPOT -> applyHotspotAction(action.toggleMode, allowUiIntents)
      ActionType.TOGGLE_WIFI -> applyWifiAction(action.toggleMode, allowUiIntents)
      ActionType.TOGGLE_BLUETOOTH -> applyBluetoothAction(action.toggleMode, allowUiIntents)
      ActionType.TOGGLE_AIRPLANE_MODE -> applyAirplaneModeAction(action.toggleMode, allowUiIntents)
      ActionType.TOGGLE_MOBILE_DATA -> applyMobileDataAction(action.toggleMode, allowUiIntents)
      ActionType.TOGGLE_GPS -> applyGpsAction(action.toggleMode, allowUiIntents)
      ActionType.SET_BRIGHTNESS ->
        applyBrightness(action.brightnessAuto, action.brightnessPercent, allowUiIntents)
      ActionType.SCREEN_TIMEOUT ->
        applyScreenTimeout(action.screenTimeoutSeconds, allowUiIntents)
      ActionType.DARK_MODE -> applyDarkModeAction(action.toggleMode, allowUiIntents)
      ActionType.READING_MODE -> applyReadingModeAction(action.toggleMode, allowUiIntents)
      ActionType.ROTATION_LOCK -> applyRotationLock(action.rotationMode, allowUiIntents)
      ActionType.MEDIA_CONTROL -> applyMediaControl(action.mediaControl)
      ActionType.DND_MODE -> applyDndMode(action.dndMode)
      ActionType.OPEN_URL -> {
        if (!allowUiIntents) {
          context.getString(R.string.exec_url_bg_skipped)
        } else {
          openUrl(action.urlToOpen)
        }
      }
      ActionType.COPY_CLIPBOARD -> {
        val raw = action.clipboardText.ifBlank { context.getString(R.string.default_clipboard_text) }
        copyToClipboard(resolveVariables(raw))
      }
      ActionType.RUN_ROUTINE -> {
        val targetId = action.targetRoutineId
        if (targetId.isBlank() || routineLookup == null) {
          context.getString(R.string.exec_routine_none)
        } else if (depth >= 3 || visitedIds.contains(targetId)) {
          context.getString(R.string.exec_routine_loop)
        } else {
          val subRoutine = routineLookup(targetId)
          if (subRoutine == null) {
            context.getString(R.string.exec_routine_not_found, action.targetRoutineName)
          } else {
            val subReport =
              executeRoutine(
                routine = subRoutine,
                allowUiIntents = allowUiIntents,
                routineLookup = routineLookup,
                depth = depth + 1,
                visitedIds = visitedIds,
              )
            context.getString(R.string.exec_routine_chained, subRoutine.name, subReport.summary)
          }
        }
      }
    }
  }

  private fun hasAdbSecurePermission(): Boolean = adbPrivilegeManager.hasWriteSecureSettings()

  private fun canModifySystemDisplaySettings(): Boolean =
    runCatching { Settings.System.canWrite(context) }.getOrDefault(false) ||
      hasAdbSecurePermission()

  private suspend fun applyAirplaneModeAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val cr = context.contentResolver
              val currentOn = Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
              val targetOn =
                when (mode) {
                  ToggleMode.ON -> true
                  ToggleMode.OFF -> false
                  ToggleMode.TOGGLE -> !currentOn
                }
              val wrote =
                Settings.Global.putInt(cr, Settings.Global.AIRPLANE_MODE_ON, if (targetOn) 1 else 0)
              if (wrote) {
                runCatching {
                  context.sendBroadcast(
                    Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).apply {
                      putExtra("state", targetOn)
                    }
                  )
                }
                context.getString(
                  R.string.exec_airplane_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.panel_airplane),
        )
      }
      val intent =
        Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_airplane_panel, context.getString(mode.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  private suspend fun applyMobileDataAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val cr = context.contentResolver
              val currentOn = Settings.Global.getInt(cr, "mobile_data", 1) == 1
              val targetOn =
                when (mode) {
                  ToggleMode.ON -> true
                  ToggleMode.OFF -> false
                  ToggleMode.TOGGLE -> !currentOn
                }
              val wrote = Settings.Global.putInt(cr, "mobile_data", if (targetOn) 1 else 0)
              // Keep dual-SIM slots aligned when HyperOS stores per-slot keys
              runCatching { Settings.Global.putInt(cr, "mobile_data1", if (targetOn) 1 else 0) }
              if (wrote) {
                context.getString(
                  R.string.exec_mobile_data_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.panel_mobile_data),
        )
      }
      val intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
          Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_mobile_data_panel, context.getString(mode.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  @Suppress("DEPRECATION")
  private suspend fun applyGpsAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val cr = context.contentResolver
              val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
              val currentOn =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && lm != null) {
                  lm.isLocationEnabled
                } else {
                  Settings.Secure.getInt(
                    cr,
                    Settings.Secure.LOCATION_MODE,
                    Settings.Secure.LOCATION_MODE_OFF,
                  ) != Settings.Secure.LOCATION_MODE_OFF
                }
              val targetOn =
                when (mode) {
                  ToggleMode.ON -> true
                  ToggleMode.OFF -> false
                  ToggleMode.TOGGLE -> !currentOn
                }
              val targetMode =
                if (targetOn) Settings.Secure.LOCATION_MODE_HIGH_ACCURACY
                else Settings.Secure.LOCATION_MODE_OFF
              val wrote = Settings.Secure.putInt(cr, Settings.Secure.LOCATION_MODE, targetMode)
              if (wrote) {
                context.getString(
                  R.string.exec_gps_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.action_gps_title),
        )
      }
      val intent =
        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_gps_panel, context.getString(mode.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  private suspend fun applyHotspotAction(mode: ToggleMode, allowUiIntents: Boolean): String {
    val adbReady = hasAdbSecurePermission()
    if (adbReady) {
      val directResult =
        withContext(Dispatchers.Main) {
          runCatching {
              val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
              val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
              val isCurrentlyOn =
                telemetryMonitor?.readTelemetrySnapshot()?.isHotspotEnabled == true
              val targetOn =
                when (mode) {
                  ToggleMode.ON -> true
                  ToggleMode.OFF -> false
                  ToggleMode.TOGGLE -> !isCurrentlyOn
                }
              var invoked = false
              if (cm != null && !targetOn) {
                runCatching {
                  val stopMethod =
                    cm.javaClass.getDeclaredMethod("stopTethering", Int::class.javaPrimitiveType)
                  stopMethod.isAccessible = true
                  stopMethod.invoke(cm, 0) // TETHERING_WIFI = 0
                  invoked = true
                }
              }
              if (!invoked && wm != null) {
                runCatching {
                  val apMethod =
                    wm.javaClass.getDeclaredMethod(
                      "setWifiApEnabled",
                      Class.forName("android.net.wifi.WifiConfiguration"),
                      Boolean::class.javaPrimitiveType,
                    )
                  apMethod.isAccessible = true
                  val ok = (apMethod.invoke(wm, null, targetOn) as? Boolean) == true
                  if (ok) invoked = true
                }
              }
              if (invoked) {
                context.getString(
                  R.string.exec_hotspot_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        }
      if (directResult != null) return directResult

      // Silently ensure our native AccessibilityService is enabled via WRITE_SECURE_SETTINGS
      val wasConnected = HotspotAutomationBridge.isServiceConnected
      val enabledByAdb = adbPrivilegeManager.ensureAccessibilityServiceEnabled()
      if (enabledByAdb && !wasConnected) {
        delay(220L)
      }
    }

    val canUseAccessibility =
      adbReady ||
        adbPrivilegeManager.isAccessibilityServiceEnabled() ||
        HotspotAutomationBridge.isServiceConnected

    if (!allowUiIntents && !canUseAccessibility) {
      return context.getString(
        R.string.exec_panel_bg_skipped,
        context.getString(R.string.panel_hotspot),
      )
    }

    val pendingOutcome =
      if (canUseAccessibility) HotspotAutomationBridge.beginRequest(mode) else null

    val opened =
      withContext(Dispatchers.Main) {
        val hyperOsTetherIntent =
          Intent().apply {
            component =
              ComponentName(
                "com.android.settings",
                "com.android.settings.Settings\$TetherSettingsActivity",
              )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
          }
        val legacyTetherIntent =
          Intent().apply {
            component = ComponentName("com.android.settings", "com.android.settings.TetherSettings")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
          }
        val fallbackIntent =
          Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        runCatching { context.startActivity(hyperOsTetherIntent); true }.getOrDefault(false) ||
          runCatching { context.startActivity(legacyTetherIntent); true }.getOrDefault(false) ||
          runCatching { context.startActivity(fallbackIntent); true }.getOrDefault(false)
      }

    if (!opened) {
      HotspotAutomationBridge.cancelPending()
      return context.getString(R.string.exec_panel_unsupported)
    }

    if (pendingOutcome != null) {
      val outcome = withTimeoutOrNull(4_500L) { pendingOutcome.await() }
      if (outcome == null) {
        HotspotAutomationBridge.cancelPending()
      } else {
        when (outcome) {
          HotspotAutomationOutcome.CHANGED_ON,
          HotspotAutomationOutcome.ALREADY_ON ->
            return context.getString(
              R.string.exec_hotspot_adb_set,
              context.getString(R.string.toggle_on),
            )
          HotspotAutomationOutcome.CHANGED_OFF,
          HotspotAutomationOutcome.ALREADY_OFF ->
            return context.getString(
              R.string.exec_hotspot_adb_set,
              context.getString(R.string.toggle_off),
            )
          HotspotAutomationOutcome.TIMEOUT,
          HotspotAutomationOutcome.FAILED -> Unit
        }
      }
    }

    return context.getString(R.string.exec_hotspot_panel, context.getString(mode.labelRes))
  }

  private suspend fun applyWifiAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      val currentOn = wm?.isWifiEnabled == true
      val targetOn =
        when (mode) {
          ToggleMode.ON -> true
          ToggleMode.OFF -> false
          ToggleMode.TOGGLE -> !currentOn
        }

      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && wm != null) {
        @Suppress("DEPRECATION") wm.isWifiEnabled = targetOn
        return@withContext context.getString(
          R.string.exec_wifi_set,
          context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
        )
      }

      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val wrote =
                Settings.Global.putInt(
                  context.contentResolver,
                  Settings.Global.WIFI_ON,
                  if (targetOn) 1 else 0,
                )
              @Suppress("DEPRECATION")
              val toggledDirect = runCatching { wm?.setWifiEnabled(targetOn) == true }.getOrDefault(false)
              if (toggledDirect || wrote) {
                context.getString(
                  R.string.exec_wifi_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.panel_wifi),
        )
      }
      val intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          Intent(Settings.Panel.ACTION_WIFI)
        } else {
          Intent(Settings.ACTION_WIFI_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_wifi_panel, context.getString(mode.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  @SuppressLint("MissingPermission")
  private suspend fun applyBluetoothAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
      val adapter = btManager?.adapter
      val currentOn = adapter?.isEnabled == true
      val targetOn =
        when (mode) {
          ToggleMode.ON -> true
          ToggleMode.OFF -> false
          ToggleMode.TOGGLE -> !currentOn
        }
      val hasBtPerm =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
          ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && adapter != null && hasBtPerm) {
        @Suppress("DEPRECATION")
        val ok = runCatching { if (targetOn) adapter.enable() else adapter.disable() }.getOrDefault(false)
        if (ok) {
          return@withContext context.getString(
            R.string.exec_bt_set,
            context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
          )
        }
      }

      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val wrote =
                Settings.Global.putInt(
                  context.contentResolver,
                  Settings.Global.BLUETOOTH_ON,
                  if (targetOn) 1 else 0,
                )
              @Suppress("DEPRECATION")
              val toggledDirect =
                if (adapter != null && hasBtPerm) {
                  runCatching { if (targetOn) adapter.enable() else adapter.disable() }.getOrDefault(false)
                } else {
                  false
                }
              if (toggledDirect || wrote) {
                context.getString(
                  R.string.exec_bt_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.panel_bluetooth),
        )
      }
      val intent =
        if (mode == ToggleMode.ON && adapter != null && !adapter.isEnabled) {
          Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
        } else {
          Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_bt_panel, context.getString(mode.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  private suspend fun applyBrightness(
    auto: Boolean,
    percent: Int,
    allowUiIntents: Boolean,
  ): String =
    withContext(Dispatchers.Main) {
      if (!canModifySystemDisplaySettings()) {
        if (allowUiIntents) {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
            )
          }
        }
        return@withContext context.getString(R.string.exec_write_settings_missing)
      }
      return@withContext runCatching {
          val cr = context.contentResolver
          if (auto) {
            Settings.System.putInt(
              cr,
              Settings.System.SCREEN_BRIGHTNESS_MODE,
              Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
            )
            context.getString(R.string.exec_brightness_auto)
          } else {
            Settings.System.putInt(
              cr,
              Settings.System.SCREEN_BRIGHTNESS_MODE,
              Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            val clamped = percent.coerceIn(5, 100)
            val value = ((clamped / 100f) * 255f).roundToInt().coerceIn(10, 255)
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, value)
            context.getString(R.string.exec_brightness_set, clamped)
          }
        }
        .getOrElse { context.getString(R.string.exec_write_settings_missing) }
    }

  private suspend fun applyScreenTimeout(seconds: Int, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      if (!canModifySystemDisplaySettings()) {
        if (allowUiIntents) {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
            )
          }
        }
        return@withContext context.getString(R.string.exec_write_settings_missing)
      }
      val clamped = seconds.coerceIn(15, 1800)
      return@withContext runCatching {
          Settings.System.putInt(
            context.contentResolver,
            Settings.System.SCREEN_OFF_TIMEOUT,
            clamped * 1000,
          )
          if (clamped >= 60) {
            context.getString(R.string.exec_timeout_min, clamped / 60)
          } else {
            context.getString(R.string.exec_timeout_sec, clamped)
          }
        }
        .getOrElse { context.getString(R.string.exec_write_settings_missing) }
    }

  private suspend fun applyDarkModeAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val cr = context.contentResolver
              val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
              val currentNight =
                uiModeManager?.nightMode == UiModeManager.MODE_NIGHT_YES ||
                  Settings.Secure.getInt(cr, "ui_night_mode", 1) == 2
              val targetOn =
                when (mode) {
                  ToggleMode.ON -> true
                  ToggleMode.OFF -> false
                  ToggleMode.TOGGLE -> !currentNight
                }
              val wrote =
                Settings.Secure.putInt(
                  cr,
                  "ui_night_mode",
                  if (targetOn) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO,
                )
              runCatching {
                uiModeManager?.nightMode =
                  if (targetOn) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
              }
              if (wrote) {
                context.getString(
                  R.string.exec_dark_mode_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.action_dark_mode_title),
        )
      }
      val intent =
        Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_dark_mode_panel, context.getString(mode.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  private suspend fun applyReadingModeAction(mode: ToggleMode, allowUiIntents: Boolean): String =
    withContext(Dispatchers.Main) {
      if (hasAdbSecurePermission()) {
        val silentResult =
          runCatching {
              val cr = context.contentResolver
              val currentOn = Settings.Secure.getInt(cr, "night_display_activated", 0) == 1
              val targetOn =
                when (mode) {
                  ToggleMode.ON -> true
                  ToggleMode.OFF -> false
                  ToggleMode.TOGGLE -> !currentOn
                }
              val wroteNight =
                Settings.Secure.putInt(cr, "night_display_activated", if (targetOn) 1 else 0)
              // HyperOS / MIUI native paper-mode key when accessible
              runCatching {
                Settings.System.putInt(cr, "screen_paper_mode_enabled", if (targetOn) 1 else 0)
              }
              if (wroteNight) {
                context.getString(
                  R.string.exec_reading_mode_adb_set,
                  context.getString(if (targetOn) R.string.toggle_on else R.string.toggle_off),
                )
              } else {
                null
              }
            }
            .getOrNull()
        if (silentResult != null) return@withContext silentResult
      }

      if (!allowUiIntents) {
        return@withContext context.getString(
          R.string.exec_panel_bg_skipped,
          context.getString(R.string.action_reading_mode_title),
        )
      }
      val nightDisplay =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          Intent(Settings.ACTION_NIGHT_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        } else {
          Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        }
      val fallback =
        Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      val opened =
        runCatching { context.startActivity(nightDisplay); true }.getOrDefault(false) ||
          runCatching { context.startActivity(fallback); true }.getOrDefault(false)
      if (opened) {
        context.getString(R.string.exec_reading_mode_panel)
      } else {
        context.getString(R.string.exec_panel_unsupported)
      }
    }

  private suspend fun applyRotationLock(
    target: RotationTargetMode,
    allowUiIntents: Boolean,
  ): String =
    withContext(Dispatchers.Main) {
      if (!canModifySystemDisplaySettings()) {
        if (allowUiIntents) {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
            )
          }
        }
        return@withContext context.getString(R.string.exec_write_settings_missing)
      }
      return@withContext runCatching {
          val cr = context.contentResolver
          when (target) {
            RotationTargetMode.AUTO -> {
              Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1)
            }
            RotationTargetMode.LOCK_PORTRAIT -> {
              Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
              Settings.System.putInt(cr, Settings.System.USER_ROTATION, Surface.ROTATION_0)
            }
            RotationTargetMode.LOCK_LANDSCAPE -> {
              Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
              Settings.System.putInt(cr, Settings.System.USER_ROTATION, Surface.ROTATION_90)
            }
          }
          context.getString(R.string.exec_rotation_set, context.getString(target.labelRes))
        }
        .getOrElse { context.getString(R.string.exec_write_settings_missing) }
    }

  private fun applyMediaControl(control: MediaControlAction): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
      ?: return context.getString(R.string.exec_media_error)
    val keyCode =
      when (control) {
        MediaControlAction.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        MediaControlAction.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
        MediaControlAction.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        MediaControlAction.STOP -> KeyEvent.KEYCODE_MEDIA_STOP
      }
    return runCatching {
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        context.getString(R.string.exec_media_done, context.getString(control.labelRes))
      }
      .getOrElse { context.getString(R.string.exec_media_error) }
  }

  private fun applyDndMode(target: DndTargetMode): String {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      ?: return context.getString(R.string.exec_dnd_no_perm)
    if (!nm.isNotificationPolicyAccessGranted) {
      return context.getString(R.string.exec_dnd_no_perm)
    }
    val filter =
      when (target) {
        DndTargetMode.OFF -> NotificationManager.INTERRUPTION_FILTER_ALL
        DndTargetMode.PRIORITY -> NotificationManager.INTERRUPTION_FILTER_PRIORITY
        DndTargetMode.ALARMS_ONLY -> NotificationManager.INTERRUPTION_FILTER_ALARMS
        DndTargetMode.TOTAL_SILENCE -> NotificationManager.INTERRUPTION_FILTER_NONE
      }
    return runCatching {
        nm.setInterruptionFilter(filter)
        context.getString(R.string.exec_dnd_set, context.getString(target.labelRes))
      }
      .getOrElse { context.getString(R.string.exec_dnd_no_perm) }
  }

  private suspend fun openUrl(rawUrl: String): String =
    withContext(Dispatchers.Main) {
      val trimmed = rawUrl.trim()
      if (trimmed.isEmpty() || trimmed == "https://") {
        return@withContext context.getString(R.string.exec_url_invalid)
      }
      val normalized =
        if (trimmed.startsWith("http://", ignoreCase = true) ||
          trimmed.startsWith("https://", ignoreCase = true)
        ) {
          trimmed
        } else {
          "https://$trimmed"
        }
      return@withContext runCatching {
          val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          context.startActivity(intent)
          context.getString(R.string.exec_url_opened, normalized)
        }
        .getOrElse { context.getString(R.string.exec_url_invalid) }
    }

  private suspend fun copyToClipboard(text: String): String =
    withContext(Dispatchers.Main) {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return@withContext context.getString(R.string.exec_clipboard_error)
      return@withContext runCatching {
          cm.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
          context.getString(R.string.exec_clipboard_done, text)
        }
        .getOrElse { context.getString(R.string.exec_clipboard_error) }
    }

  private fun postAlertNotification(title: String, message: String): String {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return context.getString(R.string.exec_notif_missing_perm)
    }
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pi =
      PendingIntent.getActivity(
        context,
        101,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notif =
      NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ALERTS)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
        .setContentText(message.ifBlank { context.getString(R.string.default_notif_message) })
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pi)
        .build()
    nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    return context.getString(R.string.exec_notif_sent)
  }

  private fun applyRingerMode(target: RingerTargetMode): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (target == RingerTargetMode.SILENT && !nm.isNotificationPolicyAccessGranted) {
      return runCatching {
          am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
          context.getString(R.string.exec_ringer_dnd_fallback)
        }
        .getOrElse { context.getString(R.string.exec_ringer_no_perm) }
    }
    return runCatching {
        am.ringerMode =
          when (target) {
            RingerTargetMode.NORMAL -> AudioManager.RINGER_MODE_NORMAL
            RingerTargetMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            RingerTargetMode.SILENT -> AudioManager.RINGER_MODE_SILENT
          }
        context.getString(R.string.exec_ringer_set, context.getString(target.labelRes))
      }
      .getOrElse { context.getString(R.string.exec_ringer_error) }
  }

  private fun applyVolume(stream: AudioStreamTarget, percent: Int): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val streamId =
      when (stream) {
        AudioStreamTarget.MUSIC -> AudioManager.STREAM_MUSIC
        AudioStreamTarget.ALARM -> AudioManager.STREAM_ALARM
        AudioStreamTarget.RING -> AudioManager.STREAM_RING
        AudioStreamTarget.NOTIFICATION -> AudioManager.STREAM_NOTIFICATION
      }
    val maxVol = am.getStreamMaxVolume(streamId)
    val targetVol = ((percent.coerceIn(0, 100) / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
    return runCatching {
        am.setStreamVolume(streamId, targetVol, 0)
        context.getString(R.string.exec_volume_set, context.getString(stream.labelRes), percent)
      }
      .getOrElse { context.getString(R.string.exec_volume_error) }
  }

  private fun applyFlashlight(mode: ToggleMode): String {
    val cm =
      context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        ?: return context.getString(R.string.exec_flash_unavailable)
    val turnOn =
      when (mode) {
        ToggleMode.ON -> true
        ToggleMode.OFF -> false
        ToggleMode.TOGGLE -> !isTorchCurrentlyOn
      }
    return runCatching {
        val backCameraWithFlash =
          cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
          }
        if (backCameraWithFlash == null) {
          context.getString(R.string.exec_flash_no_hw)
        } else {
          cm.setTorchMode(backCameraWithFlash, turnOn)
          isTorchCurrentlyOn = turnOn
          context.getString(if (turnOn) R.string.exec_flash_on else R.string.exec_flash_off)
        }
      }
      .getOrElse { context.getString(R.string.exec_flash_error) }
  }

  private fun applyVibration(pattern: VibrationPatternType): String {
    val vibrator =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
      } else {
        @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    if (vibrator == null || !vibrator.hasVibrator()) {
      return context.getString(R.string.exec_vibrate_no_hw)
    }
    val timings =
      when (pattern) {
        VibrationPatternType.SHORT -> longArrayOf(0, 120)
        VibrationPatternType.DOUBLE -> longArrayOf(0, 90, 80, 110)
        VibrationPatternType.HEARTBEAT -> longArrayOf(0, 80, 90, 140, 220, 80)
        VibrationPatternType.LONG_ALERT -> longArrayOf(0, 280, 100, 280, 100, 320)
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
    } else {
      @Suppress("DEPRECATION") vibrator.vibrate(timings, -1)
    }
    return context.getString(R.string.exec_vibrate_done, context.getString(pattern.labelRes))
  }

  private suspend fun launchTargetApp(packageName: String, label: String): String =
    withContext(Dispatchers.Main) {
      if (packageName.isBlank()) return@withContext context.getString(R.string.exec_app_none)
      val launchIntent =
        context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      if (launchIntent == null) {
        context.getString(R.string.exec_app_not_found, label)
      } else {
        context.startActivity(launchIntent)
        context.getString(R.string.exec_app_opened, label)
      }
    }

  private suspend fun speakOut(text: String): String =
    withContext(Dispatchers.Main) {
      val clean = text.trim()
      if (clean.isEmpty()) return@withContext context.getString(R.string.exec_tts_empty)
      if (!ttsReady) return@withContext context.getString(R.string.exec_tts_init)
      tts?.speak(clean, TextToSpeech.QUEUE_ADD, null, "hypertask_${System.currentTimeMillis()}")
      context.getString(R.string.exec_tts_spoken, clean)
    }

  private suspend fun openSystemPanel(panel: SystemPanelTarget, panelLabel: String): String =
    withContext(Dispatchers.Main) {
      val intent =
        when (panel) {
          SystemPanelTarget.WIFI ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              Intent(Settings.Panel.ACTION_WIFI)
            } else {
              Intent(Settings.ACTION_WIFI_SETTINGS)
            }
          SystemPanelTarget.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
          SystemPanelTarget.MOBILE_DATA ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            } else {
              Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            }
          SystemPanelTarget.AIRPLANE -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
          SystemPanelTarget.HOTSPOT -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
          SystemPanelTarget.NFC -> Intent(Settings.ACTION_NFC_SETTINGS)
          SystemPanelTarget.BATTERY -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
          SystemPanelTarget.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

      runCatching {
          context.startActivity(intent)
          context.getString(R.string.exec_panel_opened, panelLabel)
        }
        .getOrElse { context.getString(R.string.exec_panel_unsupported) }
    }

  private fun applyHyperProfile(preset: HyperProfilePreset): String {
    return when (preset) {
      HyperProfilePreset.NOCHE -> {
        applyFlashlight(ToggleMode.OFF)
        applyVolume(AudioStreamTarget.MUSIC, 15)
        applyRingerMode(RingerTargetMode.VIBRATE)
        context.getString(R.string.exec_profile_night)
      }
      HyperProfilePreset.GAMING -> {
        applyVolume(AudioStreamTarget.MUSIC, 85)
        applyRingerMode(RingerTargetMode.NORMAL)
        applyVibration(VibrationPatternType.DOUBLE)
        context.getString(R.string.exec_profile_gaming)
      }
      HyperProfilePreset.AHORRO -> {
        applyFlashlight(ToggleMode.OFF)
        applyVolume(AudioStreamTarget.MUSIC, 20)
        applyRingerMode(RingerTargetMode.VIBRATE)
        context.getString(R.string.exec_profile_saver)
      }
      HyperProfilePreset.TRABAJO -> {
        applyVolume(AudioStreamTarget.MUSIC, 30)
        applyRingerMode(RingerTargetMode.VIBRATE)
        context.getString(R.string.exec_profile_work)
      }
    }
  }
}
