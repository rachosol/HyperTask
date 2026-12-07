package com.rachosol.hypertask.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat
import com.example.HyperTaskApp
import com.example.R
import com.example.engine.AutomationMonitorService
import com.example.engine.BluetoothConnectionTracker
import com.example.engine.EngineResurrectionScheduler
import com.example.model.ToggleMode
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class HotspotAutomationOutcome {
  CHANGED_ON,
  CHANGED_OFF,
  ALREADY_ON,
  ALREADY_OFF,
  TIMEOUT,
  FAILED,
}

data class PendingHotspotRequest(
  val mode: ToggleMode,
  val requestedAtMs: Long,
  val result: CompletableDeferred<HotspotAutomationOutcome>,
)

object HotspotAutomationBridge {
  private const val REQUEST_TTL_MS = 6_500L
  private val connectedFlag = AtomicBoolean(false)
  private val _isConnectedFlow = MutableStateFlow(false)
  private val pendingRef = AtomicReference<PendingHotspotRequest?>(null)

  val isServiceConnected: Boolean
    get() = connectedFlag.get()

  val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

  val pendingTargetState: ToggleMode?
    get() = activeRequest()?.mode

  internal fun markConnected(connected: Boolean) {
    connectedFlag.set(connected)
    _isConnectedFlow.value = connected
  }

  fun beginRequest(
    mode: ToggleMode,
    nowMs: Long = System.currentTimeMillis(),
  ): CompletableDeferred<HotspotAutomationOutcome> {
    val deferred = CompletableDeferred<HotspotAutomationOutcome>()
    val prev = pendingRef.getAndSet(PendingHotspotRequest(mode, nowMs, deferred))
    if (prev != null && !prev.result.isCompleted) {
      prev.result.complete(HotspotAutomationOutcome.TIMEOUT)
    }
    return deferred
  }

  fun activeRequest(nowMs: Long = System.currentTimeMillis()): PendingHotspotRequest? {
    val current = pendingRef.get() ?: return null
    if (nowMs - current.requestedAtMs > REQUEST_TTL_MS || current.result.isCompleted) {
      if (pendingRef.compareAndSet(current, null) && !current.result.isCompleted) {
        current.result.complete(HotspotAutomationOutcome.TIMEOUT)
      }
      return null
    }
    return current
  }

  fun completeRequest(
    request: PendingHotspotRequest,
    outcome: HotspotAutomationOutcome,
  ): Boolean {
    val cleared = pendingRef.compareAndSet(request, null)
    if (cleared && !request.result.isCompleted) {
      request.result.complete(outcome)
    }
    return cleared
  }

  fun cancelPending() {
    val prev = pendingRef.getAndSet(null)
    if (prev != null && !prev.result.isCompleted) {
      prev.result.complete(HotspotAutomationOutcome.TIMEOUT)
    }
  }
}

class HyperTaskAccessibilityService : AccessibilityService() {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var serviceScope: CoroutineScope? = null
  private var engineAnchorJob: Job? = null
  private var bluetoothReceiverRegistered = false

  private var pollingRequest: PendingHotspotRequest? = null
  private var pollingDeadlineUptimeMs: Long = 0L
  private val inFlightRequestRef = AtomicReference<PendingHotspotRequest?>(null)

  private val pollRunnable =
    object : Runnable {
      override fun run() {
        val active = HotspotAutomationBridge.activeRequest()
        if (active == null) {
          stopPolling()
          return
        }

        val handled = processHotspotRequest(eventClassName = "")
        if (handled || HotspotAutomationBridge.activeRequest() == null) {
          stopPolling()
          return
        }

        if (SystemClock.uptimeMillis() < pollingDeadlineUptimeMs) {
          mainHandler.postDelayed(this, POLL_INTERVAL_MS)
        } else {
          stopPolling()
        }
      }
    }

  /**
   * Redundant Bluetooth listener anchored inside the AccessibilityService lifecycle so HyperOS
   * cannot freeze or miss Bluetooth connect/disconnect events even if the ForegroundService was
   * temporarily purged.
   */
  private val redundantBluetoothReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        val safeIntent = intent ?: return
        val actionName = safeIntent.action ?: return
        val isBtLinkEvent = AutomationMonitorService.isBluetoothLinkAction(actionName)
        if (!isBtLinkEvent && actionName != BluetoothAdapter.ACTION_STATE_CHANGED) return

