package com.example.engine

import android.content.Context
import android.provider.Settings
import com.rachosol.hypertask.service.HyperTaskAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class AccessibilityHealthState {
  CONNECTED,
  FROZEN,
  DISABLED,
}

data class AccessibilityStatusSnapshot(
  val health: AccessibilityHealthState = AccessibilityHealthState.DISABLED,
  val isRunningInMemory: Boolean = false,
  val isEnabledInSettings: Boolean = false,
  val hasWriteSecureSettings: Boolean = false,
)

/**
 * Monitors and self-heals HyperTaskAccessibilityService on HyperOS/Xiaomi devices.
 *
 * When an APK update is installed over an existing version on HyperOS, Android often leaves the
 * Accessibility toggle visually ON in Settings.Secure while leaving the service binder frozen
 * (`instance == null`). Using WRITE_SECURE_SETTINGS, this watchdog performs a clean unregister ->
 * 250ms delay -> re-register cycle while preserving all other active accessibility services.
 */
object AccessibilityWatchdog {
  const val RESTART_DELAY_MS = 250L
  private const val REBIND_WAIT_TIMEOUT_MS = 1_200L
  private const val REBIND_POLL_STEP_MS = 80L

  private val restartMutex = Mutex()

  fun resolveHealthState(
    isRunningInMemory: Boolean,
    isEnabledInSettings: Boolean,
  ): AccessibilityHealthState =
    when {
      isRunningInMemory -> AccessibilityHealthState.CONNECTED
      isEnabledInSettings -> AccessibilityHealthState.FROZEN
      else -> AccessibilityHealthState.DISABLED
    }

  fun inspectStatus(context: Context): AccessibilityStatusSnapshot {
    val adbManager = AdbPrivilegeManager(context.applicationContext)
    val running = HyperTaskAccessibilityService.isRunning
    val enabledInSettings = adbManager.isAccessibilityServiceEnabled()
    val hasWriteSecure = adbManager.hasWriteSecureSettings()
    return AccessibilityStatusSnapshot(
      health = resolveHealthState(isRunningInMemory = running, isEnabledInSettings = enabledInSettings),
      isRunningInMemory = running,
      isEnabledInSettings = enabledInSettings,
      hasWriteSecureSettings = hasWriteSecure,
    )
  }

  /**
   * Removes HyperTaskAccessibilityService (both short and full component formats) from
   * Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES while strictly preserving all other services.
   */
  fun removeAccessibilityService(
    existing: String?,
    serviceShort: String = AdbPrivilegeManager.ACCESSIBILITY_SERVICE_SHORT,
    serviceFull: String = AdbPrivilegeManager.ACCESSIBILITY_SERVICE_FULL,
  ): String {
    return existing
      .orEmpty()
      .split(':')
      .map { it.trim() }
      .filter { entry ->
        entry.isNotEmpty() &&
          !entry.equals(serviceShort, ignoreCase = true) &&
          !entry.equals(serviceFull, ignoreCase = true)
      }
      .distinct()
      .joinToString(":")
  }

  /**
   * Verifies that HyperTaskAccessibilityService is live in memory (`isRunning == true`).
   * If WRITE_SECURE_SETTINGS is granted and the service is not running (or `forceRestart == true`),
   * removes the service entry temporarily, waits 250 ms, and re-adds it with
   * ACCESSIBILITY_ENABLED = 1 so Android/HyperOS cleanly rebinds the service process.
   */
  suspend fun ensureAccessibilityServiceAlive(
    context: Context,
    forceRestart: Boolean = false,
  ): Boolean {
    if (!forceRestart && HyperTaskAccessibilityService.isRunning) {
      return true
    }

    val appContext = context.applicationContext
    val adbManager = AdbPrivilegeManager(appContext)
    if (!adbManager.hasWriteSecureSettings()) {
      return HyperTaskAccessibilityService.isRunning
    }

    return restartMutex.withLock {
      if (!forceRestart && HyperTaskAccessibilityService.isRunning) {
        return@withLock true
      }

      val restarted =
        withContext(Dispatchers.IO) {
          runCatching {
              val cr = appContext.contentResolver
              val existing =
                Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
              val withoutSelf = removeAccessibilityService(existing)

              // Step 1: Temporarily remove HyperTask from ENABLED_ACCESSIBILITY_SERVICES
              Settings.Secure.putString(
                cr,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                withoutSelf,
              )
              if (withoutSelf.isEmpty()) {
                Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
              }

              withoutSelf
            }
            .getOrNull()
        } ?: return@withLock HyperTaskAccessibilityService.isRunning

      // Step 2: Wait 250 ms for AccessibilityManagerService to tear down the stale binder
      delay(RESTART_DELAY_MS)

      // Step 3: Re-register HyperTask (preserving all other services) + ACCESSIBILITY_ENABLED = 1
      val reRegistered =
        withContext(Dispatchers.IO) {
          runCatching {
              val cr = appContext.contentResolver
              val latest =
                Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                  ?: restarted
              val merged = AdbPrivilegeManager.mergeEnabledAccessibilityServices(latest)
              val wroteServices =
                Settings.Secure.putString(
                  cr,
                  Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                  merged,
                )
              val wroteFlag = Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
              wroteServices && wroteFlag
            }
            .getOrDefault(false)
        }

      if (!reRegistered) {
        return@withLock HyperTaskAccessibilityService.isRunning
      }

      // Step 4: Briefly wait for onServiceConnected() to bind in memory
      var waited = 0L
      while (!HyperTaskAccessibilityService.isRunning && waited < REBIND_WAIT_TIMEOUT_MS) {
        delay(REBIND_POLL_STEP_MS)
        waited += REBIND_POLL_STEP_MS
      }
      HyperTaskAccessibilityService.isRunning
    }
  }

  suspend fun restartAccessibilityService(context: Context): Boolean =
    ensureAccessibilityServiceAlive(context = context, forceRestart = true)
}
