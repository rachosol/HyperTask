package com.example

import android.app.Application
import android.content.res.Configuration
import com.example.data.AppDatabase
import com.example.data.EnginePreferences
import com.example.data.RoutineRepository
import com.example.engine.AccessibilityWatchdog
import com.example.engine.ActionExecutor
import com.example.engine.AdbPrivilegeManager
import com.example.engine.AutomationCoordinator
import com.example.engine.BluetoothConnectionTracker
import com.example.engine.DeviceTelemetryMonitor
import com.example.engine.NotificationChannels
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
  private val database by lazy { AppDatabase.getInstance(app) }
  val repository by lazy { RoutineRepository(database.routineDao(), database.executionLogDao()) }
  val preferences by lazy { EnginePreferences(app) }
  val adbPrivilegeManager by lazy { AdbPrivilegeManager(app) }
  val telemetryMonitor by lazy { DeviceTelemetryMonitor(app) }
  val actionExecutor by lazy { ActionExecutor(app, telemetryMonitor, adbPrivilegeManager) }
  val coordinator by lazy {
    AutomationCoordinator(app, repository, telemetryMonitor, actionExecutor, preferences)
  }

  private val _localeTag = MutableStateFlow(currentLocaleTag(app.resources.configuration))
  val localeTag: StateFlow<String> = _localeTag.asStateFlow()

  fun notifyLocaleChanged(newConfig: Configuration) {
    val updatedTag = currentLocaleTag(newConfig)
    if (_localeTag.value != updatedTag) {
      _localeTag.value = updatedTag
    }
  }

  companion object {
    fun currentLocaleTag(config: Configuration): String {
      val locales = config.locales
      return if (!locales.isEmpty) {
        locales.toLanguageTags()
      } else {
        Locale.getDefault().toLanguageTag()
      }
    }
  }
}

class HyperTaskApp : Application() {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    NotificationChannels.ensureCreated(this)
    container = AppContainer(this)
    BluetoothConnectionTracker.ensureInitialized(this)
    appScope.launch {
      AccessibilityWatchdog.ensureAccessibilityServiceAlive(this@HyperTaskApp)
      val engineEnabled =
        runCatching { container.preferences.isEngineEnabledOnce() }.getOrDefault(false)
      if (engineEnabled) {
        container.coordinator.setBackgroundEngineEnabled(true)
      }
    }
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    NotificationChannels.ensureCreated(this)
    if (::container.isInitialized) {
      container.notifyLocaleChanged(newConfig)
      container.actionExecutor.refreshTtsLocale()
    }
  }
}
