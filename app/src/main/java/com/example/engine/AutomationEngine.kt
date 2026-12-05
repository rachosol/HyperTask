package com.example.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.HyperTaskApp
import com.example.R
import com.example.data.EnginePreferences
import com.example.data.RoutineRepository
import com.example.model.ExecutionLog
import com.example.model.Routine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object NotificationChannels {
  const val CHANNEL_ENGINE = "hypertask_engine"
  const val CHANNEL_ALERTS = "hypertask_alerts"

  fun ensureCreated(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val engineChannel =
        NotificationChannel(
            CHANNEL_ENGINE,
            context.getString(R.string.engine_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply { description = context.getString(R.string.engine_channel_desc) }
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
  private val activeMatchedRoutines = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
  private val routineSnapshots = java.util.concurrent.ConcurrentHashMap<String, RoutineStateSnapshot>()
  private val lastFiredAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

  private val routineLookup: suspend (String) -> Routine? = { id ->
    repository.getRoutineById(id)
  }

  fun isRoutineCurrentlyMatched(routineId: String): Boolean =
    activeMatchedRoutines[routineId] == true

  suspend fun evaluateAllRoutines(source: String, forceFireIfMatched: Boolean = false): Int {
    val telemetry = telemetryMonitor.readTelemetrySnapshot()
    val btAudio = telemetryMonitor.isAnyBluetoothAudioConnected()
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val screenOn = pm?.isInteractive ?: true
    val routines = repository.getEnabledRoutines()
    val enabledIds = routines.map { it.id }.toSet()

    // Drop stale active flags for disabled or deleted routines
    activeMatchedRoutines.keys.retainAll(enabledIds)
    routineSnapshots.keys.retainAll(enabledIds)

    val now = System.currentTimeMillis()
    var executedCount = 0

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
    preferences.updateLastEvaluated(now)
    return executedCount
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
    val intent = Intent(context, AutomationMonitorService::class.java)
    if (enabled) {
      ContextCompat.startForegroundService(context, intent)
    } else {
      context.stopService(intent)
    }
  }
}

class AutomationMonitorService : Service() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var tickerJob: Job? = null

  private val dynamicReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        val actionName = intent?.action ?: return
        val label =
          when (actionName) {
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
          (application as? HyperTaskApp)?.container?.coordinator?.evaluateAllRoutines(label)
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    NotificationChannels.ensureCreated(this)
    val filter =
      IntentFilter().apply {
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
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val container = (application as? HyperTaskApp)?.container
    val notification =
      NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ENGINE)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(getString(R.string.engine_notification_title))
        .setContentText(getString(R.string.engine_notification_text))
        .setOngoing(true)
        .setSilent(true)
        .build()

    startForeground(7001, notification)

    tickerJob?.cancel()
    tickerJob =
      scope.launch {
        while (isActive) {
          container?.coordinator?.evaluateAllRoutines(getString(R.string.src_auto_eval))
          delay(20_000L)
        }
      }
    return START_STICKY
  }

  override fun onDestroy() {
    runCatching { unregisterReceiver(dynamicReceiver) }
    tickerJob?.cancel()
    scope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}

class SystemEventReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext as? HyperTaskApp ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (intent.action) {
          Intent.ACTION_MY_PACKAGE_REPLACED,
          Intent.ACTION_BOOT_COMPLETED -> {
            AccessibilityWatchdog.ensureAccessibilityServiceAlive(app)
            val enabled = app.container.repository.getEnabledRoutines().isNotEmpty()
            if (enabled) {
              app.container.coordinator.setBackgroundEngineEnabled(true)
            }
          }
          else -> {
            val eventName = intent.action?.substringAfterLast('.').orEmpty()
            app.container.coordinator.evaluateAllRoutines(
              context.getString(R.string.src_event_prefix, eventName)
            )
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
