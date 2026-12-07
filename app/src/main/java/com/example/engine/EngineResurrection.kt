package com.example.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.HyperTaskApp
import com.example.R
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Coordinates multi-layer resurrection for [AutomationMonitorService] on aggressive OEMs like
 * Xiaomi HyperOS:
 * 1. Exact +1s [AlarmManager] wake-up when swiped from Recents (`onTaskRemoved`).
 * 2. Periodic 15-minute [WorkManager] keep-alive worker.
 * 3. Active watchdog anchoring inside [com.rachosol.hypertask.service.HyperTaskAccessibilityService].
 */
object EngineResurrectionScheduler {
  const val ACTION_RESURRECT_ENGINE = "com.rachosol.hypertask.action.RESURRECT_ENGINE"
  const val UNIQUE_KEEPALIVE_WORK_NAME = "hypertask_engine_keepalive"
  const val RESTART_ALARM_REQUEST_CODE = 7011
  const val RESTART_ALARM_DELAY_MS = 1_000L
  const val KEEPALIVE_INTERVAL_MINUTES = 15L

  fun ensureForegroundServiceRunning(context: Context): Boolean {
    if (AutomationMonitorService.isServiceRunning) return true
    val appCtx = context.applicationContext
    val serviceIntent = Intent(appCtx, AutomationMonitorService::class.java)
    return runCatching {
        ContextCompat.startForegroundService(appCtx, serviceIntent)
        true
      }
      .getOrDefault(false)
  }

  /**
   * Schedules a +1 second wake-up alarm via [AlarmManager.setExactAndAllowWhileIdle] (with safe
   * fallback to [AlarmManager.setAndAllowWhileIdle] if Android 12+ exact alarms are not granted).
   */
  fun scheduleExactRestartAlarm(
    context: Context,
    delayMs: Long = RESTART_ALARM_DELAY_MS,
  ): Boolean {
    val appCtx = context.applicationContext
    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    val pendingIntent = buildResurrectPendingIntent(appCtx)
    val triggerAtElapsed = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(500L)

    return runCatching {
        val canUseExact =
          Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canUseExact) {
          alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAtElapsed,
            pendingIntent,
          )
        } else {
          alarmManager.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAtElapsed,
            pendingIntent,
          )
        }
        true
      }
      .getOrElse {
        runCatching {
            alarmManager.setAndAllowWhileIdle(
              AlarmManager.ELAPSED_REALTIME_WAKEUP,
              triggerAtElapsed,
              pendingIntent,
            )
            true
          }
          .getOrDefault(false)
      }
  }

  fun cancelRestartAlarm(context: Context) {
    val appCtx = context.applicationContext
    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    runCatching { alarmManager.cancel(buildResurrectPendingIntent(appCtx)) }
  }

  fun schedulePeriodicKeepAlive(context: Context) {
    runCatching {
      val workRequest =
        PeriodicWorkRequestBuilder<EngineKeepAliveWorker>(
            KEEPALIVE_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
          )
          .build()
      WorkManager.getInstance(context.applicationContext)
        .enqueueUniquePeriodicWork(
          UNIQUE_KEEPALIVE_WORK_NAME,
          ExistingPeriodicWorkPolicy.UPDATE,
          workRequest,
        )
    }
  }

  fun cancelPeriodicKeepAlive(context: Context) {
    runCatching {
      WorkManager.getInstance(context.applicationContext)
        .cancelUniqueWork(UNIQUE_KEEPALIVE_WORK_NAME)
    }
  }

  private fun buildResurrectPendingIntent(context: Context): PendingIntent {
    val intent =
      Intent(context, EngineResurrectionReceiver::class.java).apply {
        action = ACTION_RESURRECT_ENGINE
      }
    return PendingIntent.getBroadcast(
      context,
      RESTART_ALARM_REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}

class EngineResurrectionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val app = context.applicationContext as? HyperTaskApp ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val enabled =
          runCatching { app.container.preferences.isEngineEnabledOnce() }.getOrDefault(false)
        if (enabled) {
          AccessibilityWatchdog.ensureAccessibilityServiceAlive(app)
          EngineResurrectionScheduler.ensureForegroundServiceRunning(app)
          EngineResurrectionScheduler.schedulePeriodicKeepAlive(app)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class EngineKeepAliveWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? HyperTaskApp ?: return Result.success()
    val enabled =
      runCatching { app.container.preferences.isEngineEnabledOnce() }.getOrDefault(false)
    if (!enabled) {
      EngineResurrectionScheduler.cancelPeriodicKeepAlive(app)
      return Result.success()
    }

    AccessibilityWatchdog.ensureAccessibilityServiceAlive(app)
    BluetoothConnectionTracker.ensureInitialized(app)
    if (!AutomationMonitorService.isServiceRunning) {
      EngineResurrectionScheduler.ensureForegroundServiceRunning(app)
    }
    runCatching {
      app.container.coordinator.evaluateAllRoutines(app.getString(R.string.src_auto_eval))
    }
    return Result.success()
  }
}
