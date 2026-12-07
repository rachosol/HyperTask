package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.data.RoutineRepository
import com.example.engine.AccessibilityHealthState
import com.example.engine.AccessibilityStatusSnapshot
import com.example.engine.AdbPrivilegeStatus
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.AudioStreamTarget
import com.example.model.BluetoothPeer
import com.example.model.DeviceTelemetry
import com.example.model.DndTargetMode
import com.example.model.ExecutionLog
import com.example.model.LogicOperator
import com.example.model.RingerTargetMode
import com.example.model.Routine
import com.example.model.RoutineAccent
import com.example.model.ToggleMode
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import com.example.ui.MainUiState
import com.example.ui.MonitorScreen
import com.example.ui.RoutinesScreen
import com.example.ui.StudioScreen
import com.example.ui.theme.HyperTaskTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Generates standardized documentation screenshots directly into `docs/screenshots/` via
 * `./gradlew recordRoborazziDebug`. Filenames match the exact paths embedded across `README.md`
 * and all 10 localized README files under `docs/i18n/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w412dp-h915dp-xxhdpi")
class ScreenshotGeneratorTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var previousTimeZone: TimeZone

  @Before
  fun setDeterministicTimeZone() {
    previousTimeZone = TimeZone.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
  }

  @After
  fun restoreTimeZone() {
    TimeZone.setDefault(previousTimeZone)
  }

  private fun sampleUiState(): MainUiState {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val now = 1_765_020_000_000L // Deterministic fixed timestamp for clean screenshot diffs
    val carPeer = BluetoothPeer(name = "Mazda Connect", address = "AA:BB:CC:11:22:33")
    val budsPeer = BluetoothPeer(name = "Xiaomi Buds 5", address = "44:55:66:77:88:99")

    val carHotspotRoutine =
      Routine(
        id = "demo-car-hotspot",
        name = "Car Mode + Portable Hotspot",
        description = "Auto-enable Hotspot and Maps when entering the car, and revert on exit.",
        accent = RoutineAccent.HYPER_BLUE,
        isEnabled = true,
        logicOperator = LogicOperator.ALL,
        revertOnExit = true,
        triggers =
          listOf(
            TriggerBlock(
              id = "tr-car-bt",
              type = TriggerType.BLUETOOTH_DEVICE,
              btDeviceName = carPeer.name,
              btDeviceAddress = carPeer.address,
              requireBtConnected = true,
            )
          ),
        actions =
          listOf(
            ActionBlock(
              id = "ac-car-hotspot",
              type = ActionType.TOGGLE_HOTSPOT,
              toggleMode = ToggleMode.ON,
            ),
            ActionBlock(
              id = "ac-car-vol",
              type = ActionType.MEDIA_VOLUME,
              audioStream = AudioStreamTarget.MUSIC,
              volumePercent = 85,
            ),
            ActionBlock(
              id = "ac-car-maps",
              type = ActionType.LAUNCH_APP,
              targetAppLabel = "Google Maps",
              targetPackageName = "com.google.android.apps.maps",
            ),
          ),
        exitActions =
          listOf(
            ActionBlock(
              id = "ex-car-tts",
              type = ActionType.SPEAK_TEXT,
              speechText = "Car disconnected. Hotspot turned off.",
            )
          ),
        lastRunAt = now - 600_000L,
        runCount = 24,
      )

    val sleepRoutine =
      Routine(
        id = "demo-sleep-mode",
        name = "Night Focus & Battery Care",
        description = "Enable DND, dim brightness, and lower volume overnight.",
        accent = RoutineAccent.VIOLET,
        isEnabled = true,
        logicOperator = LogicOperator.ALL,
        revertOnExit = true,
        triggers =
          listOf(
            TriggerBlock(
              id = "tr-night-time",
              type = TriggerType.TIME_WINDOW,
              startHour = 23,
              startMinute = 0,
              endHour = 7,
              endMinute = 0,
            ),
            TriggerBlock(
              id = "tr-night-charge",
              type = TriggerType.CHARGING_STATE,
              requireCharging = true,
            ),
          ),
        actions =
          listOf(
            ActionBlock(
              id = "ac-night-dnd",
              type = ActionType.DND_MODE,
              dndMode = DndTargetMode.PRIORITY,
            ),
            ActionBlock(
              id = "ac-night-bright",
              type = ActionType.SET_BRIGHTNESS,
              brightnessAuto = false,
              brightnessPercent = 12,
            ),
          ),
        lastRunAt = now - 32_400_000L,
        runCount = 41,
      )

    val workRoutine =
      Routine(
        id = "demo-office-silent",
        name = "Office Silent Profile",
        description = "Switch to Vibrate when connected to office Wi-Fi.",
        accent = RoutineAccent.EMERALD,
        isEnabled = true,
        logicOperator = LogicOperator.ALL,
        revertOnExit = true,
        triggers =
          listOf(
            TriggerBlock(
              id = "tr-office-wifi",
              type = TriggerType.WIFI_NETWORK,
              wifiSsid = "HyperFiber_5G",
              requireWifiConnected = true,
            )
          ),
        actions =
          listOf(
            ActionBlock(
              id = "ac-office-vibrate",
              type = ActionType.RINGER_MODE,
              ringerMode = RingerTargetMode.VIBRATE,
            )
          ),
        lastRunAt = now - 14_400_000L,
        runCount = 19,
      )

    val telemetry =
      DeviceTelemetry(
        batteryPercent = 86,
        isCharging = true,
        isWiredCharging = true,
        wifiEnabled = true,
        wifiConnected = true,
        wifiSsid = "HyperFiber_5G",
        bluetoothEnabled = true,
        pairedBluetoothDevices = listOf(carPeer, budsPeer),
        connectedBluetoothDevices = listOf(carPeer),
        isHotspotEnabled = true,
        isMobileDataEnabled = true,
        mobileNetworkGen = "5G",
        currentTimeFormatted = "09:41",
        currentDayOfWeek = 3,
        hasLocationPermission = true,
        hasBackgroundLocationPermission = true,
        hasBluetoothPermission = true,
        hasDndPolicyAccess = true,
        canWriteSettings = true,
        hasNotificationPermission = true,
        hasNotificationListenerPermission = true,
        hasUsageStatsPermission = true,
        hasPhoneStatePermission = true,
        latitude = 40.4168,
        longitude = -3.7038,
      )

    val logs =
      listOf(
        ExecutionLog(
          id = 1L,
          routineId = carHotspotRoutine.id,
          routineName = carHotspotRoutine.name,
          triggerSource = "AUTO",
          summary = "Hotspot (ADB): ON • Music Volume: 85% • Opened Google Maps",
          success = true,
          executedAt = now - 600_000L,
        ),
        ExecutionLog(
          id = 2L,
          routineId = workRoutine.id,
          routineName = workRoutine.name,
          triggerSource = "EXIT",
          summary = "Reverted Ringer Mode: Normal",
          success = true,
          executedAt = now - 14_400_000L,
        ),
      )

    return MainUiState(
      routines = listOf(carHotspotRoutine, sleepRoutine, workRoutine),
      logs = logs,
      telemetry = telemetry,
      adbStatus =
        AdbPrivilegeStatus(
          hasWriteSecureSettings = true,
          hasPackageUsageStats = true,
          hasDumpPermission = true,
          isIgnoringBatteryOptimizations = true,
          isAccessibilityActive = true,
        ),
      accessibilityStatus =
        AccessibilityStatusSnapshot(
          health = AccessibilityHealthState.CONNECTED,
          isRunningInMemory = true,
          isEnabledInSettings = true,
          hasWriteSecureSettings = true,
        ),
      isEngineEnabled = true,
      lastEvaluatedAt = now,
      templates = RoutineRepository.builtInTemplates(context),
      draftRoutine = carHotspotRoutine,
    )
  }

  @Composable
  private fun ScreenshotAppFrame(
    selectedTabIndex: Int,
    showFab: Boolean = false,
    content: @Composable (Modifier) -> Unit,
  ) {
    HyperTaskTheme(darkTheme = false) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
          if (showFab) {
            FloatingActionButton(
              onClick = {},
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
              Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_new_routine))
            }
          }
        },
        bottomBar = {
          NavigationBar {
            NavigationBarItem(
              selected = selectedTabIndex == 0,
              onClick = {},
              icon = {
                Icon(
                  if (selectedTabIndex == 0) Icons.Rounded.Bolt else Icons.Outlined.Bolt,
                  contentDescription = stringResource(R.string.nav_routines),
                )
              },
              label = { Text(stringResource(R.string.nav_routines)) },
            )
            NavigationBarItem(
              selected = selectedTabIndex == 1,
              onClick = {},
              icon = {
                Icon(
                  if (selectedTabIndex == 1) Icons.Rounded.AutoFixHigh else Icons.Outlined.AutoFixHigh,
                  contentDescription = stringResource(R.string.nav_studio),
                )
              },
              label = { Text(stringResource(R.string.nav_studio)) },
            )
            NavigationBarItem(
              selected = selectedTabIndex == 2,
              onClick = {},
              icon = {
                Icon(
                  if (selectedTabIndex == 2) Icons.Rounded.Sensors else Icons.Outlined.Sensors,
                  contentDescription = stringResource(R.string.nav_monitor),
                )
              },
              label = { Text(stringResource(R.string.nav_monitor)) },
            )
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          content(Modifier.fillMaxSize())
        }
      }
    }
  }

  @Test
  fun capture_01_home() {
    val state = sampleUiState()
    composeTestRule.setContent {
      ScreenshotAppFrame(selectedTabIndex = 0, showFab = true) { modifier ->
        RoutinesScreen(
          uiState = state,
          onCreateNewRoutine = {},
          onEditRoutine = {},
          onRunRoutineNow = {},
          onToggleRoutine = {},
          onDeleteRoutine = {},
          onInstallTemplate = {},
          onCustomizeTemplate = {},
          onEvaluateNow = {},
          modifier = modifier,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("01_home.png")
  }

  @Test
  fun capture_02_studio() {
    val state = sampleUiState()
    composeTestRule.setContent {
      ScreenshotAppFrame(selectedTabIndex = 1) { modifier ->
        StudioScreen(
          uiState = state,
          onUpdateMetadata = { _, _, _, _ -> },
          onAddTrigger = { type, _ -> TriggerBlock(type = type) },
          onUpdateTrigger = {},
          onRemoveTrigger = {},
          onMoveTrigger = { _, _ -> },
          onAddAction = { type, _ -> ActionBlock(type = type) },
          onUpdateAction = {},
          onRemoveAction = {},
          onMoveAction = { _, _ -> },
          onAddExitAction = { type, _ -> ActionBlock(type = type) },
          onUpdateExitAction = {},
          onRemoveExitAction = {},
          onMoveExitAction = { _, _ -> },
          onSaveRoutine = {},
          onTestRoutine = {},
          onTestExitRoutine = {},
          onCaptureLocation = {},
          onRefreshTelemetry = {},
          modifier = modifier,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("02_studio.png")
  }

  @Test
  fun capture_03_monitor() {
    val state = sampleUiState()
    composeTestRule.setContent {
      ScreenshotAppFrame(selectedTabIndex = 2) { modifier ->
        MonitorScreen(
          uiState = state,
          onRefreshTelemetry = {},
          onCheckAdbPermissions = {},
          onRepairAccessibilityService = {},
          onToggleBackgroundEngine = {},
          onClearLogs = {},
          onExportJson = { "[]" },
          onImportJson = {},
          onShowMessage = {},
          modifier = modifier,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("03_monitor.png")
  }
}
