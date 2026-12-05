package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.EnginePreferences
import com.example.data.RoutineRepository
import com.example.engine.ActionExecutor
import com.example.engine.AdbPrivilegeManager
import com.example.engine.AutomationCoordinator
import com.example.engine.DeviceTelemetryMonitor
import com.example.engine.NotificationChannels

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
}

class HyperTaskApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    NotificationChannels.ensureCreated(this)
    container = AppContainer(this)
  }
}
