package com.example.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.Location
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AppEventMode
import com.example.model.BluetoothPeer
import com.example.model.ChargingTargetType
import com.example.model.DeviceStateConditionType
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LogicOperator
import com.example.model.MobileDataMode
import com.example.model.OrientationMode
import com.example.model.RingerTargetMode
import com.example.model.Routine
import com.example.model.ScreenConditionMode
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import java.net.NetworkInterface
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceTelemetryMonitor(private val context: Context) {

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  fun hasBackgroundLocationPermission(): Boolean {
    if (!hasLocationPermission()) return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun hasBluetoothPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun hasNotificationPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun hasPhoneStatePermission(): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun canWriteSettings(): Boolean = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

  fun hasDndPolicyAccess(): Boolean {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    return runCatching { nm?.isNotificationPolicyAccessGranted == true }.getOrDefault(false)
  }

  fun hasUsageStatsPermission(): Boolean {
    if (
      ContextCompat.checkSelfPermission(context, Manifest.permission.PACKAGE_USAGE_STATS) ==
        PackageManager.PERMISSION_GRANTED
    ) {
      return true
    }
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode =
      runCatching {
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
        }
        .getOrDefault(AppOpsManager.MODE_DEFAULT)
    return mode == AppOpsManager.MODE_ALLOWED
  }

  fun hasNotificationListenerPermission(): Boolean {
    return runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
      }
      .getOrDefault(false)
  }

  @SuppressLint("MissingPermission")
  fun readTelemetrySnapshot(): DeviceTelemetry {
    // 1. Battery & Charging details
    val batteryIntent =
      context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPercent =
      if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val isWiredCharging =
      plugged == BatteryManager.BATTERY_PLUGGED_AC || plugged == BatteryManager.BATTERY_PLUGGED_USB
    val isWirelessCharging = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
    val chargingSource =
      when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> context.getString(R.string.charging_ac)
        BatteryManager.BATTERY_PLUGGED_USB -> context.getString(R.string.charging_usb)
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> context.getString(R.string.charging_wireless)
        else ->
          context.getString(
            if (isCharging) R.string.charging_active else R.string.charging_battery
          )
      }

    // 2. Connectivity: Wi-Fi, Hotspot, Mobile Data, Airplane, VPN, NFC
    val wifiManager =
      context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val connectivityManager =
      context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val wifiEnabled = wifiManager?.isWifiEnabled == true
    val activeCaps =
      connectivityManager?.activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
    val wifiConnected = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    @Suppress("DEPRECATION")
    val rawSsid =
      if (wifiConnected && hasLocationPermission()) {
        wifiManager?.connectionInfo?.ssid?.trim('"') ?: ""
      } else ""
    val wifiSsid = if (rawSsid == "<unknown ssid>") "" else rawSsid

    val isHotspotEnabled = detectHotspotActive(wifiManager)
    val isMobileDataEnabled = detectMobileDataEnabled(connectivityManager, activeCaps)
    val mobileNetworkGen = detectMobileNetworkGen()
    val isAirplaneMode =
      runCatching {
          Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }
        .getOrDefault(false)
    val isVpnActive = detectVpnActive(connectivityManager, activeCaps)
    val isNfcEnabled = runCatching { NfcAdapter.getDefaultAdapter(context)?.isEnabled == true }.getOrDefault(false)

    // 3. Bluetooth & Audio / Media
    val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val btAdapter: BluetoothAdapter? = btManager?.adapter
    val btEnabled = btAdapter?.isEnabled == true
    val hasBtPerm = hasBluetoothPermission()
    val pairedDevices =
      if (btAdapter != null && hasBtPerm) {
        runCatching {
            btAdapter.bondedDevices.orEmpty().map { dev ->
              BluetoothPeer(
                name = dev.name?.ifBlank { dev.address } ?: dev.address,
                address = dev.address ?: "",
              )
            }
          }
          .getOrDefault(emptyList())
      } else {
        emptyList()
      }
    val connectedDevices =
      if (btEnabled && hasBtPerm) {
        BluetoothConnectionTracker.getConnectedDevices(context)
      } else {
        emptyList()
      }

    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val isWiredHeadsetConnected = detectWiredHeadset(audioManager)
    val isMediaPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)

    // 4. Location (last known)
    var lat: Double? = null
    var lon: Double? = null
    if (hasLocationPermission()) {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
      if (lm != null) {
        val providers = lm.getProviders(true)
        var best: Location? = null
        for (provider in providers) {
          val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
          if (best == null || loc.accuracy < best.accuracy) {
            best = loc
          }
        }
        lat = best?.latitude
        lon = best?.longitude
      }
    }

    // 5. Audio mode / DND / Power / Display / Screen / Orientation / Foreground App
    val ringerMode =
      when (audioManager?.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> RingerTargetMode.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> RingerTargetMode.VIBRATE
        else -> RingerTargetMode.NORMAL
      }
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val isDndActive =
      runCatching {
          val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
          filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }
        .getOrDefault(false)

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val isPowerSave = powerManager?.isPowerSaveMode == true
    val isScreenOn = powerManager?.isInteractive ?: true
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val isDeviceUnlocked = isScreenOn && (keyguard?.isKeyguardLocked != true)

    val config = context.resources.configuration
    val nightFlags = config.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val isDarkMode = nightFlags == Configuration.UI_MODE_NIGHT_YES
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val brightnessPercent = readBrightnessPercent()
    val foregroundApp = readForegroundAppPackage()

    val cal = Calendar.getInstance()
    val currentTimeFormatted =
      "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    val calDay = cal.get(Calendar.DAY_OF_WEEK)
    val isoDay = if (calDay == Calendar.SUNDAY) 7 else calDay - 1

    return DeviceTelemetry(
      batteryPercent = batteryPercent,
      isCharging = isCharging,
      isWiredCharging = isWiredCharging,
      isWirelessCharging = isWirelessCharging,
      chargingSource = chargingSource,
      wifiEnabled = wifiEnabled,
      wifiConnected = wifiConnected,
      wifiSsid = wifiSsid,
      isHotspotEnabled = isHotspotEnabled,
      isMobileDataEnabled = isMobileDataEnabled,
      mobileNetworkGen = mobileNetworkGen,
      isAirplaneMode = isAirplaneMode,
      isVpnActive = isVpnActive,
      isNfcEnabled = isNfcEnabled,
      bluetoothEnabled = btEnabled,
      pairedBluetoothDevices = pairedDevices,
      connectedBluetoothDevices = connectedDevices,
      isWiredHeadsetConnected = isWiredHeadsetConnected,
      isMediaPlaying = isMediaPlaying,
      latitude = lat,
      longitude = lon,
      ringerMode = ringerMode,
      isDndActive = isDndActive,
      isPowerSave = isPowerSave,
      isDarkMode = isDarkMode,
      isScreenOn = isScreenOn,
      isDeviceUnlocked = isDeviceUnlocked,
      isLandscape = isLandscape,
      brightnessPercent = brightnessPercent,
      foregroundAppPackage = foregroundApp,
      currentTimeFormatted = currentTimeFormatted,
      currentDayOfWeek = isoDay,
      hasLocationPermission = hasLocationPermission(),
      hasBackgroundLocationPermission = hasBackgroundLocationPermission(),
      hasBluetoothPermission = hasBtPerm,
      hasNotificationPermission = hasNotificationPermission(),
      canWriteSettings = canWriteSettings(),
      hasUsageStatsPermission = hasUsageStatsPermission(),
      hasNotificationListenerPermission = hasNotificationListenerPermission(),
      hasDndPolicyAccess = hasDndPolicyAccess(),
      hasPhoneStatePermission = hasPhoneStatePermission(),
    )
  }

  private fun detectHotspotActive(wifiManager: WifiManager?): Boolean {
    if (wifiManager != null) {
      val reflected =
        runCatching {
            val method = wifiManager.javaClass.getDeclaredMethod("isWifiApEnabled")
            method.isAccessible = true
            (method.invoke(wifiManager) as? Boolean) == true
          }
          .getOrNull()
      if (reflected != null) return reflected
    }
    return runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        ifaces.any { iface ->
          iface.isUp &&
            (iface.name.startsWith("ap") ||
              iface.name.startsWith("swlan") ||
              iface.name == "wlan1")
        }
      }
      .getOrDefault(false)
  }

  private fun detectMobileDataEnabled(
    cm: ConnectivityManager?,
    activeCaps: NetworkCapabilities?,
  ): Boolean {
    if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) return true
    val globalFlag =
      runCatching { Settings.Global.getInt(context.contentResolver, "mobile_data", -1) }
        .getOrDefault(-1)
    if (globalFlag == 1) return true
    if (globalFlag == 0) return false
    return runCatching {
        cm?.allNetworks?.any { net ->
          cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ==
            true
        } == true
      }
      .getOrDefault(false)
  }

  @SuppressLint("MissingPermission")
  private fun detectMobileNetworkGen(): String {
    if (!hasPhoneStatePermission()) return ""
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return ""
    return runCatching {
        val type = tm.dataNetworkType
        when {
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            type == TelephonyManager.NETWORK_TYPE_NR -> "5G"
          type == TelephonyManager.NETWORK_TYPE_LTE -> "4G"
          else -> ""
        }
      }
      .getOrDefault("")
  }

  private fun detectVpnActive(
    cm: ConnectivityManager?,
    activeCaps: NetworkCapabilities?,
  ): Boolean {
    if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) return true
    return runCatching {
        cm?.allNetworks?.any { net ->
          cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        } == true
      }
      .getOrDefault(false)
  }

  private fun detectWiredHeadset(audioManager: AudioManager?): Boolean {
    if (audioManager == null) return false
    return runCatching {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        devices.any { dev ->
          dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
              dev.type == AudioDeviceInfo.TYPE_USB_HEADSET)
        }
      }
      .getOrDefault(false)
  }

  private fun readBrightnessPercent(): Int {
    return runCatching {
        val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        // Standard Android uses 0..255; some HyperOS/MIUI devices use 0..4095
        val maxVal = if (raw > 255) 4095f else 255f
        ((raw / maxVal) * 100f).toInt().coerceIn(0, 100)
      }
      .getOrDefault(50)
  }

  private fun readForegroundAppPackage(): String {
    if (!hasUsageStatsPermission()) return ""
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return ""
    return runCatching {
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - 60_000L, now) ?: return ""
        val event = UsageEvents.Event()
        var lastPkg = ""
        while (events.hasNextEvent()) {
          events.getNextEvent(event)
          val isResumed =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
              @Suppress("DEPRECATION")
              event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
          if (isResumed && !event.packageName.isNullOrBlank()) {
            lastPkg = event.packageName
          }
        }
        lastPkg
      }
      .getOrDefault("")
  }

  @SuppressLint("MissingPermission")
  fun isAnyBluetoothAudioConnected(): Boolean {
    if (!hasBluetoothPermission()) return false
    val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = btManager?.adapter ?: return false
    if (!adapter.isEnabled) return false
    val hasActivePeers = BluetoothConnectionTracker.getConnectedDevices(context).isNotEmpty()
    if (hasActivePeers) return true
    return runCatching {
        val a2dp = adapter.getProfileConnectionState(BluetoothProfile.A2DP)
        val headset = adapter.getProfileConnectionState(BluetoothProfile.HEADSET)
        a2dp == BluetoothProfile.STATE_CONNECTED || headset == BluetoothProfile.STATE_CONNECTED
      }
      .getOrDefault(false)
  }

  suspend fun loadLaunchableApps(): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val resolveInfos =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
          @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)
        }
      resolveInfos
        .asSequence()
        .mapNotNull { info ->
          val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
          if (pkg == context.packageName) return@mapNotNull null
          val label = info.loadLabel(pm).toString().trim()
          if (label.isBlank()) return@mapNotNull null
          InstalledAppInfo(label = label, packageName = pkg)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
        .toList()
    }
}

