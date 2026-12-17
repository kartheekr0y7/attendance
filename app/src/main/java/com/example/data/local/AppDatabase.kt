package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [
    StudentEntity::class,
    SubjectEntity::class,
    TimetablePeriodEntity::class,
    ScheduleChangeEntity::class,
    AttendanceSessionEntity::class,
    AttendanceRecordEntity::class,
    AuditLogEntity::class,
    ClassSettingsEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun attendanceDao(): AttendanceDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "rgukt_attendance_db",
              )
              .build()
              .also { INSTANCE = it }
        }
  }
}
