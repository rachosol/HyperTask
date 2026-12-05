package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [RoutineEntity::class, ExecutionLogEntity::class],
  version = 1,
  exportSchema = false,
)
@TypeConverters(RoutineConverters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun routineDao(): RoutineDao
  abstract fun executionLogDao(): ExecutionLogDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "hypertask_routines.db",
              )
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
