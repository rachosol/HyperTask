package com.example.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.HyperTaskApp
import com.example.MainActivity
import com.example.R
import com.example.data.EnginePreferences
import com.example.data.RoutineRepository
import com.example.model.ExecutionLog
import com.example.model.Routine
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object NotificationChannels {
  const val CHANNEL_ENGINE = "hypertask_engine_v2"
  private const val LEGACY_CHANNEL_ENGINE = "hypertask_engine"
  const val CHANNEL_ALERTS = "hypertask_alerts"

  fun ensureCreated(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      // Replace legacy IMPORTANCE_LOW channel so HyperOS memory manager does not purge the ongoing notification
      runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ENGINE) }
      val engineChannel =
        NotificationChannel(
            CHANNEL_ENGINE,
            context.getString(R.string.engine_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
          )
          .apply {
            description = context.getString(R.string.engine_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          }
      val alertsChannel =
        NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.alerts_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply { description = context.getString(R.string.alerts_channel_desc) }
      nm.createNotificationChannels(listOf(engineChannel, alertsChannel))
    }
  }
}

class AutomationCoordinator(
  private val context: Context,
  private val repository: RoutineRepository,
  private val telemetryMonitor: DeviceTelemetryMonitor,
  private val actionExecutor: ActionExecutor,
  private val preferences: EnginePreferences,
) {
  private val evalMutex = Mutex()
  private val hydratedFromDisk = AtomicBoolean(false)
  private val activeMatchedRoutines = ConcurrentHashMap<String, Boolean>()
  private val routineSnapshots = ConcurrentHashMap<String, RoutineStateSnapshot>()
  private val lastFiredAt = ConcurrentHashMap<String, Long>()

  private val routineLookup: suspend (String) -> Routine? = { id ->
    repository.getRoutineById(id)
  }

  fun isRoutineCurrentlyMatched(routineId: String): Boolean =
    activeMatchedRoutines[routineId] == true

  private suspend fun ensureHydrated() {
    if (hydratedFromDisk.compareAndSet(false, true)) {
      val persisted = runCatching { preferences.getActiveMatchedRoutineIds() }.getOrDefault(emptySet())
      for (id in persisted) {
        activeMatchedRoutines[id] = true
      }
    }
  }

  private suspend fun persistMatchedRoutines() {
    val activeIds = activeMatchedRoutines.entries.filter { it.value }.map { it.key }.toSet()
    runCatching { preferences.setActiveMatchedRoutineIds(activeIds) }
  }

  suspend fun evaluateAllRoutines(source: String, forceFireIfMatched: Boolean = false): Int =
    evalMutex.withLock {
      ensureHydrated()

      val telemetry = telemetryMonitor.readTelemetrySnapshot()
      val btAudio = telemetryMonitor.isAnyBluetoothAudioConnected()
      val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
      val screenOn = pm?.isInteractive ?: true
      val routines = repository.getEnabledRoutines()
      val enabledIds = routines.map { it.id }.toSet()

      // Drop stale active flags for disabled or deleted routines
      val pruned = activeMatchedRoutines.keys.retainAll(enabledIds)
      routineSnapshots.keys.retainAll(enabledIds)

      val now = System.currentTimeMillis()
      var executedCount = 0
      var stateChanged = pruned

      for (routine in routines) {
        val matched = ConditionEvaluator.evaluateRoutine(routine, telemetry, btAudio, screenOn)
        val wasMatched = activeMatchedRoutines[routine.id] == true

        if (matched) {
          val cooldownOk = (now - (lastFiredAt[routine.id] ?: 0L)) > 45_000L
          val shouldFireEntry = (!wasMatched && cooldownOk) || forceFireIfMatched

          if (shouldFireEntry) {
            if (!wasMatched || !routineSnapshots.containsKey(routine.id)) {
              routineSnapshots[routine.id] = actionExecutor.captureDeviceSnapshot()
            }
            activeMatchedRoutines[routine.id] = true
            stateChanged = true
            lastFiredAt[routine.id] = now

            val report =
              actionExecutor.executeRoutine(
                routine = routine,
                allowUiIntents = false,
                routineLookup = routineLookup,
              )
            repository.markRoutineExecuted(routine.id, now)
            repository.addExecutionLog(
              ExecutionLog(
                routineId = routine.id,
                routineName = routine.name,
                triggerSource = source,
                summary = report.summary,
                success = report.success,
                executedAt = now,
              )
            )
            executedCount++
          }
        } else if (wasMatched) {
          // Transition TRUE -> FALSE: exit routine, auto-revert reversible actions, and run custom exitActions
          activeMatchedRoutines[routine.id] = false
          stateChanged = true
          val snapshot = routineSnapshots.remove(routine.id)
          val hasContinuousTrigger = routine.triggers.any { it.type.isContinuousState }
          val effectiveRoutine =
            if (hasContinuousTrigger) routine else routine.copy(revertOnExit = false)
          val exitActions = RoutineRevertPlanner.buildExitActionList(effectiveRoutine, snapshot)

          if (exitActions.isNotEmpty()) {
            val report =
              actionExecutor.executeActionList(
                routineId = routine.id,
                actions = exitActions,
                allowUiIntents = false,
                routineLookup = routineLookup,
              )
            repository.addExecutionLog(
              ExecutionLog(
                routineId = routine.id,
                routineName = routine.name,
                triggerSource = context.getString(R.string.src_exit_prefix, source),
                summary = report.summary,
                success = report.success,
                executedAt = now,
              )
            )
            executedCount++
          }
        }
      }

      if (stateChanged) {
        persistMatchedRoutines()
      }
      preferences.updateLastEvaluated(now)
      executedCount
    }

  suspend fun runRoutineManually(
    routine: Routine,
    onStepRunning: ((String?) -> Unit)? = null,
  ): ExecutionReport {
    routineSnapshots[routine.id] = actionExecutor.captureDeviceSnapshot()
    val report =
      actionExecutor.executeRoutine(
        routine = routine,
        allowUiIntents = true,
        onStepRunning = onStepRunning,
        routineLookup = routineLookup,
      )
    val now = System.currentTimeMillis()
    repository.markRoutineExecuted(routine.id, now)
    repository.addExecutionLog(
      ExecutionLog(
        routineId = routine.id,
        routineName = routine.name,
        triggerSource = context.getString(R.string.src_manual),
        summary = report.summary,
        success = report.success,
        executedAt = now,
      )
    )
    return report
  }

  suspend fun runRoutineExitManually(
    routine: Routine,
    onStepRunning: ((String?) -> Unit)? = null,
  ): ExecutionReport {
    val snapshot = routineSnapshots[routine.id]
    val exitActions = RoutineRevertPlanner.buildExitActionList(routine, snapshot)
    if (exitActions.isEmpty()) {
      return ExecutionReport(false, context.getString(R.string.exec_no_exit_actions))
    }
    val report =
      actionExecutor.executeActionList(
        routineId = routine.id,
        actions = exitActions,
        allowUiIntents = true,
        onStepRunning = onStepRunning,
        routineLookup = routineLookup,
      )
    routineSnapshots.remove(routine.id)
    val now = System.currentTimeMillis()
    repository.addExecutionLog(
      ExecutionLog(
        routineId = routine.id,
        routineName = routine.name,
        triggerSource = context.getString(R.string.src_manual_exit),
        summary = report.summary,
        success = report.success,
        executedAt = now,
      )
    )
    return report
  }

  fun setBackgroundEngineEnabled(enabled: Boolean) {
    AutomationMonitorService.isEngineDesired = enabled
    val intent = Intent(context, AutomationMonitorService::class.java)
    if (enabled) {
      ContextCompat.startForegroundService(context, intent)
      EngineResurrectionScheduler.schedulePeriodicKeepAlive(context)
    } else {
      EngineResurrectionScheduler.cancelRestartAlarm(context)
      EngineResurrectionScheduler.cancelPeriodicKeepAlive(context)
      context.stopService(intent)
    }
  }
}

