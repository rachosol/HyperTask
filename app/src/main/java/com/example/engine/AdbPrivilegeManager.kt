package com.example.engine

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.rachosol.hypertask.service.HyperTaskAccessibilityService

data class AdbPrivilegeStatus(
  val hasWriteSecureSettings: Boolean = false,
  val hasPackageUsageStats: Boolean = false,
  val hasDumpPermission: Boolean = false,
  val isIgnoringBatteryOptimizations: Boolean = false,
  val isAccessibilityActive: Boolean = false,
) {
  val isAdbModeActive: Boolean
    get() = hasWriteSecureSettings

  val grantedCount: Int
    get() =
      listOf(
          hasWriteSecureSettings,
          hasPackageUsageStats,
          hasDumpPermission,
          isIgnoringBatteryOptimizations,
        )
        .count { it }
}

class AdbPrivilegeManager(private val context: Context) {

  fun checkStatus(): AdbPrivilegeStatus {
    val writeSecure = hasWriteSecureSettings()
    return AdbPrivilegeStatus(
      hasWriteSecureSettings = writeSecure,
      hasPackageUsageStats = hasPackageUsageStats(),
      hasDumpPermission = hasDumpPermission(),
      isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(),
      isAccessibilityActive = HyperTaskAccessibilityService.isRunning || isAccessibilityServiceEnabled(),
    )
  }

  fun hasWriteSecureSettings(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
      PackageManager.PERMISSION_GRANTED

  fun hasPackageUsageStats(): Boolean {
    val permGranted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.PACKAGE_USAGE_STATS) ==
        PackageManager.PERMISSION_GRANTED
    if (permGranted) return true
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      }
    return mode == AppOpsManager.MODE_ALLOWED
  }

  fun hasDumpPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.DUMP) ==
      PackageManager.PERMISSION_GRANTED

  fun isIgnoringBatteryOptimizations(): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
  }

  fun isAccessibilityServiceEnabled(): Boolean {
    return runCatching {
        val cr = context.contentResolver
        val enabledFlag = Settings.Secure.getInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
        if (enabledFlag != 1) return false
        val enabledServices =
          Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val entries = enabledServices.split(':').map { it.trim() }.filter { it.isNotEmpty() }
        entries.any {
          it.equals(ACCESSIBILITY_SERVICE_SHORT, ignoreCase = true) ||
            it.equals(ACCESSIBILITY_SERVICE_FULL, ignoreCase = true)
        }
      }
      .getOrDefault(false)
  }

  /**
   * Silently enables HyperTaskAccessibilityService when WRITE_SECURE_SETTINGS is granted,
   * preserving any other accessibility services already active on the device.
   */
  fun ensureAccessibilityServiceEnabled(): Boolean {
    if (!hasWriteSecureSettings()) return isAccessibilityServiceEnabled()
    return runCatching {
        val cr = context.contentResolver
        val existing = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val merged =
          mergeEnabledAccessibilityServices(
            existing = existing,
            serviceShort = ACCESSIBILITY_SERVICE_SHORT,
            serviceFull = ACCESSIBILITY_SERVICE_FULL,
          )
        val wroteServices =
          Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, merged)
        val wroteFlag = Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        wroteServices && wroteFlag
      }
      .getOrDefault(false)
  }

  companion object {
    const val ADB_GRANT_WRITE_SECURE_COMMAND =
      "adb shell pm grant com.rachosol.hypertask android.permission.WRITE_SECURE_SETTINGS"
    const val GITHUB_ADB_UNLOCKER_URL =
      "https://github.com/rachosol/HyperTask/tree/main/adb-unlocker"
    const val ACCESSIBILITY_SERVICE_SHORT =
      "com.rachosol.hypertask/.service.HyperTaskAccessibilityService"
    const val ACCESSIBILITY_SERVICE_FULL =
      "com.rachosol.hypertask/com.rachosol.hypertask.service.HyperTaskAccessibilityService"

    fun mergeEnabledAccessibilityServices(
      existing: String?,
      serviceShort: String = ACCESSIBILITY_SERVICE_SHORT,
      serviceFull: String = ACCESSIBILITY_SERVICE_FULL,
    ): String {
      val preserved =
        existing
          .orEmpty()
          .split(':')
          .map { it.trim() }
          .filter { entry ->
            entry.isNotEmpty() &&
              !entry.equals(serviceShort, ignoreCase = true) &&
              !entry.equals(serviceFull, ignoreCase = true)
          }
          .distinct()
      return (preserved + serviceShort).joinToString(":")
    }
  }
}
