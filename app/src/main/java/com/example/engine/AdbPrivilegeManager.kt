package com.example.engine

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import androidx.core.content.ContextCompat

data class AdbPrivilegeStatus(
  val hasWriteSecureSettings: Boolean = false,
  val hasPackageUsageStats: Boolean = false,
  val hasDumpPermission: Boolean = false,
  val isIgnoringBatteryOptimizations: Boolean = false,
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

  fun checkStatus(): AdbPrivilegeStatus =
    AdbPrivilegeStatus(
      hasWriteSecureSettings = hasWriteSecureSettings(),
      hasPackageUsageStats = hasPackageUsageStats(),
      hasDumpPermission = hasDumpPermission(),
      isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(),
    )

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

  companion object {
    const val ADB_GRANT_WRITE_SECURE_COMMAND =
      "adb shell pm grant com.rachosol.hypertask android.permission.WRITE_SECURE_SETTINGS"
    const val GITHUB_ADB_UNLOCKER_URL =
      "https://github.com/rachosol/HyperTask/tree/main/adb-unlocker"
  }
}