class AutomationMonitorService : Service() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var tickerJob: Job? = null
  private var notificationObserverJob: Job? = null
  @Volatile private var lastNotifiedRoutineCount: Int = -1

  private val dynamicReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        val safeIntent = intent ?: return
        val actionName = safeIntent.action ?: return
        val isBtLinkEvent = isBluetoothLinkAction(actionName)
        if (isBtLinkEvent || actionName == BluetoothAdapter.ACTION_STATE_CHANGED) {
          BluetoothConnectionTracker.onBluetoothBroadcast(this@AutomationMonitorService, safeIntent)
        }

        val label =
          when (actionName) {
            BluetoothDevice.ACTION_ACL_CONNECTED ->
              getString(R.string.src_event_prefix, "ACL_CONNECTED")
            BluetoothDevice.ACTION_ACL_DISCONNECTED ->
              getString(R.string.src_event_prefix, "ACL_DISCONNECTED")
            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED ->
              getString(R.string.src_event_prefix, "A2DP_STATE")
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED ->
              getString(R.string.src_event_prefix, "HEADSET_STATE")
            BluetoothAdapter.ACTION_STATE_CHANGED ->
              getString(R.string.src_event_prefix, "BT_ADAPTER")
            Intent.ACTION_POWER_CONNECTED -> getString(R.string.src_charger_on)
            Intent.ACTION_POWER_DISCONNECTED -> getString(R.string.src_charger_off)
            Intent.ACTION_BATTERY_CHANGED -> getString(R.string.src_battery_change)
            Intent.ACTION_SCREEN_ON -> getString(R.string.src_screen_on)
            Intent.ACTION_SCREEN_OFF -> getString(R.string.src_screen_off)
            Intent.ACTION_USER_PRESENT -> getString(R.string.src_screen_unlocked)
            AudioManager.ACTION_HEADSET_PLUG -> getString(R.string.src_headset_event)
            Intent.ACTION_AIRPLANE_MODE_CHANGED -> getString(R.string.src_airplane_event)
            else -> getString(R.string.src_system_event)
          }

        scope.launch {
          // Wait 500 ms on Bluetooth link events so BluetoothManager/Profile reflects the new state
          if (isBtLinkEvent) {
            delay(BLUETOOTH_STABILIZE_DELAY_MS)
          }
          (application as? HyperTaskApp)?.container?.coordinator?.evaluateAllRoutines(label)
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    isServiceRunning = true
    isEngineDesired = true
    NotificationChannels.ensureCreated(this)
    BluetoothConnectionTracker.ensureInitialized(this)

    // Promote to foreground immediately in onCreate so HyperOS never freezes or kills the process
    promoteToForeground(activeRoutineCount = 0)

    val filter =
      IntentFilter().apply {
        addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
        addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        addAction(Intent.ACTION_POWER_CONNECTED)
        addAction(Intent.ACTION_POWER_DISCONNECTED)
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_USER_PRESENT)
        addAction(AudioManager.ACTION_HEADSET_PLUG)
        addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
      }
    ContextCompat.registerReceiver(
      this,
      dynamicReceiver,
      filter,
      ContextCompat.RECEIVER_EXPORTED,
    )
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    isServiceRunning = true
    isEngineDesired = true
    val container = (application as? HyperTaskApp)?.container
    NotificationChannels.ensureCreated(this)
    BluetoothConnectionTracker.ensureInitialized(this)
    EngineResurrectionScheduler.schedulePeriodicKeepAlive(this)

    // Always call startForeground() inside onStartCommand with live routine count
    promoteToForeground(activeRoutineCount = lastNotifiedRoutineCount.coerceAtLeast(0))

    notificationObserverJob?.cancel()
    notificationObserverJob =
      scope.launch {
        container?.repository?.routines?.collect { routines ->
          val enabledCount = routines.count { it.isEnabled }
          if (enabledCount != lastNotifiedRoutineCount) {
            lastNotifiedRoutineCount = enabledCount
            updateForegroundNotification(enabledCount)
          }
        }
      }

    // 15-second lightweight watchdog loop (HyperOS anti-sleep / delayed-broadcast fallback)
    tickerJob?.cancel()
    tickerJob =
      scope.launch {
        val initialCount =
          runCatching { container?.repository?.getEnabledRoutines()?.size ?: 0 }.getOrDefault(0)
        if (initialCount != lastNotifiedRoutineCount) {
          lastNotifiedRoutineCount = initialCount
          updateForegroundNotification(initialCount)
        }
        while (isActive) {
          container?.coordinator?.evaluateAllRoutines(getString(R.string.src_auto_eval))
          delay(WATCHDOG_INTERVAL_MS)
        }
      }
    return START_STICKY
  }

  private fun promoteToForeground(activeRoutineCount: Int) {
    val notification = buildEngineNotification(activeRoutineCount)
    val fgsTypes = computeAllowedForegroundServiceTypes()
    runCatching {
        ServiceCompat.startForeground(this, ENGINE_NOTIFICATION_ID, notification, fgsTypes)
      }
      .onFailure {
        // Fallback to pure dataSync if OEM restricts optional types before permission grant
        runCatching {
          ServiceCompat.startForeground(
            this,
            ENGINE_NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
          )
        }
      }
  }

  private fun updateForegroundNotification(activeRoutineCount: Int) {
    val notification = buildEngineNotification(activeRoutineCount)
    runCatching {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      nm?.notify(ENGINE_NOTIFICATION_ID, notification)
    }
  }

  private fun computeAllowedForegroundServiceTypes(): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0
    val monitor = (application as? HyperTaskApp)?.container?.telemetryMonitor
      ?: DeviceTelemetryMonitor(this)
    var types = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      if (monitor.hasBluetoothPermission()) {
        types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
      }
      if (monitor.hasLocationPermission()) {
        types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
      }
    }
    return types
  }

  private fun buildEngineNotification(activeRoutineCount: Int): Notification {
    val launchIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        this,
        7001,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val contentText =
      resources.getQuantityString(
        R.plurals.plural_engine_notification_text,
        activeRoutineCount,
        activeRoutineCount,
      )
    return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ENGINE)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(getString(R.string.engine_notification_title))
      .setContentText(contentText)
      .setOngoing(true)
      .setAutoCancel(false)
      .setSilent(true)
      .setOnlyAlertOnce(true)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
      .setContentIntent(pendingIntent)
      .build()
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    super.onTaskRemoved(rootIntent)
    if (isEngineDesired) {
      EngineResurrectionScheduler.scheduleExactRestartAlarm(
        applicationContext,
        EngineResurrectionScheduler.RESTART_ALARM_DELAY_MS,
      )
      EngineResurrectionScheduler.schedulePeriodicKeepAlive(applicationContext)
    }
  }

  override fun onDestroy() {
    isServiceRunning = false
    runCatching { unregisterReceiver(dynamicReceiver) }
    notificationObserverJob?.cancel()
    tickerJob?.cancel()
    scope.cancel()
    if (isEngineDesired) {
      EngineResurrectionScheduler.scheduleExactRestartAlarm(
        applicationContext,
        EngineResurrectionScheduler.RESTART_ALARM_DELAY_MS,
      )
    }
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val ENGINE_NOTIFICATION_ID = 7001
    const val WATCHDOG_INTERVAL_MS = 15_000L
    const val BLUETOOTH_STABILIZE_DELAY_MS = 500L

    @Volatile
    var isServiceRunning: Boolean = false
      internal set

    @Volatile
    var isEngineDesired: Boolean = false
      internal set

    fun isBluetoothLinkAction(action: String?): Boolean =
      action == BluetoothDevice.ACTION_ACL_CONNECTED ||
        action == BluetoothDevice.ACTION_ACL_DISCONNECTED ||
        action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED ||
        action == BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED
  }
}

class SystemEventReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext as? HyperTaskApp ?: return
    val action = intent.action ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (action) {
          Intent.ACTION_MY_PACKAGE_REPLACED,
          Intent.ACTION_BOOT_COMPLETED -> {
            AccessibilityWatchdog.ensureAccessibilityServiceAlive(app)
            BluetoothConnectionTracker.ensureInitialized(app)
            val engineWasEnabled =
              runCatching { app.container.preferences.isEngineEnabledOnce() }.getOrDefault(false)
            if (engineWasEnabled) {
              app.container.coordinator.setBackgroundEngineEnabled(true)
            }
          }
          else -> {
            val isBtLinkEvent = AutomationMonitorService.isBluetoothLinkAction(action)
            if (isBtLinkEvent || action == BluetoothAdapter.ACTION_STATE_CHANGED) {
              BluetoothConnectionTracker.onBluetoothBroadcast(app, intent)
            }
            if (isBtLinkEvent) {
              delay(AutomationMonitorService.BLUETOOTH_STABILIZE_DELAY_MS)
            }
            val eventLabel =
              when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> "ACL_CONNECTED"
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> "ACL_DISCONNECTED"
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> "A2DP_STATE"
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> "HEADSET_STATE"
                else -> action.substringAfterLast('.')
              }
            app.container.coordinator.evaluateAllRoutines(
              context.getString(R.string.src_event_prefix, eventLabel)
            )
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
