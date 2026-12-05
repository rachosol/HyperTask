package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [RoutineEntity::class, ExecutionLogEntity::class],
  version = 2,
  exportSchema = false,
)
@TypeConverters(RoutineConverters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun routineDao(): RoutineDao
  abstract fun executionLogDao(): ExecutionLogDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE routines ADD COLUMN revertOnExit INTEGER NOT NULL DEFAULT 1")
          db.execSQL("ALTER TABLE routines ADD COLUMN exitActions TEXT NOT NULL DEFAULT '[]'")
        }
      }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "hypertask_routines.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
