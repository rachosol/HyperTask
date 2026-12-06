package com.example.engine

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.BluetoothPeer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Tracks genuinely active Bluetooth connections in real time.
 *
 * Combines:
 * 1. Live BluetoothProfile proxies (A2DP & HEADSET) + BluetoothManager GATT connected devices.
 * 2. Official Android hidden `BluetoothDevice.isConnected()` reflection check on bonded devices,
 *    which returns true ONLY when an active ACL/RFCOMM/A2DP/HFP link exists right now.
 * 3. Real-time ACL / A2DP / HFP connect & disconnect broadcast updates.
 *
 * Never treats a merely paired (`bondedDevices`) device as connected.
 */
object BluetoothConnectionTracker {
  private val initialized = AtomicBoolean(false)
  private val a2dpProxyRef = AtomicReference<BluetoothProfile?>(null)
  private val headsetProxyRef = AtomicReference<BluetoothProfile?>(null)
  private val activeConnectedPeers = ConcurrentHashMap<String, BluetoothPeer>()

  fun ensureInitialized(context: Context) {
    val appContext = context.applicationContext
    if (!hasBluetoothConnectPermission(appContext)) return
    if (!initialized.compareAndSet(false, true)) return

    val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = btManager?.adapter ?: run {
      initialized.set(false)
      return
    }

    attachProfileProxy(appContext, adapter, BluetoothProfile.A2DP, a2dpProxyRef)
    attachProfileProxy(appContext, adapter, BluetoothProfile.HEADSET, headsetProxyRef)
  }

  private fun attachProfileProxy(
    appContext: Context,
    adapter: BluetoothAdapter,
    profile: Int,
    targetRef: AtomicReference<BluetoothProfile?>,
  ) {
    runCatching {
      adapter.getProfileProxy(
        appContext,
        object : BluetoothProfile.ServiceListener {
          override fun onServiceConnected(profileId: Int, proxy: BluetoothProfile?) {
            targetRef.set(proxy)
            if (proxy != null && hasBluetoothConnectPermission(appContext)) {
              syncFromProxy(proxy)
            }
          }

          override fun onServiceDisconnected(profileId: Int) {
            targetRef.set(null)
          }
        },
        profile,
      )
    }
  }

  @SuppressLint("MissingPermission")
  private fun syncFromProxy(proxy: BluetoothProfile) {
    runCatching {
      for (dev in proxy.connectedDevices.orEmpty()) {
        val addr = dev.address?.uppercase().orEmpty()
        if (addr.isNotBlank()) {
          val label = dev.name?.ifBlank { addr } ?: addr
          activeConnectedPeers[addr] = BluetoothPeer(name = label, address = addr)
        }
      }
    }
  }

