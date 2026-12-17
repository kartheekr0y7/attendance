package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.AttendanceStatus
import com.example.data.model.ScheduleChangeType

class Converters {
  @TypeConverter
  fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

  @TypeConverter
  fun toAttendanceStatus(value: String): AttendanceStatus =
    runCatching { AttendanceStatus.valueOf(value) }.getOrDefault(AttendanceStatus.PRESENT)

  @TypeConverter
  fun fromScheduleChangeType(value: ScheduleChangeType): String = value.name

  @TypeConverter
  fun toScheduleChangeType(value: String): ScheduleChangeType =
    runCatching { ScheduleChangeType.valueOf(value) }.getOrDefault(ScheduleChangeType.EXTRA_CLASS)
}
