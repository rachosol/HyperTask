package com.rachosol.hypertask.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.example.model.ToggleMode
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
  private const val REQUEST_TTL_MS = 6_000L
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
  private var pollingRequest: PendingHotspotRequest? = null
  private var pollingDeadlineUptimeMs: Long = 0L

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

  override fun onServiceConnected() {
    super.onServiceConnected()
    enforceInteractiveWindowsServiceInfo()
    instance = this
    HotspotAutomationBridge.markConnected(true)
    if (HotspotAutomationBridge.pendingTargetState != null) {
      startPollingForPendingRequest()
    }
  }

  override fun onUnbind(intent: Intent?): Boolean {
    stopPolling()
    mainHandler.removeCallbacksAndMessages(null)
    if (instance === this) {
      instance = null
    }
    HotspotAutomationBridge.markConnected(false)
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    stopPolling()
    mainHandler.removeCallbacksAndMessages(null)
    if (instance === this) {
      instance = null
    }
    HotspotAutomationBridge.markConnected(false)
    super.onDestroy()
  }

  override fun onInterrupt() {
    stopPolling()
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
   * and retries every 300 ms for up to 3 seconds while a Hotspot request remains pending.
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
   * Scans ALL available windows in [getWindows] (including non-active windows positioned behind
   * the Keyguard lock screen) for `com.android.settings`, locates the Portable Hotspot toggle,
   * clicks it if needed, waits 500 ms, and executes [GLOBAL_ACTION_BACK].
   *
   * @return `true` if the pending request was completed on this pass.
   */
  internal fun processHotspotRequest(eventClassName: String): Boolean {
    val request = HotspotAutomationBridge.activeRequest() ?: return false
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
      if (HotspotAutomationBridge.completeRequest(request, outcome)) {
        stopPolling()
        mainHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, BACK_DELAY_MS)
        return true
      }
      return false
    }

    val clicked = clickSwitchOrContainer(switchNode)
    if (clicked) {
      val outcome =
        if (targetOn) HotspotAutomationOutcome.CHANGED_ON else HotspotAutomationOutcome.CHANGED_OFF
      if (HotspotAutomationBridge.completeRequest(request, outcome)) {
        stopPolling()
        mainHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, BACK_DELAY_MS)
        return true
      }
    }
    return false
  }

  /**
   * Collects every window root belonging to `com.android.settings` from [getWindows] (even when
   * `window.isActive == false` because the lock screen is on top), plus [rootInActiveWindow] as a
   * fallback when [getWindows] is empty.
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

  private fun clickSwitchOrContainer(switchNode: AccessibilityNodeInfo): Boolean {
    if (switchNode.isClickable && switchNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
      return true
    }
    var parent = switchNode.parent
    var hops = 0
    while (parent != null && hops < 4) {
      if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
        return true
      }
      parent = parent.parent
      hops++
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
    const val BACK_DELAY_MS = 500L
    const val POLL_INTERVAL_MS = 300L
    const val POLL_MAX_DURATION_MS = 3_000L
    private const val MAX_NODES_TRAVERSED = 200

    /**
     * Pure selection helper that collects `com.android.settings` roots across all windows,
     * including inactive windows sitting behind the Keyguard lock screen.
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
        result.isEmpty() &&
          fallbackActiveRoot != null &&
          fallbackActiveRoot.packageName?.toString() == SETTINGS_PACKAGE
      ) {
        result.add(fallbackActiveRoot)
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