object ConditionEvaluator {
  fun evaluateRoutine(
    routine: Routine,
    telemetry: DeviceTelemetry,
    isBtAudioConnected: Boolean,
    isScreenInteractive: Boolean,
  ): Boolean {
    if (routine.triggers.isEmpty()) return false
    val results =
      routine.triggers.map {
        evaluateTrigger(it, telemetry, isBtAudioConnected, isScreenInteractive)
      }
    return when (routine.logicOperator) {
      LogicOperator.ALL -> results.all { it }
      LogicOperator.ANY -> results.any { it }
    }
  }

  fun evaluateTrigger(
    trigger: TriggerBlock,
    telemetry: DeviceTelemetry,
    isBtAudioConnected: Boolean,
    isScreenInteractive: Boolean,
  ): Boolean {
    return when (trigger.type) {
      TriggerType.TIME_WINDOW -> {
        val parts = telemetry.currentTimeFormatted.split(":")
        val curMin =
          if (parts.size == 2) (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
          else 0
        val startMin = trigger.startHour * 60 + trigger.startMinute
        val endMin = trigger.endHour * 60 + trigger.endMinute
        val dayMatch =
          trigger.daysOfWeek.isEmpty() || trigger.daysOfWeek.contains(telemetry.currentDayOfWeek)
        val timeMatch =
          if (startMin <= endMin) {
            curMin in startMin..endMin
          } else {
            curMin >= startMin || curMin <= endMin
          }
        dayMatch && timeMatch
      }
      TriggerType.LOCATION_ZONE -> {
        val lat = telemetry.latitude ?: return false
        val lon = telemetry.longitude ?: return false
        if (trigger.latitude == 0.0 && trigger.longitude == 0.0) return false
        val dist = FloatArray(1)
        Location.distanceBetween(lat, lon, trigger.latitude, trigger.longitude, dist)
        val inside = dist[0] <= trigger.radiusMeters.toFloat()
        if (trigger.triggerOnEnter) inside else !inside
      }
      TriggerType.WIFI_NETWORK -> {
        if (trigger.requireWifiConnected) {
          if (!telemetry.wifiConnected) return false
          if (trigger.wifiSsid.isBlank()) true
          else telemetry.wifiSsid.equals(trigger.wifiSsid.trim(), ignoreCase = true)
        } else {
          if (trigger.wifiSsid.isBlank()) !telemetry.wifiConnected
          else !telemetry.wifiSsid.equals(trigger.wifiSsid.trim(), ignoreCase = true)
        }
      }
      TriggerType.HOTSPOT_STATE -> telemetry.isHotspotEnabled == trigger.requireEnabled
      TriggerType.MOBILE_DATA ->
        when (trigger.mobileDataMode) {
          MobileDataMode.ENABLED -> telemetry.isMobileDataEnabled
          MobileDataMode.DISABLED -> !telemetry.isMobileDataEnabled
          MobileDataMode.NETWORK_4G ->
            telemetry.isMobileDataEnabled && telemetry.mobileNetworkGen == "4G"
          MobileDataMode.NETWORK_5G ->
            telemetry.isMobileDataEnabled && telemetry.mobileNetworkGen == "5G"
        }
      TriggerType.AIRPLANE_MODE -> telemetry.isAirplaneMode == trigger.requireEnabled
      TriggerType.VPN_STATE -> telemetry.isVpnActive == trigger.requireEnabled
      TriggerType.NFC_STATE -> telemetry.isNfcEnabled == trigger.requireEnabled
      TriggerType.BLUETOOTH_DEVICE -> {
        if (!telemetry.bluetoothEnabled) {
          !trigger.requireBtConnected
        } else {
          val targetAddr = trigger.btDeviceAddress.trim()
          val targetName = trigger.btDeviceName.trim()
          val isActivelyConnected =
            if (targetAddr.isNotBlank() || targetName.isNotBlank()) {
              // Strictly match ONLY genuinely connected devices — never paired/bonded devices!
              telemetry.connectedBluetoothDevices.any { peer ->
                (targetAddr.isNotBlank() && peer.address.equals(targetAddr, ignoreCase = true)) ||
                  (targetName.isNotBlank() && peer.name.equals(targetName, ignoreCase = true))
              }
            } else {
              telemetry.connectedBluetoothDevices.isNotEmpty() || isBtAudioConnected
            }
          if (trigger.requireBtConnected) isActivelyConnected else !isActivelyConnected
        }
      }
      TriggerType.WIRED_HEADSET -> telemetry.isWiredHeadsetConnected == trigger.requireEnabled
      TriggerType.MEDIA_PLAYBACK -> telemetry.isMediaPlaying == trigger.requireEnabled
      TriggerType.BATTERY_LEVEL -> {
        if (trigger.triggerBelowBattery) {
          telemetry.batteryPercent <= trigger.batteryThreshold
        } else {
          telemetry.batteryPercent >= trigger.batteryThreshold
        }
      }
      TriggerType.CHARGING_STATE ->
        when (trigger.effectiveChargingTarget()) {
          ChargingTargetType.ANY_CHARGER -> telemetry.isCharging
          ChargingTargetType.WIRED -> telemetry.isCharging && telemetry.isWiredCharging
          ChargingTargetType.WIRELESS -> telemetry.isCharging && telemetry.isWirelessCharging
          ChargingTargetType.DISCONNECTED -> !telemetry.isCharging
        }
      TriggerType.SCREEN_STATE ->
        when (trigger.screenMode) {
          ScreenConditionMode.ON -> isScreenInteractive && telemetry.isScreenOn
          ScreenConditionMode.OFF -> !isScreenInteractive || !telemetry.isScreenOn
          ScreenConditionMode.UNLOCKED -> isScreenInteractive && telemetry.isDeviceUnlocked
        }
      TriggerType.ORIENTATION_STATE ->
        when (trigger.orientationMode) {
          OrientationMode.LANDSCAPE -> telemetry.isLandscape
          OrientationMode.PORTRAIT -> !telemetry.isLandscape
        }
      TriggerType.BRIGHTNESS_LEVEL -> {
        if (trigger.triggerBelowBrightness) {
          telemetry.brightnessPercent <= trigger.brightnessThreshold
        } else {
          telemetry.brightnessPercent >= trigger.brightnessThreshold
        }
      }
      TriggerType.DEVICE_STATE -> {
        when (trigger.deviceStateType) {
          DeviceStateConditionType.POWER_SAVE_ON -> telemetry.isPowerSave
          DeviceStateConditionType.DND_ON -> telemetry.isDndActive
          DeviceStateConditionType.DARK_MODE_ON -> telemetry.isDarkMode
          DeviceStateConditionType.RINGER_SILENT_OR_VIBRATE ->
            telemetry.ringerMode == RingerTargetMode.SILENT ||
              telemetry.ringerMode == RingerTargetMode.VIBRATE
          DeviceStateConditionType.SCREEN_INTERACTIVE -> isScreenInteractive
        }
      }
      TriggerType.APP_EVENT -> {
        val target = trigger.targetAppPackage.trim()
        if (target.isEmpty() || telemetry.foregroundAppPackage.isBlank()) {
          false
        } else {
          val isOpen = telemetry.foregroundAppPackage.equals(target, ignoreCase = true)
          if (trigger.appEventMode == AppEventMode.OPENED) isOpen else !isOpen
        }
      }
      TriggerType.NOTIFICATION_RECEIVED -> {
        NotificationEventStore.hasRecentMatch(
          packageName = trigger.targetAppPackage,
          keyword = trigger.notificationKeyword,
        )
      }
    }
  }
}
