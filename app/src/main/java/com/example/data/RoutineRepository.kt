package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.DeviceStateConditionType
import com.example.model.ExecutionLog
import com.example.model.HyperProfilePreset
import com.example.model.LogicOperator
import com.example.model.RingerTargetMode
import com.example.model.Routine
import com.example.model.RoutineAccent
import com.example.model.RoutineTemplate
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import com.example.model.VibrationPatternType
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.engineDataStore by preferencesDataStore(name = "hypertask_engine_prefs")

class EnginePreferences(private val context: Context) {
  private val keyEngineEnabled = booleanPreferencesKey("background_engine_enabled")
  private val keyLastEvalAt = longPreferencesKey("last_eval_at")
  private val keyActiveMatchedRoutines = stringSetPreferencesKey("active_matched_routine_ids")

  val isEngineEnabled: Flow<Boolean> =
    context.engineDataStore.data.map { prefs -> prefs[keyEngineEnabled] ?: false }

  val lastEvaluatedAt: Flow<Long> =
    context.engineDataStore.data.map { prefs -> prefs[keyLastEvalAt] ?: 0L }

  suspend fun isEngineEnabledOnce(): Boolean = isEngineEnabled.first()

  suspend fun setEngineEnabled(enabled: Boolean) {
    context.engineDataStore.edit { prefs -> prefs[keyEngineEnabled] = enabled }
  }

  suspend fun updateLastEvaluated(timestamp: Long) {
    context.engineDataStore.edit { prefs -> prefs[keyLastEvalAt] = timestamp }
  }

  suspend fun getActiveMatchedRoutineIds(): Set<String> =
    context.engineDataStore.data.map { prefs -> prefs[keyActiveMatchedRoutines] ?: emptySet() }.first()

  suspend fun setActiveMatchedRoutineIds(ids: Set<String>) {
    context.engineDataStore.edit { prefs -> prefs[keyActiveMatchedRoutines] = ids }
  }
}

class RoutineRepository(
  private val routineDao: RoutineDao,
  private val logDao: ExecutionLogDao,
) {
  val routines: Flow<List<Routine>> =
    routineDao.observeAll().map { list -> list.map { it.toDomain() } }

  val recentLogs: Flow<List<ExecutionLog>> =
    logDao.observeRecent().map { list -> list.map { it.toDomain() } }

  suspend fun getEnabledRoutines(): List<Routine> =
    routineDao.getEnabledOnce().map { it.toDomain() }

  suspend fun getRoutineById(id: String): Routine? = routineDao.getById(id)?.toDomain()

  suspend fun saveRoutine(routine: Routine) {
    routineDao.upsert(RoutineEntity.fromDomain(routine))
  }

  suspend fun importRoutines(routines: List<Routine>) {
    val sanitized = routines.map { it.copy(id = UUID.randomUUID().toString()) }
    routineDao.upsertAll(sanitized.map { RoutineEntity.fromDomain(it) })
  }

  suspend fun setRoutineEnabled(id: String, enabled: Boolean) {
    routineDao.setEnabled(id, enabled)
  }

  suspend fun markRoutineExecuted(id: String, timestamp: Long = System.currentTimeMillis()) {
    routineDao.markExecuted(id, timestamp)
  }

  suspend fun deleteRoutine(id: String) {
    routineDao.deleteById(id)
  }

  suspend fun addExecutionLog(log: ExecutionLog) {
    logDao.insert(ExecutionLogEntity.fromDomain(log))
  }

  suspend fun clearLogs() {
    logDao.clearAll()
  }

  companion object {
    fun builtInTemplates(context: Context): List<RoutineTemplate> =
      listOf(
        RoutineTemplate(
          id = "tpl_night",
          title = context.getString(R.string.tpl_night_title),
          subtitle = context.getString(R.string.tpl_night_subtitle),
          accent = RoutineAccent.VIOLET,
          logicOperator = LogicOperator.ALL,
          triggers =
            listOf(
              TriggerBlock(
                type = TriggerType.TIME_WINDOW,
                startHour = 23,
                startMinute = 0,
                endHour = 7,
                endMinute = 0,
              ),
              TriggerBlock(type = TriggerType.CHARGING_STATE, requireCharging = true),
            ),
          actions =
            listOf(
              ActionBlock(type = ActionType.HYPER_MODE_PROFILE, hyperProfile = HyperProfilePreset.NOCHE),
              ActionBlock(type = ActionType.RINGER_MODE, ringerMode = RingerTargetMode.SILENT),
              ActionBlock(
                type = ActionType.NOTIFICATION,
                notificationTitle = context.getString(R.string.tpl_night_notif_title),
                notificationMessage = context.getString(R.string.tpl_night_notif_msg),
              ),
            ),
        ),
        RoutineTemplate(
          id = "tpl_battery",
          title = context.getString(R.string.tpl_battery_title),
          subtitle = context.getString(R.string.tpl_battery_subtitle),
          accent = RoutineAccent.AMBER,
          logicOperator = LogicOperator.ALL,
          triggers =
            listOf(
              TriggerBlock(
                type = TriggerType.BATTERY_LEVEL,
                batteryThreshold = 20,
                triggerBelowBattery = true,
              )
            ),
          actions =
            listOf(
              ActionBlock(type = ActionType.FLASHLIGHT, flashlightOn = false),
              ActionBlock(type = ActionType.HYPER_MODE_PROFILE, hyperProfile = HyperProfilePreset.AHORRO),
              ActionBlock(
                type = ActionType.NOTIFICATION,
                notificationTitle = context.getString(R.string.tpl_battery_notif_title),
                notificationMessage = context.getString(R.string.tpl_battery_notif_msg),
              ),
            ),
        ),
        RoutineTemplate(
          id = "tpl_bt_audio",
          title = context.getString(R.string.tpl_bt_title),
          subtitle = context.getString(R.string.tpl_bt_subtitle),
          accent = RoutineAccent.HYPER_BLUE,
          logicOperator = LogicOperator.ALL,
          triggers =
            listOf(
              TriggerBlock(type = TriggerType.BLUETOOTH_DEVICE, requireBtConnected = true)
            ),
          actions =
            listOf(
              ActionBlock(type = ActionType.VIBRATE_PATTERN, vibrationPattern = VibrationPatternType.DOUBLE),
              ActionBlock(type = ActionType.MEDIA_VOLUME, volumePercent = 80),
              ActionBlock(
                type = ActionType.NOTIFICATION,
                notificationTitle = context.getString(R.string.tpl_bt_notif_title),
                notificationMessage = context.getString(R.string.tpl_bt_notif_msg),
              ),
            ),
        ),
        RoutineTemplate(
          id = "tpl_home_wifi",
          title = context.getString(R.string.tpl_home_title),
          subtitle = context.getString(R.string.tpl_home_subtitle),
          accent = RoutineAccent.EMERALD,
          logicOperator = LogicOperator.ALL,
          triggers =
            listOf(
              TriggerBlock(type = TriggerType.WIFI_NETWORK, requireWifiConnected = true),
              TriggerBlock(
                type = TriggerType.DEVICE_STATE,
                deviceStateType = DeviceStateConditionType.SCREEN_INTERACTIVE,
              ),
            ),
          actions =
            listOf(
              ActionBlock(type = ActionType.RINGER_MODE, ringerMode = RingerTargetMode.NORMAL),
              ActionBlock(
                type = ActionType.SPEAK_TEXT,
                speechText = context.getString(R.string.tpl_home_speech),
              ),
            ),
        ),
      )
  }
}
