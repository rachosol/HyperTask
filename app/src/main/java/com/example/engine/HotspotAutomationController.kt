package com.example.engine

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import com.example.R
import com.example.model.ToggleMode
import com.rachosol.hypertask.service.HotspotAutomationBridge
import com.rachosol.hypertask.service.HotspotAutomationOutcome
import com.rachosol.hypertask.service.HyperTaskAccessibilityService
import com.rachosol.hypertask.service.LockscreenTrampolineActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Coordinates Portable Hotspot activation and deactivation via HyperOS TetherSettings +
 * [HyperTaskAccessibilityService].
 *
 * When the device is locked ([KeyguardManager.isKeyguardLocked]) or the display is off
 * (`!PowerManager.isInteractive`), routes through [LockscreenTrampolineActivity] (which wakes the
 * screen above Keyguard and waits 350 ms before launching TetherSettings) alongside a temporary
 * WakeLock that is always released upon completion.
 */
class HotspotAutomationController(
  private val context: Context,
  private val adbPrivilegeManager: AdbPrivilegeManager,
) {

  /**
   * Unified Hotspot execution path used identically by entry actions (`enable = true`),
   * automatic ON EXIT reversions / Simulate Exit (`enable = false`), and toggle blocks (`enable = null`).
   */
  suspend fun toggleHotspot(enable: Boolean?, allowUiIntents: Boolean): String {
    val mode =
      when (enable) {
        true -> ToggleMode.ON
        false -> ToggleMode.OFF
        null -> ToggleMode.TOGGLE
      }

    // Auto-heal frozen AccessibilityService (e.g. after APK update or reboot) before acting
    val serviceAlive = AccessibilityWatchdog.ensureAccessibilityServiceAlive(context)
    val adbReady = adbPrivilegeManager.hasWriteSecureSettings()
    val canUseAccessibility =
      serviceAlive ||
        HyperTaskAccessibilityService.isRunning ||
        adbReady ||
        adbPrivilegeManager.isAccessibilityServiceEnabled()

    if (!allowUiIntents && !canUseAccessibility) {
      return context.getString(
        R.string.exec_panel_bg_skipped,
        context.getString(R.string.panel_hotspot),
      )
    }

    val powerManager =
      context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val keyguardManager =
      context.applicationContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val needsLockscreenTrampoline = shouldUseLockscreenTrampoline(powerManager, keyguardManager)
    val wakeLockTimeout =
      if (needsLockscreenTrampoline) LOCKED_WAKE_LOCK_TIMEOUT_MS else WAKE_LOCK_TIMEOUT_MS
    val wakeLock = acquireTemporaryScreenWakeLock(powerManager, wakeLockTimeout)

    try {
      val pendingOutcome =
        if (canUseAccessibility) HotspotAutomationBridge.beginRequest(mode) else null

      val opened =
        withContext(Dispatchers.Main.immediate) {
          if (needsLockscreenTrampoline) {
            runCatching {
                context.startActivity(LockscreenTrampolineActivity.createLaunchIntent(context))
                true
              }
              .getOrDefault(false) || LockscreenTrampolineActivity.launchTetherSettings(context)
          } else {
            LockscreenTrampolineActivity.launchTetherSettings(context)
          }
        }

      if (!opened) {
        HotspotAutomationBridge.cancelPending()
        return context.getString(R.string.exec_panel_unsupported)
      }

      if (pendingOutcome != null) {
        // Kick off immediate scan + 300 ms retry polling across rootInActiveWindow & service.windows
        HyperTaskAccessibilityService.instance?.startPollingForPendingRequest()

        val awaitTimeout =
          if (needsLockscreenTrampoline) LOCKED_AWAIT_OUTCOME_TIMEOUT_MS
          else AWAIT_OUTCOME_TIMEOUT_MS
        val outcome = withTimeoutOrNull(awaitTimeout) { pendingOutcome.await() }

        if (outcome == null) {
          HotspotAutomationBridge.cancelPending()
        } else {
          if (
            HyperTaskAccessibilityService.isRunning &&
              (outcome == HotspotAutomationOutcome.CHANGED_ON ||
                outcome == HotspotAutomationOutcome.CHANGED_OFF ||
                outcome == HotspotAutomationOutcome.ALREADY_ON ||
                outcome == HotspotAutomationOutcome.ALREADY_OFF)
          ) {
            // Keep screen awake briefly while the 500 ms delayed GLOBAL_ACTION_BACK closes Settings
            delay(BACK_ACTION_GRACE_MS)
          }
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
    } finally {
      if (needsLockscreenTrampoline) {
        LockscreenTrampolineActivity.finishSafely()
      }
      releaseWakeLockSafely(wakeLock)
    }
  }

  internal fun shouldUseLockscreenTrampoline(
    powerManager: PowerManager?,
    keyguardManager: KeyguardManager?,
  ): Boolean {
    val screenOff = powerManager?.isInteractive == false
    val locked = keyguardManager?.isKeyguardLocked == true
    return screenOff || locked
  }

  /**
   * Acquires a temporary WakeLock that wakes the screen so HyperOS draws TetherSettings
   * even when locked/screen-off. Falls back to [PowerManager.PARTIAL_WAKE_LOCK] if screen wake is denied.
   */
  internal fun acquireTemporaryScreenWakeLock(
    powerManager: PowerManager?,
    timeoutMs: Long = WAKE_LOCK_TIMEOUT_MS,
  ): PowerManager.WakeLock? {
    if (powerManager == null) return null
    val screenWake =
      runCatching {
          @Suppress("DEPRECATION")
          val lock =
            powerManager.newWakeLock(
              PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
              WAKE_LOCK_TAG,
            )
          lock.setReferenceCounted(false)
          lock.acquire(timeoutMs)
          lock
        }
        .getOrNull()
    if (screenWake != null) return screenWake

    return runCatching {
        val partialLock =
          powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
        partialLock.setReferenceCounted(false)
        partialLock.acquire(timeoutMs)
        partialLock
      }
      .getOrNull()
  }

  internal fun releaseWakeLockSafely(wakeLock: PowerManager.WakeLock?) {
    if (wakeLock == null) return
    runCatching {
      if (wakeLock.isHeld) {
        wakeLock.release()
      }
    }
  }

  companion object {
    const val WAKE_LOCK_TAG = "HyperTask:HotspotWakeLock"
    const val WAKE_LOCK_TIMEOUT_MS = 4_000L
    const val LOCKED_WAKE_LOCK_TIMEOUT_MS = 5_000L
    private const val AWAIT_OUTCOME_TIMEOUT_MS = 3_600L
    private const val LOCKED_AWAIT_OUTCOME_TIMEOUT_MS = 4_500L
    private const val BACK_ACTION_GRACE_MS = 550L
  }
}
