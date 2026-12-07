package com.rachosol.hypertask.service

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import java.lang.ref.WeakReference

/**
 * Transparent single-instance trampoline Activity declared with `showWhenLocked="true"` and
 * `turnScreenOn="true"`.
 *
 * When the phone is locked or screen-off, HyperOS suppresses `ACTION_CLICK` and prevents
 * `com.android.settings` from coming above Keyguard if started directly from a background service.
 * Launching this trampoline first wakes the display, raises our window over Keyguard, waits 350 ms,
 * launches HyperOS `TetherSettingsActivity`, and finishes automatically once
 * [HyperTaskAccessibilityService] completes the Hotspot toggle.
 */
class LockscreenTrampolineActivity : Activity() {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var wakeLock: PowerManager.WakeLock? = null

  private val launchSettingsRunnable = Runnable {
    val opened = launchTetherSettings(this)
    if (!opened) {
      HotspotAutomationBridge.cancelPending()
      finishNoAnimation()
    } else {
      HyperTaskAccessibilityService.instance?.startPollingForPendingRequest()
    }
  }

  private val safetyFinishRunnable = Runnable {
    finishNoAnimation()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    activeRef = WeakReference(this)
    applyLockscreenWindowFlags()
    acquireTrampolineWakeLock()
    scheduleLaunchAndSafetyFinish()
  }

  override fun onNewIntent(intent: Intent?) {
    super.onNewIntent(intent)
    activeRef = WeakReference(this)
    applyLockscreenWindowFlags()
    acquireTrampolineWakeLock()
    scheduleLaunchAndSafetyFinish()
  }

  private fun applyLockscreenWindowFlags() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
      )
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  private fun acquireTrampolineWakeLock() {
    releaseWakeLock()
    val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
    wakeLock =
      runCatching {
          @Suppress("DEPRECATION")
          val lock =
            powerManager.newWakeLock(
              PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
              WAKE_LOCK_TAG,
            )
          lock.setReferenceCounted(false)
          lock.acquire(TRAMPOLINE_WAKE_LOCK_MS)
          lock
        }
        .getOrElse {
          runCatching {
              val partial = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
              partial.setReferenceCounted(false)
              partial.acquire(TRAMPOLINE_WAKE_LOCK_MS)
              partial
            }
            .getOrNull()
        }
  }

  private fun scheduleLaunchAndSafetyFinish() {
    mainHandler.removeCallbacks(launchSettingsRunnable)
    mainHandler.removeCallbacks(safetyFinishRunnable)
    mainHandler.postDelayed(launchSettingsRunnable, TRAMPOLINE_LAUNCH_DELAY_MS)
    mainHandler.postDelayed(safetyFinishRunnable, SAFETY_FINISH_TIMEOUT_MS)
  }

  private fun finishNoAnimation() {
    if (!isFinishing && !isDestroyed) {
      finish()
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
      } else {
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
      }
    }
  }

  private fun releaseWakeLock() {
    val lock = wakeLock
    wakeLock = null
    if (lock != null) {
      runCatching {
        if (lock.isHeld) {
          lock.release()
        }
      }
    }
  }

  override fun onDestroy() {
    mainHandler.removeCallbacksAndMessages(null)
    releaseWakeLock()
    if (activeRef?.get() === this) {
      activeRef = null
    }
    super.onDestroy()
  }

  companion object {
    const val WAKE_LOCK_TAG = "HyperTask:LockscreenTrampolineWakeLock"
    const val TRAMPOLINE_LAUNCH_DELAY_MS = 350L
    const val TRAMPOLINE_WAKE_LOCK_MS = 5_000L
    const val SAFETY_FINISH_TIMEOUT_MS = 5_000L

    @Volatile private var activeRef: WeakReference<LockscreenTrampolineActivity>? = null

    fun createLaunchIntent(context: Context): Intent =
      Intent(context.applicationContext, LockscreenTrampolineActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
      }

    fun launchTetherSettings(context: Context): Boolean {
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
      return runCatching {
          context.startActivity(hyperOsTetherIntent)
          true
        }
        .getOrDefault(false) ||
        runCatching {
            context.startActivity(legacyTetherIntent)
            true
          }
          .getOrDefault(false) ||
        runCatching {
            context.startActivity(fallbackIntent)
            true
          }
          .getOrDefault(false)
    }

    fun finishSafely() {
      val activity = activeRef?.get() ?: return
      Handler(Looper.getMainLooper()).post { activity.finishNoAnimation() }
    }
  }
}
