package com.example.engine

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.HyperTaskApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class ObservedNotification(
  val packageName: String,
  val title: String,
  val text: String,
  val postedAt: Long,
)

object NotificationEventStore {
  private val lock = Any()
  private val recent = ArrayDeque<ObservedNotification>()
  private const val MAX_ITEMS = 25
  private const val FRESH_WINDOW_MS = 120_000L

  fun record(item: ObservedNotification) {
    synchronized(lock) {
      recent.addFirst(item)
      while (recent.size > MAX_ITEMS) {
        recent.removeLast()
      }
    }
  }

  fun latest(): ObservedNotification? = synchronized(lock) { recent.firstOrNull() }

  fun hasRecentMatch(packageName: String, keyword: String, now: Long = System.currentTimeMillis()): Boolean {
    val pkgFilter = packageName.trim()
    val kwFilter = keyword.trim()
    return synchronized(lock) {
      recent.any { notif ->
        val fresh = (now - notif.postedAt) <= FRESH_WINDOW_MS
        if (!fresh) return@any false
        val pkgOk = pkgFilter.isEmpty() || notif.packageName.equals(pkgFilter, ignoreCase = true)
        val kwOk =
          kwFilter.isEmpty() ||
            notif.title.contains(kwFilter, ignoreCase = true) ||
            notif.text.contains(kwFilter, ignoreCase = true)
        pkgOk && kwOk
      }
    }
  }
}

class HyperNotificationListenerService : NotificationListenerService() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val statusNotif = sbn ?: return
    if (statusNotif.packageName == packageName) return
    val extras = statusNotif.notification?.extras
    val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
    NotificationEventStore.record(
      ObservedNotification(
        packageName = statusNotif.packageName.orEmpty(),
        title = title,
        text = text,
        postedAt = System.currentTimeMillis(),
      )
    )
    scope.launch {
      val app = application as? HyperTaskApp ?: return@launch
      app.container.coordinator.evaluateAllRoutines(
        getString(R.string.src_notification_event, statusNotif.packageName)
      )
    }
  }
}
