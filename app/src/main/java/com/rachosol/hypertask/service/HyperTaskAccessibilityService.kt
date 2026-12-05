package com.rachosol.hypertask.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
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

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
    HotspotAutomationBridge.markConnected(true)
  }

  override fun onUnbind(intent: Intent?): Boolean {
    if (instance === this) {
      instance = null
    }
    HotspotAutomationBridge.markConnected(false)
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    if (instance === this) {
      instance = null
    }
    HotspotAutomationBridge.markConnected(false)
    super.onDestroy()
  }

  override fun onInterrupt() {
    // No persistent audio/visual feedback to interrupt
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val pkg = event.packageName?.toString().orEmpty()
    if (pkg.isNotBlank() && pkg != SETTINGS_PACKAGE) return
    processHotspotRequest(event.className?.toString().orEmpty())
  }

  /**
   * Re-evaluates the current active window on demand (for example if TetherSettingsActivity was
   * already in the foreground and did not emit a new window-state event immediately).
   */
  fun tryProcessActiveWindow() {
    mainHandler.post { processHotspotRequest(eventClassName = "") }
  }

  private fun processHotspotRequest(eventClassName: String) {
    val request = HotspotAutomationBridge.activeRequest() ?: return
    val root = rootInActiveWindow ?: return
    val rootPkg = root.packageName?.toString().orEmpty()
    if (rootPkg.isNotBlank() && rootPkg != SETTINGS_PACKAGE) return

    val switchNode = findHotspotSwitch(root, eventClassName) ?: return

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
        mainHandler.post { performGlobalAction(GLOBAL_ACTION_BACK) }
      }
      return
    }

    val clicked = clickSwitchOrContainer(switchNode)
    if (clicked) {
      val outcome =
        if (targetOn) HotspotAutomationOutcome.CHANGED_ON else HotspotAutomationOutcome.CHANGED_OFF
      if (HotspotAutomationBridge.completeRequest(request, outcome)) {
        mainHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, BACK_DELAY_MS)
      }
    }
  }

  private fun findHotspotSwitch(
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

    // Pass 2: If we are clearly inside Tether/Hotspot settings, pick the primary top Switch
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

    private const val SETTINGS_PACKAGE = "com.android.settings"
    private const val BACK_DELAY_MS = 160L
    private const val MAX_NODES_TRAVERSED = 200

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