  /**
   * Updates the real-time active connection cache when Bluetooth ACL, A2DP, Headset, or Adapter
   * state broadcasts arrive.
   */
  @SuppressLint("MissingPermission")
  fun onBluetoothBroadcast(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action == BluetoothAdapter.ACTION_STATE_CHANGED) {
      val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
      if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
        activeConnectedPeers.clear()
      }
      return
    }

    if (!hasBluetoothConnectPermission(context)) return
    val device = extractBluetoothDevice(intent) ?: return
    val address = runCatching { device.address?.uppercase().orEmpty() }.getOrDefault("")
    if (address.isBlank()) return
    val name = runCatching { device.name?.ifBlank { address } ?: address }.getOrDefault(address)

    when (action) {
      BluetoothDevice.ACTION_ACL_CONNECTED -> {
        activeConnectedPeers[address] = BluetoothPeer(name = name, address = address)
      }
      BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
        activeConnectedPeers.remove(address)
      }
      BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
      BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
        val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED)
        when (state) {
          BluetoothProfile.STATE_CONNECTED -> {
            activeConnectedPeers[address] = BluetoothPeer(name = name, address = address)
          }
          BluetoothProfile.STATE_DISCONNECTED -> {
            // Only remove if the device has no other active link (e.g. A2DP dropped while HFP still active)
            val stillConnected = queryDeviceIsConnectedReflection(device) == true
            if (!stillConnected) {
              activeConnectedPeers.remove(address)
            }
          }
        }
      }
    }
  }

  /**
   * Returns ONLY Bluetooth devices that have a verified active connection right now.
   * Returns an empty list immediately when Bluetooth is disabled or permission is missing.
   */
  @SuppressLint("MissingPermission")
  fun getConnectedDevices(context: Context): List<BluetoothPeer> {
    val appContext = context.applicationContext
    if (!hasBluetoothConnectPermission(appContext)) return emptyList()

    val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = btManager?.adapter ?: return emptyList()
    if (!adapter.isEnabled) {
      activeConnectedPeers.clear()
      return emptyList()
    }

    ensureInitialized(appContext)

    val connectedByAddress = LinkedHashMap<String, BluetoothPeer>()

    fun recordDevice(device: BluetoothDevice) {
      val addr = runCatching { device.address?.uppercase().orEmpty() }.getOrDefault("")
      if (addr.isBlank()) return
      val label = runCatching { device.name?.ifBlank { addr } ?: addr }.getOrDefault(addr)
      val peer = BluetoothPeer(name = label, address = addr)
      connectedByAddress[addr] = peer
      activeConnectedPeers[addr] = peer
    }

    // 1. Live GATT & GATT_SERVER connected BLE devices via BluetoothManager
    runCatching {
      btManager.getConnectedDevices(BluetoothProfile.GATT).orEmpty().forEach(::recordDevice)
    }
    runCatching {
      btManager.getConnectedDevices(BluetoothProfile.GATT_SERVER).orEmpty().forEach(::recordDevice)
    }

    // 2. Live A2DP & HEADSET connected classic audio devices via bound profile proxies
    runCatching { a2dpProxyRef.get()?.connectedDevices.orEmpty().forEach(::recordDevice) }
    runCatching { headsetProxyRef.get()?.connectedDevices.orEmpty().forEach(::recordDevice) }

    // 3. Authoritative BluetoothDevice.isConnected() check on bonded devices via safe reflection
    val confirmedDisconnected = HashSet<String>()
    runCatching {
      for (device in adapter.bondedDevices.orEmpty()) {
        val addr = runCatching { device.address?.uppercase().orEmpty() }.getOrDefault("")
        if (addr.isBlank()) continue
        when (queryDeviceIsConnectedReflection(device)) {
          true -> recordDevice(device)
          false -> {
            if (!connectedByAddress.containsKey(addr)) {
              confirmedDisconnected.add(addr)
            }
          }
          null -> Unit
        }
      }
    }

    // Prune stale cached entries that Android explicitly reports as disconnected now
    for (addr in confirmedDisconnected) {
      activeConnectedPeers.remove(addr)
    }

    // Include remaining live ACL-tracked devices whose isConnected() reflection wasn't negative
    for ((addr, peer) in activeConnectedPeers.entries) {
      if (!confirmedDisconnected.contains(addr) && !connectedByAddress.containsKey(addr)) {
        connectedByAddress[addr] = peer
      }
    }

    return connectedByAddress.values.toList()
  }

  /**
   * Safe reflection call to Android's hidden `BluetoothDevice.isConnected()`.
   * Returns `true` ONLY if an active ACL/RFCOMM/A2DP/HFP link exists right now,
   * `false` if definitively disconnected, or `null` if reflection is unavailable.
   */
  fun queryDeviceIsConnectedReflection(device: BluetoothDevice): Boolean? {
    return runCatching {
        val method = device.javaClass.getMethod("isConnected")
        method.invoke(device) as? Boolean
      }
      .getOrNull()
  }

  fun clearForTests() {
    activeConnectedPeers.clear()
  }

  private fun hasBluetoothConnectPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  @Suppress("DEPRECATION")
  private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
    } else {
      intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
    }
  }
}
