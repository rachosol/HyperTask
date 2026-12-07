package com.example

import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Rect
import android.os.PowerManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.EnginePreferences
import com.example.data.RoutineJsonCodec
import com.example.data.RoutineRepository
import com.example.engine.AccessibilityHealthState
import com.example.engine.AccessibilityWatchdog
import com.example.engine.ActionExecutor
import com.example.engine.AdbPrivilegeManager
import com.example.engine.AutomationMonitorService
import com.example.engine.ConditionEvaluator
import com.example.engine.DeviceTelemetryMonitor
import com.example.engine.EngineResurrectionScheduler
import com.example.engine.HotspotAutomationController
import com.example.engine.NotificationChannels
import com.example.engine.NotificationEventStore
import com.example.engine.ObservedNotification
import com.example.engine.RoutineRevertPlanner
import com.example.engine.RoutineStateSnapshot
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.AppEventMode
import com.example.model.AudioStreamTarget
import com.example.model.BluetoothPeer
import com.example.model.ChargingTargetType
import com.example.model.DelayUnit
import com.example.model.DeviceTelemetry
import com.example.model.DndTargetMode
import com.example.model.LogicOperator
import com.example.model.MediaControlAction
import com.example.model.MobileDataMode
import com.example.model.OrientationMode
import com.example.model.RingerTargetMode
import com.example.model.RotationTargetMode
import com.example.model.Routine
import com.example.model.ScreenConditionMode
import com.example.model.ToggleMode
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import com.rachosol.hypertask.service.HotspotAutomationBridge
import com.rachosol.hypertask.service.HotspotAutomationOutcome
import com.rachosol.hypertask.service.HyperTaskAccessibilityService
import com.rachosol.hypertask.service.LockscreenTrampolineActivity
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app identity and package name match HyperTask`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("HyperTask", context.getString(R.string.app_name))
    assertEquals("com.rachosol.hypertask", context.packageName)
  }

  @Test
  fun `localized strings, templates, plurals, and all 45 block types resolve across all 10 locales`() {
    val baseContext = ApplicationProvider.getApplicationContext<Context>()
    val locales =
      listOf(
        Locale.forLanguageTag("es"),
        Locale.forLanguageTag("en"),
        Locale.forLanguageTag("pt"),
        Locale.forLanguageTag("fr"),
        Locale.forLanguageTag("de"),
        Locale.forLanguageTag("it"),
        Locale.forLanguageTag("zh-CN"),
        Locale.forLanguageTag("ja"),
        Locale.forLanguageTag("ko"),
        Locale.forLanguageTag("ru"),
      )

    assertEquals(19, TriggerType.entries.size)
    assertEquals(26, ActionType.entries.size)

    val titles = mutableSetOf<String>()
    for (locale in locales) {
      val config = Configuration(baseContext.resources.configuration).apply { setLocale(locale) }
      val localizedContext = baseContext.createConfigurationContext(config)
      val studioTitle = localizedContext.getString(R.string.studio_title)
      assertTrue(studioTitle.isNotBlank())
      titles.add(studioTitle)

      val templates = RoutineRepository.builtInTemplates(localizedContext)
      assertEquals(4, templates.size)

      for (qty in listOf(0, 1, 2, 5, 21)) {
        assertTrue(
          localizedContext.resources.getQuantityString(R.plurals.plural_days, qty, qty).isNotBlank()
        )
        assertTrue(
          localizedContext.resources
            .getQuantityString(R.plurals.plural_active_routines, qty, qty)
            .isNotBlank()
        )
        assertTrue(
          localizedContext.resources
            .getQuantityString(R.plurals.plural_conditions_count, qty, qty)
            .isNotBlank()
        )
        assertTrue(
          localizedContext.resources
            .getQuantityString(R.plurals.plural_actions_count, qty, qty)
            .isNotBlank()
        )
        assertTrue(
          localizedContext.resources
            .getQuantityString(R.plurals.plural_routine_runs, qty, qty, "12:00")
            .isNotBlank()
        )
        assertTrue(
          localizedContext.resources
            .getQuantityString(R.plurals.plural_logs_count, qty, qty)
            .isNotBlank()
        )
        assertTrue(
          localizedContext.resources
            .getQuantityString(R.plurals.plural_engine_notification_text, qty, qty)
            .isNotBlank()
        )
      }

      for (triggerType in TriggerType.entries) {
        assertTrue(localizedContext.getString(triggerType.titleRes).isNotBlank())
        assertTrue(localizedContext.getString(triggerType.descriptionRes).isNotBlank())
        assertTrue(TriggerBlock(type = triggerType).summary(localizedContext).isNotBlank())
      }
      for (actionType in ActionType.entries) {
        assertTrue(localizedContext.getString(actionType.titleRes).isNotBlank())
        assertTrue(localizedContext.getString(actionType.descriptionRes).isNotBlank())
        assertTrue(ActionBlock(type = actionType).summary(localizedContext).isNotBlank())
      }
    }
    assertTrue("Expected distinct localized titles across locales", titles.size >= 8)

    // Verify Russian Slavic plural declensions (one, few, many)
    val ruConfig =
      Configuration(baseContext.resources.configuration).apply {
        setLocale(Locale.forLanguageTag("ru"))
      }
    val ruContext = baseContext.createConfigurationContext(ruConfig)
    assertEquals("Студия блоков", ruContext.getString(R.string.studio_title))
    assertEquals("1 день", ruContext.resources.getQuantityString(R.plurals.plural_days, 1, 1))
    assertEquals("2 дня", ruContext.resources.getQuantityString(R.plurals.plural_days, 2, 2))
    assertEquals("5 дней", ruContext.resources.getQuantityString(R.plurals.plural_days, 5, 5))
    assertEquals("21 день", ruContext.resources.getQuantityString(R.plurals.plural_days, 21, 21))
    assertEquals(
      "1 условие",
      ruContext.resources.getQuantityString(R.plurals.plural_conditions_count, 1, 1),
    )
    assertEquals(
      "3 условия",
      ruContext.resources.getQuantityString(R.plurals.plural_conditions_count, 3, 3),
    )
    assertEquals(
      "5 условий",
      ruContext.resources.getQuantityString(R.plurals.plural_conditions_count, 5, 5),
    )

    // Verify Portuguese resolves via values-pt for both pt and pt-BR
    val ptConfig =
      Configuration(baseContext.resources.configuration).apply {
        setLocale(Locale.forLanguageTag("pt"))
      }
    val ptContext = baseContext.createConfigurationContext(ptConfig)
    assertEquals("Estúdio de Blocos", ptContext.getString(R.string.studio_title))
    assertEquals("1 dia", ptContext.resources.getQuantityString(R.plurals.plural_days, 1, 1))
    assertEquals("3 dias", ptContext.resources.getQuantityString(R.plurals.plural_days, 3, 3))

    // Verify AppContainer hot-reload localeTag updates on Configuration change
    val app = ApplicationProvider.getApplicationContext<HyperTaskApp>()
    app.onConfigurationChanged(ruConfig)
    assertTrue(app.container.localeTag.value.contains("ru"))
  }

  @Test
  fun `condition evaluator handles overnight time window, wifi ssid, and AND-OR logic`() {
    val telemetry =
      DeviceTelemetry(
        batteryPercent = 18,
        isCharging = false,
        wifiConnected = true,
        wifiSsid = "MiCasa_5G",
        currentTimeFormatted = "23:45",
        currentDayOfWeek = 3,
      )

    val nightTrigger =
      TriggerBlock(
        type = TriggerType.TIME_WINDOW,
        startHour = 23,
        startMinute = 0,
        endHour = 7,
        endMinute = 0,
        daysOfWeek = listOf(3),
      )
    val wifiTrigger =
      TriggerBlock(
        type = TriggerType.WIFI_NETWORK,
        wifiSsid = "MiCasa_5G",
        requireWifiConnected = true,
      )
    val chargingTrigger =
      TriggerBlock(type = TriggerType.CHARGING_STATE, requireCharging = true)

    val allRoutine =
      Routine(
        name = "Test ALL",
        logicOperator = LogicOperator.ALL,
        triggers = listOf(nightTrigger, wifiTrigger, chargingTrigger),
      )
    assertFalse(
      ConditionEvaluator.evaluateRoutine(
        allRoutine,
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )

    val anyRoutine = allRoutine.copy(logicOperator = LogicOperator.ANY)
    assertTrue(
      ConditionEvaluator.evaluateRoutine(
        anyRoutine,
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
  }

  @Test
  fun `condition evaluator handles expanded connectivity, media, device, and app conditions`() {
    NotificationEventStore.record(
      ObservedNotification(
        packageName = "com.whatsapp",
        title = "Urgente",
        text = "Llegando a casa",
        postedAt = System.currentTimeMillis(),
      )
    )

    val telemetry =
      DeviceTelemetry(
        batteryPercent = 72,
        isCharging = true,
        isWiredCharging = false,
        isWirelessCharging = true,
        isHotspotEnabled = true,
        isMobileDataEnabled = true,
        mobileNetworkGen = "5G",
        isAirplaneMode = false,
        isVpnActive = true,
        isNfcEnabled = true,
        isWiredHeadsetConnected = true,
        isMediaPlaying = true,
        isScreenOn = true,
        isDeviceUnlocked = true,
        isLandscape = true,
        brightnessPercent = 82,
        foregroundAppPackage = "com.spotify.music",
      )

    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.HOTSPOT_STATE, requireEnabled = true),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.MOBILE_DATA, mobileDataMode = MobileDataMode.NETWORK_5G),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.MOBILE_DATA, mobileDataMode = MobileDataMode.NETWORK_4G),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.AIRPLANE_MODE, requireEnabled = false),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.VPN_STATE, requireEnabled = true),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.NFC_STATE, requireEnabled = true),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.WIRED_HEADSET, requireEnabled = true),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.MEDIA_PLAYBACK, requireEnabled = true),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.CHARGING_STATE,
          chargingTarget = ChargingTargetType.WIRELESS,
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.CHARGING_STATE,
          chargingTarget = ChargingTargetType.WIRED,
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(type = TriggerType.SCREEN_STATE, screenMode = ScreenConditionMode.UNLOCKED),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.ORIENTATION_STATE,
          orientationMode = OrientationMode.LANDSCAPE,
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.BRIGHTNESS_LEVEL,
          brightnessThreshold = 75,
          triggerBelowBrightness = false,
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.APP_EVENT,
          targetAppPackage = "com.spotify.music",
          appEventMode = AppEventMode.OPENED,
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.NOTIFICATION_RECEIVED,
          targetAppPackage = "com.whatsapp",
          notificationKeyword = "urgente",
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        TriggerBlock(
          type = TriggerType.NOTIFICATION_RECEIVED,
          targetAppPackage = "com.whatsapp",
          notificationKeyword = "inexistente",
        ),
        telemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
  }

  @Test
  fun `action executor resolves live template variables`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val monitor = DeviceTelemetryMonitor(context)
    val executor = ActionExecutor(context, monitor)
    val resolved = executor.resolveVariables("Hora {hora} / {time} - Bat {bateria} / {battery} - {fecha}")
    assertFalse(resolved.contains("{hora}"))
    assertFalse(resolved.contains("{time}"))
    assertFalse(resolved.contains("{bateria}"))
    assertFalse(resolved.contains("{battery}"))
    assertFalse(resolved.contains("{fecha}"))
    assertTrue(resolved.contains("%"))
  }

  @Test
  fun `adb privilege manager checks status and identifies adb silent actions`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = AdbPrivilegeManager(context)
    val status = manager.checkStatus()
    assertFalse(status.isAdbModeActive)
    assertEquals(
      "adb shell pm grant com.rachosol.hypertask android.permission.WRITE_SECURE_SETTINGS",
      AdbPrivilegeManager.ADB_GRANT_WRITE_SECURE_COMMAND,
    )
    assertTrue(ActionType.TOGGLE_AIRPLANE_MODE.supportsAdbSilentMode)
    assertTrue(ActionType.TOGGLE_MOBILE_DATA.supportsAdbSilentMode)
    assertTrue(ActionType.TOGGLE_GPS.supportsAdbSilentMode)
    assertTrue(ActionType.TOGGLE_HOTSPOT.supportsAdbSilentMode)
    assertTrue(ActionType.DARK_MODE.supportsAdbSilentMode)
    assertFalse(ActionType.VIBRATE_PATTERN.supportsAdbSilentMode)
  }

  @Test
  fun `accessibility service component name, merge preservation, and hotspot bridge work`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val componentShort =
      ComponentName(context, HyperTaskAccessibilityService::class.java).flattenToShortString()
    assertEquals(AdbPrivilegeManager.ACCESSIBILITY_SERVICE_SHORT, componentShort)

    val mergedFromEmpty = AdbPrivilegeManager.mergeEnabledAccessibilityServices(null)
    assertEquals(AdbPrivilegeManager.ACCESSIBILITY_SERVICE_SHORT, mergedFromEmpty)

    val mergedPreserved =
      AdbPrivilegeManager.mergeEnabledAccessibilityServices(
        "com.google.android.marvin.talkback/.TalkBackService:${AdbPrivilegeManager.ACCESSIBILITY_SERVICE_FULL}:com.other.app/.Svc"
      )
    assertEquals(
      "com.google.android.marvin.talkback/.TalkBackService:com.other.app/.Svc:${AdbPrivilegeManager.ACCESSIBILITY_SERVICE_SHORT}",
      mergedPreserved,
    )

    HotspotAutomationBridge.cancelPending()
    val deferred = HotspotAutomationBridge.beginRequest(ToggleMode.ON, nowMs = 1_000L)
    val active = HotspotAutomationBridge.activeRequest(nowMs = 2_000L)
    assertTrue(active != null)
    assertTrue(HotspotAutomationBridge.completeRequest(active!!, HotspotAutomationOutcome.CHANGED_ON))
    assertTrue(deferred.isCompleted)
    assertEquals(HotspotAutomationOutcome.CHANGED_ON, deferred.getCompleted())
    assertTrue(HotspotAutomationBridge.activeRequest(nowMs = 2_500L) == null)
  }

  @Test
  fun `routine json export and import round-trip preserves expanded blocks`() {
    val original =
      Routine(
        name = "Modo Coche Pro",
        triggers =
          listOf(
            TriggerBlock(type = TriggerType.BLUETOOTH_DEVICE, btDeviceName = "CarAudio"),
            TriggerBlock(
              type = TriggerType.CHARGING_STATE,
              chargingTarget = ChargingTargetType.WIRELESS,
            ),
            TriggerBlock(
              type = TriggerType.NOTIFICATION_RECEIVED,
              targetAppPackage = "com.whatsapp",
              notificationKeyword = "casa",
            ),
          ),
        actions =
          listOf(
            ActionBlock(type = ActionType.MEDIA_VOLUME, volumePercent = 85),
            ActionBlock(type = ActionType.DND_MODE, dndMode = DndTargetMode.PRIORITY),
            ActionBlock(type = ActionType.MEDIA_CONTROL, mediaControl = MediaControlAction.NEXT),
            ActionBlock(type = ActionType.FLASHLIGHT, flashlightMode = ToggleMode.TOGGLE),
            ActionBlock(type = ActionType.DELAY, delaySeconds = 2, delayUnit = DelayUnit.MINUTES),
          ),
      )
    val json = RoutineJsonCodec.exportRoutines(listOf(original))
    val restored = RoutineJsonCodec.importRoutines(json)
    assertEquals(1, restored.size)
    assertEquals("Modo Coche Pro", restored.first().name)
    assertEquals(3, restored.first().triggers.size)
    assertEquals(ChargingTargetType.WIRELESS, restored.first().triggers[1].chargingTarget)
    assertEquals("casa", restored.first().triggers[2].notificationKeyword)
    assertEquals(5, restored.first().actions.size)
    assertEquals(DndTargetMode.PRIORITY, restored.first().actions[1].dndMode)
    assertEquals(MediaControlAction.NEXT, restored.first().actions[2].mediaControl)
    assertEquals(DelayUnit.MINUTES, restored.first().actions[4].delayUnit)
  }

  @Test
  fun `routine revert planner reverses toggles, restores snapshot values, and appends custom exit actions`() {
    val snapshot =
      RoutineStateSnapshot(
        ringerMode = RingerTargetMode.NORMAL,
        streamVolumesPercent = mapOf(AudioStreamTarget.MUSIC to 35),
        brightnessAuto = false,
        brightnessPercent = 40,
        screenTimeoutSeconds = 30,
        rotationMode = RotationTargetMode.AUTO,
        dndMode = DndTargetMode.OFF,
      )

    val routine =
      Routine(
        name = "Bluetooth Coche → Hotspot",
        revertOnExit = true,
        triggers = listOf(TriggerBlock(type = TriggerType.BLUETOOTH_DEVICE, btDeviceName = "CarBT")),
        actions =
          listOf(
            ActionBlock(type = ActionType.TOGGLE_HOTSPOT, toggleMode = ToggleMode.ON),
            ActionBlock(type = ActionType.TOGGLE_WIFI, toggleMode = ToggleMode.OFF),
            ActionBlock(type = ActionType.FLASHLIGHT, flashlightOn = true, flashlightMode = ToggleMode.ON),
            ActionBlock(type = ActionType.RINGER_MODE, ringerMode = RingerTargetMode.VIBRATE),
            ActionBlock(type = ActionType.MEDIA_VOLUME, audioStream = AudioStreamTarget.MUSIC, volumePercent = 90),
            ActionBlock(type = ActionType.SET_BRIGHTNESS, brightnessAuto = false, brightnessPercent = 95),
            ActionBlock(type = ActionType.NOTIFICATION, notificationMessage = "Conectado"),
          ),
        exitActions =
          listOf(
            ActionBlock(type = ActionType.NOTIFICATION, notificationMessage = "Coche desconectado"),
          ),
      )

    assertEquals(6, RoutineRevertPlanner.countReversibleActions(routine.actions))

    val exitSteps = RoutineRevertPlanner.buildExitActionList(routine, snapshot)
    assertEquals(7, exitSteps.size)

    val hotspotRevert = exitSteps.first { it.type == ActionType.TOGGLE_HOTSPOT }
    assertEquals(ToggleMode.OFF, hotspotRevert.toggleMode)

    val wifiRevert = exitSteps.first { it.type == ActionType.TOGGLE_WIFI }
    assertEquals(ToggleMode.ON, wifiRevert.toggleMode)

    val flashRevert = exitSteps.first { it.type == ActionType.FLASHLIGHT }
    assertEquals(ToggleMode.OFF, flashRevert.effectiveFlashlightMode())

    val ringerRevert = exitSteps.first { it.type == ActionType.RINGER_MODE }
    assertEquals(RingerTargetMode.NORMAL, ringerRevert.ringerMode)

    val volumeRevert = exitSteps.first { it.type == ActionType.MEDIA_VOLUME }
    assertEquals(35, volumeRevert.volumePercent)

    val brightnessRevert = exitSteps.first { it.type == ActionType.SET_BRIGHTNESS }
    assertFalse(brightnessRevert.brightnessAuto)
    assertEquals(40, brightnessRevert.brightnessPercent)

    // Custom exit notification is appended last and entry notification was not auto-reverted
    assertEquals(ActionType.NOTIFICATION, exitSteps.last().type)
    assertEquals("Coche desconectado", exitSteps.last().notificationMessage)

    // When revertOnExit is false, only custom exitActions are planned
    val customOnly = RoutineRevertPlanner.buildExitActionList(routine.copy(revertOnExit = false), snapshot)
    assertEquals(1, customOnly.size)
    assertEquals("Coche desconectado", customOnly.first().notificationMessage)
  }

  @Test
  fun `routine json preserves revertOnExit and exitActions and imports legacy json cleanly`() {
    val modern =
      Routine(
        name = "Coche Reversible",
        revertOnExit = false,
        triggers = listOf(TriggerBlock(type = TriggerType.BLUETOOTH_DEVICE, btDeviceName = "Mazda")),
        actions = listOf(ActionBlock(type = ActionType.TOGGLE_HOTSPOT, toggleMode = ToggleMode.ON)),
        exitActions =
          listOf(
            ActionBlock(type = ActionType.TOGGLE_HOTSPOT, toggleMode = ToggleMode.OFF),
            ActionBlock(type = ActionType.SPEAK_TEXT, speechText = "Hotspot apagado"),
          ),
      )

    val exported = RoutineJsonCodec.exportRoutines(listOf(modern))
    val reimported = RoutineJsonCodec.importRoutines(exported)
    assertEquals(1, reimported.size)
    assertFalse(reimported.first().revertOnExit)
    assertEquals(2, reimported.first().exitActions.size)
    assertEquals(ToggleMode.OFF, reimported.first().exitActions[0].toggleMode)
    assertEquals("Hotspot apagado", reimported.first().exitActions[1].speechText)

    // Legacy JSON exported before revertOnExit/exitActions existed
    val legacyJson =
      """
      [
        {
          "id": "legacy-1",
          "name": "Rutina Antigua",
          "triggers": [{"id": "t1", "type": "CHARGING_STATE"}],
          "actions": [{"id": "a1", "type": "TOGGLE_WIFI", "toggleMode": "ON"}]
        }
      ]
      """.trimIndent()
    val legacyImported = RoutineJsonCodec.importRoutines(legacyJson)
    assertEquals(1, legacyImported.size)
    assertTrue(legacyImported.first().revertOnExit)
    assertTrue(legacyImported.first().exitActions.isEmpty())

    // Live device snapshot capture works cleanly in Robolectric
    val context = ApplicationProvider.getApplicationContext<Context>()
    val snapshot = ActionExecutor(context, DeviceTelemetryMonitor(context)).captureDeviceSnapshot()
    assertTrue(snapshot.screenTimeoutSeconds in 15..1800)
  }

  @Test
  fun `accessibility watchdog resolves 3 health states and removes only hypertask preserving others`() {
    assertEquals(
      AccessibilityHealthState.CONNECTED,
      AccessibilityWatchdog.resolveHealthState(
        isRunningInMemory = true,
        isEnabledInSettings = true,
      ),
    )
    assertEquals(
      AccessibilityHealthState.FROZEN,
      AccessibilityWatchdog.resolveHealthState(
        isRunningInMemory = false,
        isEnabledInSettings = true,
      ),
    )
    assertEquals(
      AccessibilityHealthState.DISABLED,
      AccessibilityWatchdog.resolveHealthState(
        isRunningInMemory = false,
        isEnabledInSettings = false,
      ),
    )

    val cleaned =
      AccessibilityWatchdog.removeAccessibilityService(
        "com.google.android.marvin.talkback/.TalkBackService:${AdbPrivilegeManager.ACCESSIBILITY_SERVICE_SHORT}:${AdbPrivilegeManager.ACCESSIBILITY_SERVICE_FULL}:com.other.app/.Svc"
      )
    assertEquals(
      "com.google.android.marvin.talkback/.TalkBackService:com.other.app/.Svc",
      cleaned,
    )
    assertEquals(
      "",
      AccessibilityWatchdog.removeAccessibilityService(
        AdbPrivilegeManager.ACCESSIBILITY_SERVICE_SHORT
      ),
    )
  }

  @Test
  fun `hotspot OFF revert action uses the same panel accessibility path as hotspot ON`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val executor = ActionExecutor(context, DeviceTelemetryMonitor(context))

    val onReport =
      kotlinx.coroutines.runBlocking {
        executor.executeActionList(
          routineId = "hotspot-test",
          actions = listOf(ActionBlock(type = ActionType.TOGGLE_HOTSPOT, toggleMode = ToggleMode.ON)),
          allowUiIntents = true,
        )
      }
    val offReport =
      kotlinx.coroutines.runBlocking {
        executor.executeActionList(
          routineId = "hotspot-test",
          actions = listOf(ActionBlock(type = ActionType.TOGGLE_HOTSPOT, toggleMode = ToggleMode.OFF)),
          allowUiIntents = true,
        )
      }

    // Without Accessibility connected in Robolectric, both ON and OFF open the Hotspot panel rather
    // than returning a fake legacy ADB stopTethering success string
    assertTrue(onReport.success)
    assertTrue(offReport.success)
    assertFalse(offReport.summary.contains("Hotspot (ADB)"))
    assertTrue(
      offReport.summary.contains(
        context.getString(R.string.exec_hotspot_panel, context.getString(ToggleMode.OFF.labelRes))
      )
    )
  }

  @Test
  fun `bluetooth condition never false-positives on paired-only devices and requires active connection`() {
    val carPeer = BluetoothPeer(name = "Mi Auto", address = "AA:BB:CC:DD:EE:01")
    val budsPeer = BluetoothPeer(name = "Buds Pro", address = "11:22:33:44:55:66")

    val targetCarTrigger =
      TriggerBlock(
        type = TriggerType.BLUETOOTH_DEVICE,
        btDeviceName = "Mi Auto",
        btDeviceAddress = "AA:BB:CC:DD:EE:01",
        requireBtConnected = true,
      )
    val anyBtTrigger =
      TriggerBlock(
        type = TriggerType.BLUETOOTH_DEVICE,
        btDeviceName = "",
        btDeviceAddress = "",
        requireBtConnected = true,
      )
    val disconnectedCarTrigger =
      TriggerBlock(
        type = TriggerType.BLUETOOTH_DEVICE,
        btDeviceName = "Mi Auto",
        btDeviceAddress = "AA:BB:CC:DD:EE:01",
        requireBtConnected = false,
      )

    // 1. Bluetooth ON, car is PAIRED in bondedDevices, but NOT connected -> MUST BE FALSE!
    val pairedNotConnectedTelemetry =
      DeviceTelemetry(
        bluetoothEnabled = true,
        pairedBluetoothDevices = listOf(carPeer, budsPeer),
        connectedBluetoothDevices = emptyList(),
      )
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        targetCarTrigger,
        pairedNotConnectedTelemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        anyBtTrigger,
        pairedNotConnectedTelemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        disconnectedCarTrigger,
        pairedNotConnectedTelemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )

    // 2. Another device (Buds Pro) is actively connected, NOT the car -> target car MUST BE FALSE, any BT MUST BE TRUE
    val budsConnectedTelemetry =
      pairedNotConnectedTelemetry.copy(connectedBluetoothDevices = listOf(budsPeer))
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        targetCarTrigger,
        budsConnectedTelemetry,
        isBtAudioConnected = true,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        anyBtTrigger,
        budsConnectedTelemetry,
        isBtAudioConnected = true,
        isScreenInteractive = true,
      )
    )

    // 3. Target car IS actively connected -> MUST BE TRUE
    val carConnectedTelemetry =
      pairedNotConnectedTelemetry.copy(connectedBluetoothDevices = listOf(carPeer))
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        targetCarTrigger,
        carConnectedTelemetry,
        isBtAudioConnected = true,
        isScreenInteractive = true,
      )
    )
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        disconnectedCarTrigger,
        carConnectedTelemetry,
        isBtAudioConnected = true,
        isScreenInteractive = true,
      )
    )

    // 4. Bluetooth adapter OFF -> MUST BE FALSE immediately even if stale peer list were passed
    val btOffTelemetry = carConnectedTelemetry.copy(bluetoothEnabled = false)
    assertFalse(
      ConditionEvaluator.evaluateTrigger(
        targetCarTrigger,
        btOffTelemetry,
        isBtAudioConnected = true,
        isScreenInteractive = true,
      )
    )
    assertTrue(
      ConditionEvaluator.evaluateTrigger(
        disconnectedCarTrigger,
        btOffTelemetry,
        isBtAudioConnected = false,
        isScreenInteractive = true,
      )
    )
  }

  @Test
  fun `monitor service recognizes real bluetooth ACL and profile link broadcasts and persists active routines`() {
    assertTrue(AutomationMonitorService.isBluetoothLinkAction(BluetoothDevice.ACTION_ACL_CONNECTED))
    assertTrue(AutomationMonitorService.isBluetoothLinkAction(BluetoothDevice.ACTION_ACL_DISCONNECTED))
    assertTrue(
      AutomationMonitorService.isBluetoothLinkAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
    )
    assertTrue(
      AutomationMonitorService.isBluetoothLinkAction(
        BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED
      )
    )
    assertFalse(AutomationMonitorService.isBluetoothLinkAction(Intent.ACTION_BATTERY_CHANGED))
    assertFalse(AutomationMonitorService.isBluetoothLinkAction(null))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = EnginePreferences(context)
    kotlinx.coroutines.runBlocking {
      prefs.setActiveMatchedRoutineIds(setOf("routine-car-hotspot", "routine-night"))
      val loaded = prefs.getActiveMatchedRoutineIds()
      assertEquals(setOf("routine-car-hotspot", "routine-night"), loaded)
      prefs.setActiveMatchedRoutineIds(emptySet())
      assertTrue(prefs.getActiveMatchedRoutineIds().isEmpty())
    }
  }

  @Test
  fun `hotspot controller acquires and releases 4s screen wake lock and accessibility service locates settings behind lock screen`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val controller = HotspotAutomationController(context, AdbPrivilegeManager(context))

    assertEquals(4_000L, HotspotAutomationController.WAKE_LOCK_TIMEOUT_MS)
    val wakeLock = controller.acquireTemporaryScreenWakeLock(powerManager)
    assertTrue("Expected WakeLock to be acquired", wakeLock != null && wakeLock.isHeld)
    controller.releaseWakeLockSafely(wakeLock)
    assertFalse("Expected WakeLock to be released cleanly", wakeLock!!.isHeld)

    // Verify retry and back-action timings requested for locked-screen HyperOS behavior
    assertEquals(300L, HyperTaskAccessibilityService.POLL_INTERVAL_MS)
    assertEquals(3_000L, HyperTaskAccessibilityService.POLL_MAX_DURATION_MS)
    assertEquals(500L, HyperTaskAccessibilityService.BACK_DELAY_MS)

    // Simulate Keyguard (com.android.systemui, active) on top of Settings (com.android.settings, inactive)
    val keyguardRoot =
      AccessibilityNodeInfo.obtain().apply { packageName = "com.android.systemui" }
    val settingsRoot =
      AccessibilityNodeInfo.obtain().apply { packageName = "com.android.settings" }

    val keyguardWindow = AccessibilityWindowInfo.obtain()
    org.robolectric.Shadows.shadowOf(keyguardWindow).apply {
      setRoot(keyguardRoot)
      setActive(true)
    }
    val settingsBehindLockWindow = AccessibilityWindowInfo.obtain()
    org.robolectric.Shadows.shadowOf(settingsBehindLockWindow).apply {
      setRoot(settingsRoot)
      setActive(false)
    }

    val candidates =
      HyperTaskAccessibilityService.selectSettingsWindowRoots(
        windows = listOf(keyguardWindow, settingsBehindLockWindow),
        fallbackActiveRoot = keyguardRoot,
      )
    assertEquals(1, candidates.size)
    assertEquals("com.android.settings", candidates.first().packageName?.toString())

    // Verify pendingTargetState mirrors active request lifecycle
    HotspotAutomationBridge.cancelPending()
    assertEquals(null, HotspotAutomationBridge.pendingTargetState)
    HotspotAutomationBridge.beginRequest(ToggleMode.ON)
    assertEquals(ToggleMode.ON, HotspotAutomationBridge.pendingTargetState)
    HotspotAutomationBridge.cancelPending()
    assertEquals(null, HotspotAutomationBridge.pendingTargetState)
  }

  @Test
  fun `immortal 24-7 engine uses IMPORTANCE_DEFAULT channel, schedules 1s alarm, and builds 50ms gesture + lockscreen trampoline`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Engine notification channel must be IMPORTANCE_DEFAULT so HyperOS does not purge it
    NotificationChannels.ensureCreated(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val engineChannel = nm.getNotificationChannel(NotificationChannels.CHANNEL_ENGINE)
    assertTrue("Expected engine NotificationChannel to exist", engineChannel != null)
    assertEquals(NotificationManager.IMPORTANCE_DEFAULT, engineChannel!!.importance)

    // 2. +1s AlarmManager resurrection & 15m WorkManager constants
    assertEquals(1_000L, EngineResurrectionScheduler.RESTART_ALARM_DELAY_MS)
    assertEquals(15L, EngineResurrectionScheduler.KEEPALIVE_INTERVAL_MINUTES)
    assertTrue(EngineResurrectionScheduler.scheduleExactRestartAlarm(context))
    EngineResurrectionScheduler.cancelRestartAlarm(context)

    // 3. AccessibilityService 15s watchdog, 300ms verification delay, and 50ms tap gesture builder
    assertEquals(15_000L, HyperTaskAccessibilityService.ENGINE_WATCHDOG_INTERVAL_MS)
    assertEquals(300L, HyperTaskAccessibilityService.GESTURE_VERIFY_DELAY_MS)
    assertEquals(50L, HyperTaskAccessibilityService.GESTURE_TAP_DURATION_MS)
    assertEquals(500L, HyperTaskAccessibilityService.BACK_DELAY_MS)

    val validGesture = HyperTaskAccessibilityService.buildTapGesture(Rect(800, 420, 960, 500))
    assertTrue("Expected valid tap GestureDescription", validGesture != null)
    assertEquals(1, validGesture!!.strokeCount)
    assertEquals(50L, validGesture.getStroke(0).duration)
    assertEquals(null, HyperTaskAccessibilityService.buildTapGesture(Rect(0, 0, 0, 0)))

    // 4. LockscreenTrampolineActivity routing when locked or screen-off
    assertEquals(350L, LockscreenTrampolineActivity.TRAMPOLINE_LAUNCH_DELAY_MS)
    assertEquals(5_000L, LockscreenTrampolineActivity.TRAMPOLINE_WAKE_LOCK_MS)
    val trampolineIntent = LockscreenTrampolineActivity.createLaunchIntent(context)
    assertTrue((trampolineIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    val controller = HotspotAutomationController(context, AdbPrivilegeManager(context))

    org.robolectric.Shadows.shadowOf(powerManager).setIsInteractive(true)
    org.robolectric.Shadows.shadowOf(keyguardManager).setKeyguardLocked(false)
    assertFalse(controller.shouldUseLockscreenTrampoline(powerManager, keyguardManager))

    org.robolectric.Shadows.shadowOf(keyguardManager).setKeyguardLocked(true)
    assertTrue(controller.shouldUseLockscreenTrampoline(powerManager, keyguardManager))

    org.robolectric.Shadows.shadowOf(keyguardManager).setKeyguardLocked(false)
    org.robolectric.Shadows.shadowOf(powerManager).setIsInteractive(false)
    assertTrue(controller.shouldUseLockscreenTrampoline(powerManager, keyguardManager))
  }
}
