package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.RoutineJsonCodec
import com.example.data.RoutineRepository
import com.example.engine.ActionExecutor
import com.example.engine.AdbPrivilegeManager
import com.example.engine.ConditionEvaluator
import com.example.engine.DeviceTelemetryMonitor
import com.example.engine.NotificationEventStore
import com.example.engine.ObservedNotification
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.AppEventMode
import com.example.model.ChargingTargetType
import com.example.model.DelayUnit
import com.example.model.DeviceTelemetry
import com.example.model.DndTargetMode
import com.example.model.LogicOperator
import com.example.model.MediaControlAction
import com.example.model.MobileDataMode
import com.example.model.OrientationMode
import com.example.model.Routine
import com.example.model.ScreenConditionMode
import com.example.model.ToggleMode
import com.example.model.TriggerBlock
import com.example.model.TriggerType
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
  fun `localized strings, templates, and all 42 block types resolve across all 9 locales`() {
    val baseContext = ApplicationProvider.getApplicationContext<Context>()
    val locales =
      listOf(
        Locale.ENGLISH,
        Locale.forLanguageTag("es"),
        Locale.SIMPLIFIED_CHINESE,
        Locale.forLanguageTag("pt-BR"),
        Locale.FRENCH,
        Locale.GERMAN,
        Locale.ITALIAN,
        Locale.JAPANESE,
        Locale.KOREAN,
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
    assertNotEquals(1, titles.size)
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
}
