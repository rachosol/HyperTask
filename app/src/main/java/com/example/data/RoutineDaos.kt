package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
  @Query("SELECT * FROM routines ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<RoutineEntity>>

  @Query("SELECT * FROM routines WHERE isEnabled = 1")
  suspend fun getEnabledOnce(): List<RoutineEntity>

  @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): RoutineEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: RoutineEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<RoutineEntity>)

  @Query("UPDATE routines SET isEnabled = :enabled WHERE id = :id")
  suspend fun setEnabled(id: String, enabled: Boolean)

  @Query("UPDATE routines SET lastRunAt = :timestamp, runCount = runCount + 1 WHERE id = :id")
  suspend fun markExecuted(id: String, timestamp: Long)

  @Query("DELETE FROM routines WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface ExecutionLogDao {
  @Query("SELECT * FROM execution_logs ORDER BY executedAt DESC LIMIT 100")
  fun observeRecent(): Flow<List<ExecutionLogEntity>>

  @Insert
  suspend fun insert(entity: ExecutionLogEntity)

  @Query("DELETE FROM execution_logs")
  suspend fun clearAll()
}
