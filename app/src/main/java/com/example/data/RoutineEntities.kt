package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ActionBlock
import com.example.model.ExecutionLog
import com.example.model.LogicOperator
import com.example.model.Routine
import com.example.model.RoutineAccent
import com.example.model.TriggerBlock

@Entity(tableName = "routines")
data class RoutineEntity(
  @PrimaryKey val id: String,
  val name: String,
  val description: String,
  val accentKey: String,
  val isEnabled: Boolean,
  val logicOperatorName: String,
  val triggers: List<TriggerBlock>,
  val actions: List<ActionBlock>,
  val revertOnExit: Boolean = true,
  val exitActions: List<ActionBlock> = emptyList(),
  val lastRunAt: Long?,
  val runCount: Int,
  val createdAt: Long,
) {
  fun toDomain(): Routine =
    Routine(
      id = id,
      name = name,
      description = description,
      accent = RoutineAccent.entries.firstOrNull { it.key == accentKey } ?: RoutineAccent.HYPER_BLUE,
      isEnabled = isEnabled,
      logicOperator =
        LogicOperator.entries.firstOrNull { it.name == logicOperatorName } ?: LogicOperator.ALL,
      triggers = triggers,
      actions = actions,
      revertOnExit = revertOnExit,
      exitActions = exitActions,
      lastRunAt = lastRunAt,
      runCount = runCount,
      createdAt = createdAt,
    )

  companion object {
    fun fromDomain(routine: Routine): RoutineEntity =
      RoutineEntity(
        id = routine.id,
        name = routine.name,
        description = routine.description,
        accentKey = routine.accent.key,
        isEnabled = routine.isEnabled,
        logicOperatorName = routine.logicOperator.name,
        triggers = routine.triggers,
        actions = routine.actions,
        revertOnExit = routine.revertOnExit,
        exitActions = routine.exitActions,
        lastRunAt = routine.lastRunAt,
        runCount = routine.runCount,
        createdAt = routine.createdAt,
      )
  }
}

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val routineId: String,
  val routineName: String,
  val triggerSource: String,
  val summary: String,
  val success: Boolean,
  val executedAt: Long,
) {
  fun toDomain(): ExecutionLog =
    ExecutionLog(
      id = id,
      routineId = routineId,
      routineName = routineName,
      triggerSource = triggerSource,
      summary = summary,
      success = success,
      executedAt = executedAt,
    )

  companion object {
    fun fromDomain(log: ExecutionLog): ExecutionLogEntity =
      ExecutionLogEntity(
        id = log.id,
        routineId = log.routineId,
        routineName = log.routineName,
        triggerSource = log.triggerSource,
        summary = log.summary,
        success = log.success,
        executedAt = log.executedAt,
      )
  }
}