        BluetoothConnectionTracker.onBluetoothBroadcast(this@HyperTaskAccessibilityService, safeIntent)

        val scope = serviceScope ?: return
        scope.launch {
          val app = application as? HyperTaskApp ?: return@launch
          val engineEnabled =
            runCatching { app.container.preferences.isEngineEnabledOnce() }.getOrDefault(false)
          if (!engineEnabled) return@launch

          if (!AutomationMonitorService.isServiceRunning) {
            EngineResurrectionScheduler.ensureForegroundServiceRunning(this@HyperTaskAccessibilityService)
          }

          if (isBtLinkEvent) {
            delay(AutomationMonitorService.BLUETOOTH_STABILIZE_DELAY_MS)
          }

          val eventTag =
            when (actionName) {
              BluetoothDevice.ACTION_ACL_CONNECTED -> "ACL_CONNECTED"
              BluetoothDevice.ACTION_ACL_DISCONNECTED -> "ACL_DISCONNECTED"
              BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> "A2DP_STATE"
              BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> "HEADSET_STATE"
              else -> "BT_ADAPTER"
            }
          app.container.coordinator.evaluateAllRoutines(
            getString(R.string.src_event_prefix, eventTag)
          )
        }
      }
    }

  override fun onServiceConnected() {
    super.onServiceConnected()
    enforceInteractiveWindowsServiceInfo()
    instance = this
    HotspotAutomationBridge.markConnected(true)
    BluetoothConnectionTracker.ensureInitialized(this)

    startEngineAnchorAndBluetoothListeners()

    if (HotspotAutomationBridge.pendingTargetState != null) {
      startPollingForPendingRequest()
    }
  }

  override fun onUnbind(intent: Intent?): Boolean {
    teardownServiceResources()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    teardownServiceResources()
    super.onDestroy()
  }

  override fun onInterrupt() {
    stopPolling()
    inFlightRequestRef.set(null)
  }

  private fun teardownServiceResources() {
    stopPolling()
    inFlightRequestRef.set(null)
    mainHandler.removeCallbacksAndMessages(null)
    if (bluetoothReceiverRegistered) {
      runCatching { unregisterReceiver(redundantBluetoothReceiver) }
      bluetoothReceiverRegistered = false
    }
    engineAnchorJob?.cancel()
    engineAnchorJob = null
    serviceScope?.cancel()
    serviceScope = null
    if (instance === this) {
      instance = null
    }
    HotspotAutomationBridge.markConnected(false)
  }

  /**
   * Anchors the 24/7 Engine inside this AccessibilityService (which HyperOS keeps alive):
   * - Monitors every 15 seconds whether [AutomationMonitorService] is still running when Motor 24/7
   *   is enabled, immediately relaunching it via `ContextCompat.startForegroundService` if killed.
   * - Runs redundant 15-second routine evaluation directly inside the AccessibilityService scope.
   * - Registers a redundant dynamic Bluetooth ACL/A2DP/HFP BroadcastReceiver.
   */
  private fun startEngineAnchorAndBluetoothListeners() {
    engineAnchorJob?.cancel()
    serviceScope?.cancel()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    serviceScope = scope

    if (!bluetoothReceiverRegistered) {
      val btFilter =
        IntentFilter().apply {
          addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
          addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
          addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
          addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
          addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
      runCatching {
        ContextCompat.registerReceiver(
          this,
          redundantBluetoothReceiver,
          btFilter,
          ContextCompat.RECEIVER_EXPORTED,
        )
        bluetoothReceiverRegistered = true
      }
    }

    engineAnchorJob =
      scope.launch {
        while (isActive) {
          val app = application as? HyperTaskApp
          if (app != null) {
            val engineEnabled =
              runCatching { app.container.preferences.isEngineEnabledOnce() }.getOrDefault(false)
            if (engineEnabled) {
              AutomationMonitorService.isEngineDesired = true
              if (!AutomationMonitorService.isServiceRunning) {
                EngineResurrectionScheduler.ensureForegroundServiceRunning(
                  this@HyperTaskAccessibilityService
                )
              }
              EngineResurrectionScheduler.schedulePeriodicKeepAlive(
                this@HyperTaskAccessibilityService
              )
              runCatching {
                app.container.coordinator.evaluateAllRoutines(getString(R.string.src_auto_eval))
              }
            }
          }
          delay(ENGINE_WATCHDOG_INTERVAL_MS)
        }
      }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    // Zero-overhead fast path when no Hotspot automation request is pending
    if (HotspotAutomationBridge.pendingTargetState == null) return

    val handled = processHotspotRequest(event.className?.toString().orEmpty())
    if (!handled && HotspotAutomationBridge.pendingTargetState != null) {
      ensurePollingStarted()
    }
  }

  /**
   * Re-evaluates all interactive windows (including Settings behind the Keyguard lock screen)
   * and retries every 300 ms for up to 3.5 seconds while a Hotspot request remains pending.
   */
  fun startPollingForPendingRequest() {
    mainHandler.post {
      val active = HotspotAutomationBridge.activeRequest() ?: return@post
      pollingRequest = active
      pollingDeadlineUptimeMs = SystemClock.uptimeMillis() + POLL_MAX_DURATION_MS
      mainHandler.removeCallbacks(pollRunnable)
      pollRunnable.run()
    }
  }

  /** Backwards-compatible alias that triggers immediate scan + 300 ms retry window. */
  fun tryProcessActiveWindow() {
    startPollingForPendingRequest()
  }

  private fun ensurePollingStarted() {
    val active = HotspotAutomationBridge.activeRequest() ?: return
    if (pollingRequest === active && SystemClock.uptimeMillis() < pollingDeadlineUptimeMs) {
      return
    }
    pollingRequest = active
    pollingDeadlineUptimeMs = SystemClock.uptimeMillis() + POLL_MAX_DURATION_MS
    mainHandler.removeCallbacks(pollRunnable)
    mainHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS)
  }

  private fun stopPolling() {
    pollingRequest = null
    pollingDeadlineUptimeMs = 0L
    mainHandler.removeCallbacks(pollRunnable)
  }

  private fun enforceInteractiveWindowsServiceInfo() {
    runCatching {
      val info = serviceInfo ?: AccessibilityServiceInfo()
      info.eventTypes =
        info.eventTypes or
          AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
          AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
          AccessibilityEvent.TYPE_WINDOWS_CHANGED
      info.flags =
        info.flags or
          AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
          AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
          AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
      serviceInfo = info
    }
  }

  /**
   * Scans BOTH [rootInActiveWindow] AND ALL available windows in [getWindows] (including non-active
   * windows positioned behind the Keyguard lock screen) for `com.android.settings`, locates the
   * Portable Hotspot toggle, clicks it via `ACTION_CLICK` with a 300 ms verified `dispatchGesture`
   * physical tap fallback (50 ms), waits 500 ms, executes [GLOBAL_ACTION_BACK], and closes
   * [LockscreenTrampolineActivity].
   *
   * @return `true` if the pending request was completed or an interaction/verification is in flight.
   */
  internal fun processHotspotRequest(eventClassName: String): Boolean {
    val request = HotspotAutomationBridge.activeRequest() ?: return false
    if (inFlightRequestRef.get() === request) return true

    val candidateRoots = findSettingsCandidateRoots()
    if (candidateRoots.isEmpty()) return false

    var switchNode: AccessibilityNodeInfo? = null
    for (root in candidateRoots) {
      switchNode = findHotspotSwitch(root, eventClassName)
      if (switchNode != null) break
    }
    if (switchNode == null) return false

    val isCurrentlyChecked = switchNode.isChecked
    val targetOn =
      when (request.mode) {
        ToggleMode.ON -> true
        ToggleMode.OFF -> false
        ToggleMode.TOGGLE -> !isCurrentlyChecked
      }

    if (isCurrentlyChecked == targetOn) {
      val outcome =
        if (targetOn) HotspotAutomationOutcome.ALREADY_ON else HotspotAutomationOutcome.ALREADY_OFF
      completeAndCloseSettings(request, outcome)
      return true
    }

    if (!inFlightRequestRef.compareAndSet(null, request)) {
      return true
    }

    // Step 1: Execute ACTION_CLICK on clickable row container / Switch
    val initialBounds = Rect().also { switchNode.getBoundsInScreen(it) }
    val clickedContainerOrSwitch = performRowAndSwitchClick(switchNode)

    // Step 2: Verify after 300 ms whether isChecked actually changed; if HyperOS blocked
    // ACTION_CLICK on the lock screen, fall back to a simulated physical 50 ms tap via dispatchGesture
    mainHandler.postDelayed(
      {
        verifyClickOrDispatchGesture(
          request = request,
          targetOn = targetOn,
          fallbackBounds = initialBounds,
          actionClickDispatched = clickedContainerOrSwitch,
        )
      },
      GESTURE_VERIFY_DELAY_MS,
    )
    return true
  }

  private fun verifyClickOrDispatchGesture(
    request: PendingHotspotRequest,
    targetOn: Boolean,
    fallbackBounds: Rect,
    actionClickDispatched: Boolean,
  ) {
    if (HotspotAutomationBridge.activeRequest() !== request) {
      inFlightRequestRef.compareAndSet(request, null)
      return
    }

    val refreshedSwitch = findCurrentHotspotSwitch()
    val alreadyChanged = refreshedSwitch != null && refreshedSwitch.isChecked == targetOn
    if (alreadyChanged) {
      val outcome =
        if (targetOn) HotspotAutomationOutcome.CHANGED_ON else HotspotAutomationOutcome.CHANGED_OFF
      completeAndCloseSettings(request, outcome)
      return
    }

    // HyperOS lockscreen often silently ignores ACTION_CLICK -> simulate physical touch gesture
    val tapBounds =
      if (refreshedSwitch != null) {
        Rect().also { refreshedSwitch.getBoundsInScreen(it) }
      } else {
        fallbackBounds
      }

    val gesture = buildTapGesture(tapBounds)
    if (gesture != null) {
      val dispatched =
        runCatching {
            dispatchGesture(
              gesture,
              object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                  val outcome =
                    if (targetOn) HotspotAutomationOutcome.CHANGED_ON
                    else HotspotAutomationOutcome.CHANGED_OFF
                  completeAndCloseSettings(request, outcome)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                  inFlightRequestRef.compareAndSet(request, null)
                  if (HotspotAutomationBridge.activeRequest() === request) {
                    ensurePollingStarted()
                  }
                }
              },
              null,
            )
          }
          .getOrDefault(false)

      if (dispatched) {
        return
      }
    }

    // If gesture couldn't be dispatched (e.g. invalid bounds), fall back cleanly
    if (actionClickDispatched) {
      val outcome =
        if (targetOn) HotspotAutomationOutcome.CHANGED_ON else HotspotAutomationOutcome.CHANGED_OFF
      completeAndCloseSettings(request, outcome)
    } else {
      inFlightRequestRef.compareAndSet(request, null)
      ensurePollingStarted()
    }
  }

  private fun completeAndCloseSettings(
    request: PendingHotspotRequest,
    outcome: HotspotAutomationOutcome,
  ) {
    inFlightRequestRef.compareAndSet(request, null)
    if (HotspotAutomationBridge.completeRequest(request, outcome)) {
      stopPolling()
      mainHandler.postDelayed(
        {
          performGlobalAction(GLOBAL_ACTION_BACK)
          LockscreenTrampolineActivity.finishSafely()
        },
        BACK_DELAY_MS,
      )
    }
  }

  private fun findCurrentHotspotSwitch(): AccessibilityNodeInfo? {
    for (root in findSettingsCandidateRoots()) {
      findHotspotSwitch(root, eventClassName = "")?.let { return it }
    }
    return null
  }

  /**
   * Collects every window root belonging to `com.android.settings` from BOTH [getWindows] (even
   * when `window.isActive == false` because Keyguard is on top) AND [rootInActiveWindow].
   */
  private fun findSettingsCandidateRoots(): List<AccessibilityNodeInfo> {
    val windowList: List<AccessibilityWindowInfo> =
      runCatching { windows }.getOrNull().orEmpty()
    val fallbackActiveRoot = runCatching { rootInActiveWindow }.getOrNull()
    return selectSettingsWindowRoots(windowList, fallbackActiveRoot)
  }

  internal fun findHotspotSwitch(
    root: AccessibilityNodeInfo,
    eventClassName: String,
  ): AccessibilityNodeInfo? {
    // Pass 1: Match switch associated with known Hotspot labels across HyperOS/AOSP languages
    val allNodes = collectNodes(root)
    for (node in allNodes) {
      val label =
        "${node.text?.toString().orEmpty()} ${node.contentDescription?.toString().orEmpty()}"
          .lowercase()
      if (label.isNotBlank() && HOTSPOT_KEYWORDS.any { label.contains(it) }) {
        findAssociatedSwitch(node)?.let { return it }
      }
    }

    // Pass 2: If we are clearly inside Tether/Hotspot settings, pick the primary top Switch.
    // Behind Keyguard, isVisibleToUser can report false, so prefer visible switches first and
    // gracefully fall back to any enabled toggle switch in the TetherSettings window.
    val isTetherWindow =
      TETHER_CLASS_HINTS.any { eventClassName.contains(it, ignoreCase = true) } ||
        allNodes.any { node ->
          val txt =
            "${node.text?.toString().orEmpty()} ${node.contentDescription?.toString().orEmpty()}"
              .lowercase()
          HOTSPOT_SCREEN_HINTS.any { txt.contains(it) }
        }

    if (isTetherWindow) {
      return allNodes.firstOrNull { isCheckableToggleWidget(it) && it.isEnabled && it.isVisibleToUser }
        ?: allNodes.firstOrNull { isCheckableToggleWidget(it) && it.isEnabled }
    }
    return null
  }

  private fun findAssociatedSwitch(labelNode: AccessibilityNodeInfo): AccessibilityNodeInfo? {
    if (isCheckableToggleWidget(labelNode) && labelNode.isEnabled) return labelNode

    // Check parent and grandparent containers (typical Preference / LinearLayout row in HyperOS)
    var ancestor = labelNode.parent
    var hops = 0
    while (ancestor != null && hops < 3) {
      val switches = collectNodes(ancestor).filter { isCheckableToggleWidget(it) && it.isEnabled }
      if (switches.size == 1) {
        return switches.first()
      }
      ancestor = ancestor.parent
      hops++
    }
    return null
  }

  /**
   * Attempts `ACTION_CLICK` on the clickable Preference row container first (or directly on the
   * `Switch`), avoiding accidental double-toggling when a single click succeeds.
   */
  private fun performRowAndSwitchClick(switchNode: AccessibilityNodeInfo): Boolean {
    var clickableContainer: AccessibilityNodeInfo? = null
    var parent = switchNode.parent
    var hops = 0
    while (parent != null && hops < 4) {
      if (parent.isClickable) {
        clickableContainer = parent
        break
      }
      parent = parent.parent
      hops++
    }

    if (clickableContainer != null && clickableContainer.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
      return true
    }
    if (switchNode.isClickable && switchNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
      return true
    }
    // Last-resort direct click attempt even when isClickable reports false on custom MIUI switches
    return switchNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
  }

  private fun isCheckableToggleWidget(node: AccessibilityNodeInfo): Boolean {
    if (!node.isCheckable) return false
    val cls = node.className?.toString().orEmpty()
    return cls.contains("Switch", ignoreCase = true) ||
      cls.contains("CheckBox", ignoreCase = true) ||
      cls.contains("ToggleButton", ignoreCase = true) ||
      cls.contains("CompoundButton", ignoreCase = true)
  }

  private fun collectNodes(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
    val result = ArrayList<AccessibilityNodeInfo>(48)
    val stack = ArrayDeque<AccessibilityNodeInfo>()
    stack.addLast(root)
    while (stack.isNotEmpty() && result.size < MAX_NODES_TRAVERSED) {
      val current = stack.removeLast()
      result.add(current)
      for (i in current.childCount - 1 downTo 0) {
        current.getChild(i)?.let { stack.addLast(it) }
      }
    }
    return result
  }

  companion object {
    @Volatile
    var instance: HyperTaskAccessibilityService? = null
      private set

    val isRunning: Boolean
      get() = instance != null && HotspotAutomationBridge.isServiceConnected

    val isRunningFlow: StateFlow<Boolean>
      get() = HotspotAutomationBridge.isConnectedFlow

    const val SETTINGS_PACKAGE = "com.android.settings"
    const val ENGINE_WATCHDOG_INTERVAL_MS = 15_000L
    const val GESTURE_VERIFY_DELAY_MS = 300L
    const val GESTURE_TAP_DURATION_MS = 50L
    const val BACK_DELAY_MS = 500L
    const val POLL_INTERVAL_MS = 300L
    const val POLL_MAX_DURATION_MS = 3_000L
    private const val MAX_NODES_TRAVERSED = 200

    /**
     * Builds a 50 ms single-finger tap gesture at the center of [bounds] for `dispatchGesture`.
     * Returns `null` if [bounds] are empty or outside positive screen coordinates.
     */
    internal fun buildTapGesture(bounds: Rect): GestureDescription? {
      if (bounds.isEmpty || bounds.width() <= 0 || bounds.height() <= 0) return null
      val cx = bounds.centerX().toFloat()
      val cy = bounds.centerY().toFloat()
      if (cx <= 0f || cy <= 0f) return null
      val path = Path().apply { moveTo(cx, cy) }
      val stroke = GestureDescription.StrokeDescription(path, 0L, GESTURE_TAP_DURATION_MS)
      return GestureDescription.Builder().addStroke(stroke).build()
    }

    /**
     * Pure selection helper that collects `com.android.settings` roots across ALL windows
     * (including inactive windows behind Keyguard) and [fallbackActiveRoot].
     */
    internal fun selectSettingsWindowRoots(
      windows: List<AccessibilityWindowInfo>,
      fallbackActiveRoot: AccessibilityNodeInfo?,
    ): List<AccessibilityNodeInfo> {
      val activeSettings = mutableListOf<AccessibilityNodeInfo>()
      val backgroundSettings = mutableListOf<AccessibilityNodeInfo>()

      for (window in windows) {
        val root = runCatching { window.root }.getOrNull() ?: continue
        if (root.packageName?.toString() == SETTINGS_PACKAGE) {
          if (window.isActive) {
            activeSettings.add(root)
          } else {
            backgroundSettings.add(root)
          }
        }
      }

      val result = ArrayList<AccessibilityNodeInfo>(activeSettings.size + backgroundSettings.size + 1)
      result.addAll(activeSettings)
      result.addAll(backgroundSettings)

      if (
        fallbackActiveRoot != null &&
          fallbackActiveRoot.packageName?.toString() == SETTINGS_PACKAGE &&
          result.none { it === fallbackActiveRoot }
      ) {
        result.add(0, fallbackActiveRoot)
      }
      return result
    }

    private val HOTSPOT_KEYWORDS =
      listOf(
        "punto de acceso portátil",
        "punto de acceso portatil",
        "punto de acceso wi-fi",
        "punto de acceso",
        "zona wi-fi",
        "portable hotspot",
        "wi-fi hotspot",
        "personal hotspot",
        "mobile hotspot",
        "hotspot",
        "便携式热点",
        "个人热点",
        "roteador wi-fi",
        "ponto de acesso",
        "point d'accès",
        "mobiler hotspot",
        "hotspot portatile",
        "ポータブルホットスポット",
        "テザリング",
        "휴대용 핫스팟",
        "모바일 핫스팟",
        "точка доступа",
        "режим модема",
      )

    private val HOTSPOT_SCREEN_HINTS =
      listOf(
        "punto de acceso",
        "portable hotspot",
        "wi-fi hotspot",
        "tethering",
        "compartir internet",
        "anclaje",
        "便携式热点",
        "热点",
        "roteador",
        "point d'accès",
        "hotspot",
        "テザリング",
        "핫스팟",
        "точка доступа",
        "режим модема",
      )

    private val TETHER_CLASS_HINTS =
      listOf("Tether", "Hotspot", "WifiAp", "MiuiTether")
  }
}
