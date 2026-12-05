package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HyperTaskApp
import com.example.R
import com.example.data.RoutineJsonCodec
import com.example.data.RoutineRepository
import com.example.engine.AccessibilityStatusSnapshot
import com.example.engine.AccessibilityWatchdog
import com.example.engine.AdbPrivilegeStatus
import com.example.engine.NotificationChannels
import com.rachosol.hypertask.service.HyperTaskAccessibilityService
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.DeviceTelemetry
import com.example.model.ExecutionLog
import com.example.model.InstalledAppInfo
import com.example.model.LogicOperator
import com.example.model.Routine
import com.example.model.RoutineAccent
import com.example.model.RoutineTemplate
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
  val routines: List<Routine> = emptyList(),
  val logs: List<ExecutionLog> = emptyList(),
  val telemetry: DeviceTelemetry = DeviceTelemetry(),
  val adbStatus: AdbPrivilegeStatus = AdbPrivilegeStatus(),
  val accessibilityStatus: AccessibilityStatusSnapshot = AccessibilityStatusSnapshot(),
  val isRepairingAccessibility: Boolean = false,
  val isEngineEnabled: Boolean = false,
  val lastEvaluatedAt: Long = 0L,
  val templates: List<RoutineTemplate> = emptyList(),
  val installedApps: List<InstalledAppInfo> = emptyList(),
  val draftRoutine: Routine = Routine(name = ""),
  val runningActionId: String? = null,
  val isTestingDraft: Boolean = false,
  val isCapturingLocation: Boolean = false,
  val bannerMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application
  private val container = (application as HyperTaskApp).container
  private val repository = container.repository
  private val preferences = container.preferences
  private val adbPrivilegeManager = container.adbPrivilegeManager
  private val telemetryMonitor = container.telemetryMonitor
  private val coordinator = container.coordinator

  private fun createEmptyDraft(): Routine =
    Routine(
      id = UUID.randomUUID().toString(),
      name = appContext.getString(R.string.default_routine_name),
      description = "",
      accent = RoutineAccent.HYPER_BLUE,
      isEnabled = true,
      logicOperator = LogicOperator.ALL,
      triggers = emptyList(),
      actions = emptyList(),
      revertOnExit = true,
      exitActions = emptyList(),
    )

  private var lastDefaultRoutineName: String = appContext.getString(R.string.default_routine_name)
  private val localeTagState = MutableStateFlow(container.localeTag.value)
  private val telemetryState = MutableStateFlow(telemetryMonitor.readTelemetrySnapshot())
  private val adbStatusState = MutableStateFlow(adbPrivilegeManager.checkStatus())
  private val accessibilityStatusState =
    MutableStateFlow(AccessibilityWatchdog.inspectStatus(appContext))
  private val isRepairingAccessibilityState = MutableStateFlow(false)
  private val installedAppsState = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  private val draftRoutineState = MutableStateFlow(createEmptyDraft())
  private val runningActionIdState = MutableStateFlow<String?>(null)
  private val isTestingDraftState = MutableStateFlow(false)
  private val isCapturingLocationState = MutableStateFlow(false)
  private val bannerMessageState = MutableStateFlow<String?>(null)

  private data class StudioLocalState(
    val telemetry: DeviceTelemetry,
    val adbStatus: AdbPrivilegeStatus,
    val accessibilityStatus: AccessibilityStatusSnapshot,
    val isRepairingAccessibility: Boolean,
    val installedApps: List<InstalledAppInfo>,
    val draft: Routine,
    val runningActionId: String?,
    val isTesting: Boolean,
    val isCapturingLoc: Boolean,
    val banner: String?,
    val localeTag: String,
  )

  private val studioLocalFlow =
    combine(
      telemetryState,
      installedAppsState,
      draftRoutineState,
      runningActionIdState,
      isTestingDraftState,
    ) { telemetry, apps, draft, runningId, isTesting ->
      StudioLocalState(
        telemetry = telemetry,
        adbStatus = adbStatusState.value,
        accessibilityStatus = accessibilityStatusState.value,
        isRepairingAccessibility = isRepairingAccessibilityState.value,
        installedApps = apps,
        draft = draft,
        runningActionId = runningId,
        isTesting = isTesting,
        isCapturingLoc = false,
        banner = null,
        localeTag = localeTagState.value,
      )
    }.combine(adbStatusState) { state, adb ->
      state.copy(adbStatus = adb)
    }.combine(
      combine(accessibilityStatusState, isRepairingAccessibilityState) { a11y, repairing ->
        a11y to repairing
      }
    ) { state, (a11y, repairing) ->
      state.copy(accessibilityStatus = a11y, isRepairingAccessibility = repairing)
    }.combine(isCapturingLocationState) { state, capturing ->
      state.copy(isCapturingLoc = capturing)
    }.combine(bannerMessageState) { state, banner ->
      state.copy(banner = banner)
    }.combine(combine(localeTagState, container.localeTag) { uiTag, appTag -> "$uiTag|$appTag" }) {
      state,
      combinedLocaleTag ->
      state.copy(localeTag = combinedLocaleTag)
    }

  val uiState: StateFlow<MainUiState> =
    combine(
        repository.routines,
        repository.recentLogs,
        preferences.isEngineEnabled,
        preferences.lastEvaluatedAt,
        studioLocalFlow,
      ) { routines, logs, engineEnabled, lastEval, local ->
        MainUiState(
          routines = routines,
          logs = logs,
          telemetry = local.telemetry,
          adbStatus = local.adbStatus,
          accessibilityStatus = local.accessibilityStatus,
          isRepairingAccessibility = local.isRepairingAccessibility,
          isEngineEnabled = engineEnabled,
          lastEvaluatedAt = lastEval,
          templates = RoutineRepository.builtInTemplates(appContext),
          installedApps = local.installedApps,
          draftRoutine = local.draft,
          runningActionId = local.runningActionId,
          isTestingDraft = local.isTesting,
          isCapturingLocation = local.isCapturingLoc,
          bannerMessage = local.banner,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(draftRoutine = createEmptyDraft()),
      )

  init {
    refreshTelemetry()
    viewModelScope.launch { installedAppsState.value = telemetryMonitor.loadLaunchableApps() }
    viewModelScope.launch {
      HyperTaskAccessibilityService.isRunningFlow.collect {
        accessibilityStatusState.value = AccessibilityWatchdog.inspectStatus(appContext)
        adbStatusState.value = adbPrivilegeManager.checkStatus()
      }
    }
  }

  fun refreshTelemetry() {
    telemetryState.value = telemetryMonitor.readTelemetrySnapshot()
    adbStatusState.value = adbPrivilegeManager.checkStatus()
    accessibilityStatusState.value = AccessibilityWatchdog.inspectStatus(appContext)
  }

  fun onLocaleChanged(localeTag: String) {
    val changed = localeTagState.value != localeTag
    localeTagState.value = localeTag
    if (!changed) return

    val updatedDefaultName = appContext.getString(R.string.default_routine_name)
    draftRoutineState.update { draft ->
      if (draft.name == lastDefaultRoutineName && draft.triggers.isEmpty() && draft.actions.isEmpty()) {
        draft.copy(name = updatedDefaultName)
      } else {
        draft
      }
    }
    lastDefaultRoutineName = updatedDefaultName
    NotificationChannels.ensureCreated(appContext)
    container.actionExecutor.refreshTtsLocale()
    refreshTelemetry()
    viewModelScope.launch { installedAppsState.value = telemetryMonitor.loadLaunchableApps() }
  }

  fun checkAdbPrivileges(showFeedback: Boolean = true) {
    viewModelScope.launch {
      if (adbPrivilegeManager.hasWriteSecureSettings()) {
        AccessibilityWatchdog.ensureAccessibilityServiceAlive(appContext)
      }
      val updated = adbPrivilegeManager.checkStatus()
      adbStatusState.value = updated
      accessibilityStatusState.value = AccessibilityWatchdog.inspectStatus(appContext)
      telemetryState.value = telemetryMonitor.readTelemetrySnapshot()
      if (showFeedback) {
        bannerMessageState.value =
          if (updated.isAdbModeActive) {
            appContext.getString(R.string.adb_msg_check_active, updated.grantedCount)
          } else {
            appContext.getString(R.string.adb_msg_check_standard, updated.grantedCount)
          }
      }
    }
  }

  fun repairAccessibilityService() {
    if (isRepairingAccessibilityState.value) return
    viewModelScope.launch {
      isRepairingAccessibilityState.value = true
      try {
        val alive = AccessibilityWatchdog.restartAccessibilityService(appContext)
        accessibilityStatusState.value = AccessibilityWatchdog.inspectStatus(appContext)
        adbStatusState.value = adbPrivilegeManager.checkStatus()
        bannerMessageState.value =
          appContext.getString(
            if (alive) R.string.a11y_msg_repaired_ok else R.string.a11y_msg_repaired_pending
          )
      } finally {
        isRepairingAccessibilityState.value = false
      }
    }
  }

  fun consumeBanner() {
    bannerMessageState.value = null
  }

  fun showBanner(msg: String) {
    bannerMessageState.value = msg
  }

  fun startNewRoutineInStudio() {
    lastDefaultRoutineName = appContext.getString(R.string.default_routine_name)
    draftRoutineState.value = createEmptyDraft()
  }

  fun loadRoutineIntoStudio(routine: Routine) {
    draftRoutineState.value = routine
  }

  fun loadTemplateIntoStudio(template: RoutineTemplate) {
    draftRoutineState.value =
      Routine(
        id = UUID.randomUUID().toString(),
        name = template.title,
        description = template.subtitle,
        accent = template.accent,
        isEnabled = true,
        logicOperator = template.logicOperator,
        triggers = template.triggers.map { it.copy(id = UUID.randomUUID().toString()) },
        actions = template.actions.map { it.copy(id = UUID.randomUUID().toString()) },
        revertOnExit = template.revertOnExit,
        exitActions = template.exitActions.map { it.copy(id = UUID.randomUUID().toString()) },
      )
  }

  fun installTemplateDirectly(template: RoutineTemplate) {
    viewModelScope.launch {
      val routine =
        Routine(
          id = UUID.randomUUID().toString(),
          name = template.title,
          description = template.subtitle,
          accent = template.accent,
          isEnabled = true,
          logicOperator = template.logicOperator,
          triggers = template.triggers.map { it.copy(id = UUID.randomUUID().toString()) },
          actions = template.actions.map { it.copy(id = UUID.randomUUID().toString()) },
          revertOnExit = template.revertOnExit,
          exitActions = template.exitActions.map { it.copy(id = UUID.randomUUID().toString()) },
        )
      repository.saveRoutine(routine)
      bannerMessageState.value = appContext.getString(R.string.msg_template_added, template.title)
    }
  }

  fun updateDraftMetadata(
    name: String? = null,
    description: String? = null,
    accent: RoutineAccent? = null,
    logicOperator: LogicOperator? = null,
    revertOnExit: Boolean? = null,
  ) {
    draftRoutineState.update { current ->
      current.copy(
        name = name ?: current.name,
        description = description ?: current.description,
        accent = accent ?: current.accent,
        logicOperator = logicOperator ?: current.logicOperator,
        revertOnExit = revertOnExit ?: current.revertOnExit,
      )
    }
  }

  fun addTriggerBlock(type: TriggerType, insertIndex: Int? = null): TriggerBlock {
    val telemetry = telemetryState.value
    val newBlock =
      when (type) {
        TriggerType.WIFI_NETWORK ->
          TriggerBlock(type = type, wifiSsid = telemetry.wifiSsid, requireWifiConnected = true)
        TriggerType.BLUETOOTH_DEVICE -> {
          val firstBt = telemetry.pairedBluetoothDevices.firstOrNull()
          TriggerBlock(
            type = type,
            btDeviceName = firstBt?.name.orEmpty(),
            btDeviceAddress = firstBt?.address.orEmpty(),
            requireBtConnected = true,
          )
        }
        TriggerType.LOCATION_ZONE ->
          TriggerBlock(
            type = type,
            zoneName = appContext.getString(R.string.default_zone_name),
            latitude = telemetry.latitude ?: 0.0,
            longitude = telemetry.longitude ?: 0.0,
          )
        TriggerType.APP_EVENT -> {
          val firstApp = installedAppsState.value.firstOrNull()
          TriggerBlock(
            type = type,
            targetAppPackage = firstApp?.packageName.orEmpty(),
            targetAppLabel = firstApp?.label.orEmpty(),
          )
        }
        else -> TriggerBlock(type = type)
      }
    draftRoutineState.update { current ->
      val list = current.triggers.toMutableList()
      val idx = insertIndex?.coerceIn(0, list.size) ?: list.size
      list.add(idx, newBlock)
      current.copy(triggers = list)
    }
    return newBlock
  }

  fun updateTriggerBlock(updated: TriggerBlock) {
    draftRoutineState.update { current ->
      current.copy(triggers = current.triggers.map { if (it.id == updated.id) updated else it })
    }
  }

  fun removeTriggerBlock(blockId: String) {
    draftRoutineState.update { current ->
      current.copy(triggers = current.triggers.filterNot { it.id == blockId })
    }
  }

  fun moveTriggerBlock(fromIndex: Int, toIndex: Int) {
    draftRoutineState.update { current ->
      val list = current.triggers.toMutableList()
      if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
        return@update current
      }
      val item = list.removeAt(fromIndex)
      list.add(toIndex, item)
      current.copy(triggers = list)
    }
  }

  private fun buildDefaultActionBlock(type: ActionType): ActionBlock {
    val firstApp = installedAppsState.value.firstOrNull()
    return when (type) {
      ActionType.LAUNCH_APP ->
        ActionBlock(
          type = type,
          targetPackageName = firstApp?.packageName.orEmpty(),
          targetAppLabel = firstApp?.label ?: appContext.getString(R.string.default_select_app),
        )
      ActionType.NOTIFICATION ->
        ActionBlock(
          type = type,
          notificationTitle = appContext.getString(R.string.app_name),
          notificationMessage = appContext.getString(R.string.default_notif_message),
        )
      ActionType.SPEAK_TEXT ->
        ActionBlock(
          type = type,
          speechText = appContext.getString(R.string.default_speech_text),
        )
      ActionType.COPY_CLIPBOARD ->
        ActionBlock(
          type = type,
          clipboardText = appContext.getString(R.string.default_clipboard_text),
        )
      else -> ActionBlock(type = type)
    }
  }

  fun addActionBlock(type: ActionType, insertIndex: Int? = null): ActionBlock {
    val newBlock = buildDefaultActionBlock(type)
    draftRoutineState.update { current ->
      val list = current.actions.toMutableList()
      val idx = insertIndex?.coerceIn(0, list.size) ?: list.size
      list.add(idx, newBlock)
      current.copy(actions = list)
    }
    return newBlock
  }

  fun updateActionBlock(updated: ActionBlock) {
    draftRoutineState.update { current ->
      current.copy(actions = current.actions.map { if (it.id == updated.id) updated else it })
    }
  }

  fun removeActionBlock(blockId: String) {
    draftRoutineState.update { current ->
      current.copy(actions = current.actions.filterNot { it.id == blockId })
    }
  }

  fun moveActionBlock(fromIndex: Int, toIndex: Int) {
    draftRoutineState.update { current ->
      val list = current.actions.toMutableList()
      if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
        return@update current
      }
      val item = list.removeAt(fromIndex)
      list.add(toIndex, item)
      current.copy(actions = list)
    }
  }

  fun addExitActionBlock(type: ActionType, insertIndex: Int? = null): ActionBlock {
    val newBlock = buildDefaultActionBlock(type)
    draftRoutineState.update { current ->
      val list = current.exitActions.toMutableList()
      val idx = insertIndex?.coerceIn(0, list.size) ?: list.size
      list.add(idx, newBlock)
      current.copy(exitActions = list)
    }
    return newBlock
  }

  fun updateExitActionBlock(updated: ActionBlock) {
    draftRoutineState.update { current ->
      current.copy(exitActions = current.exitActions.map { if (it.id == updated.id) updated else it })
    }
  }

  fun removeExitActionBlock(blockId: String) {
    draftRoutineState.update { current ->
      current.copy(exitActions = current.exitActions.filterNot { it.id == blockId })
    }
  }

  fun moveExitActionBlock(fromIndex: Int, toIndex: Int) {
    draftRoutineState.update { current ->
      val list = current.exitActions.toMutableList()
      if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
        return@update current
      }
      val item = list.removeAt(fromIndex)
      list.add(toIndex, item)
      current.copy(exitActions = list)
    }
  }

  fun saveDraftRoutine(onSaved: (() -> Unit)? = null) {
    val draft = draftRoutineState.value
    val cleanName =
      draft.name.trim().ifBlank { appContext.getString(R.string.default_routine_fallback) }
    if (draft.triggers.isEmpty() || draft.actions.isEmpty()) {
      bannerMessageState.value = appContext.getString(R.string.msg_need_blocks)
      return
    }
    viewModelScope.launch {
      val toSave = draft.copy(name = cleanName)
      repository.saveRoutine(toSave)
      draftRoutineState.value = toSave
      bannerMessageState.value = appContext.getString(R.string.msg_routine_saved, cleanName)
      onSaved?.invoke()
    }
  }

  fun testDraftRoutine() {
    val draft = draftRoutineState.value
    if (draft.actions.isEmpty()) {
      bannerMessageState.value = appContext.getString(R.string.msg_need_action_test)
      return
    }
    if (isTestingDraftState.value) return
    viewModelScope.launch {
      isTestingDraftState.value = true
      try {
        val report =
          coordinator.runRoutineManually(draft) { activeId ->
            runningActionIdState.value = activeId
          }
        bannerMessageState.value = appContext.getString(R.string.msg_test_completed, report.summary)
      } finally {
        runningActionIdState.value = null
        isTestingDraftState.value = false
      }
    }
  }

  fun testDraftExitRoutine() {
    val draft = draftRoutineState.value
    if (isTestingDraftState.value) return
    val plannedExit = com.example.engine.RoutineRevertPlanner.buildExitActionList(draft, null)
    if (plannedExit.isEmpty()) {
      bannerMessageState.value = appContext.getString(R.string.msg_no_exit_action_test)
      return
    }
    viewModelScope.launch {
      isTestingDraftState.value = true
      try {
        val report =
          coordinator.runRoutineExitManually(draft) { activeId ->
            runningActionIdState.value = activeId
          }
        bannerMessageState.value =
          if (report.success) {
            appContext.getString(R.string.msg_exit_test_completed, report.summary)
          } else {
            report.summary
          }
      } finally {
        runningActionIdState.value = null
        isTestingDraftState.value = false
      }
    }
  }

  fun runRoutineNow(routine: Routine) {
    viewModelScope.launch {
      val report = coordinator.runRoutineManually(routine)
      bannerMessageState.value =
        appContext.getString(R.string.msg_routine_run_result, routine.name, report.summary)
    }
  }

  fun toggleRoutineEnabled(routine: Routine) {
    viewModelScope.launch { repository.setRoutineEnabled(routine.id, !routine.isEnabled) }
  }

  fun deleteRoutine(routine: Routine) {
    viewModelScope.launch {
      repository.deleteRoutine(routine.id)
      bannerMessageState.value = appContext.getString(R.string.msg_routine_deleted, routine.name)
    }
  }

  fun toggleBackgroundEngine(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setEngineEnabled(enabled)
      coordinator.setBackgroundEngineEnabled(enabled)
      bannerMessageState.value =
        appContext.getString(
          if (enabled) R.string.msg_engine_enabled else R.string.msg_engine_disabled
        )
    }
  }

  fun evaluateConditionsNow() {
    viewModelScope.launch {
      refreshTelemetry()
      val count =
        coordinator.evaluateAllRoutines(
          appContext.getString(R.string.src_manual_check),
          forceFireIfMatched = true,
        )
      bannerMessageState.value =
        if (count > 0) {
          appContext.resources.getQuantityString(R.plurals.plural_eval_triggered, count, count)
        } else {
          appContext.getString(R.string.msg_eval_none)
        }
    }
  }

  fun clearLogs() {
    viewModelScope.launch {
      repository.clearLogs()
      bannerMessageState.value = appContext.getString(R.string.msg_logs_cleared)
    }
  }

  fun exportRoutinesJson(): String = RoutineJsonCodec.exportRoutines(uiState.value.routines)

  fun importRoutinesJson(json: String) {
    val parsed = RoutineJsonCodec.importRoutines(json)
    if (parsed.isEmpty()) {
      bannerMessageState.value = appContext.getString(R.string.msg_invalid_json)
      return
    }
    viewModelScope.launch {
      repository.importRoutines(parsed)
      bannerMessageState.value =
        appContext.resources.getQuantityString(
          R.plurals.plural_imported_count,
          parsed.size,
          parsed.size,
        )
    }
  }

  @SuppressLint("MissingPermission")
  fun captureCurrentLocationForTrigger(triggerId: String) {
    if (!telemetryMonitor.hasLocationPermission()) {
      bannerMessageState.value = appContext.getString(R.string.msg_need_location_perm)
      return
    }
    val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
      bannerMessageState.value = appContext.getString(R.string.msg_location_unavailable)
      return
    }
    isCapturingLocationState.value = true
    val provider =
      when {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> null
      }
    if (provider == null) {
      isCapturingLocationState.value = false
      bannerMessageState.value = appContext.getString(R.string.msg_enable_gps)
      return
    }

    val applyLocation: (Location?) -> Unit = { loc ->
      isCapturingLocationState.value = false
      if (loc != null) {
        val currentTrigger = draftRoutineState.value.triggers.firstOrNull { it.id == triggerId }
        if (currentTrigger != null) {
          updateTriggerBlock(
            currentTrigger.copy(latitude = loc.latitude, longitude = loc.longitude)
          )
        }
        refreshTelemetry()
        bannerMessageState.value =
          appContext.getString(
            R.string.msg_coords_set,
            "%.4f".format(loc.latitude),
            "%.4f".format(loc.longitude),
          )
      } else {
        bannerMessageState.value = appContext.getString(R.string.msg_gps_retry)
      }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      lm.getCurrentLocation(
        provider,
        CancellationSignal(),
        appContext.mainExecutor,
      ) { location ->
        if (location != null) {
          applyLocation(location)
        } else {
          applyLocation(lm.getLastKnownLocation(provider))
        }
      }
    } else {
      @Suppress("DEPRECATION")
      lm.requestSingleUpdate(
        provider,
        object : LocationListener {
          override fun onLocationChanged(location: Location) {
            applyLocation(location)
          }
        },
        Looper.getMainLooper(),
      )
    }
  }
}
