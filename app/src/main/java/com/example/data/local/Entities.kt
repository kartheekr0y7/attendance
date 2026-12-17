package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AttendanceStatus
import com.example.data.model.ScheduleChangeType

@Entity(
  tableName = "students",
  indices = [Index(value = ["rollNo"], unique = true)],
)
data class StudentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val rollNo: String,
  val name: String,
  val section: String = "CSE 4-O23",
  val isLeader: Boolean = false,
)

@Entity(
  tableName = "subjects",
  indices = [Index(value = ["code"], unique = true)],
)
data class SubjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val code: String,
  val name: String,
  val facultyName: String,
)

@Entity(tableName = "timetable_periods")
data class TimetablePeriodEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dayOfWeek: Int, // 1 = Monday .. 6 = Saturday
  val timeSlot: String,
  val sortOrder: Int,
  val subjectId: Long,
)

@Entity(tableName = "schedule_changes")
data class ScheduleChangeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val date: String, // YYYY-MM-DD
  val type: ScheduleChangeType,
  val timeSlot: String,
  val subjectId: Long?,
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "attendance_sessions",
  indices = [Index(value = ["date", "timeSlot", "subjectId"], unique = true)],
)
data class AttendanceSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val date: String, // YYYY-MM-DD
  val timeSlot: String,
  val subjectId: Long,
  val isExtraClass: Boolean = false,
  val savedAt: Long = System.currentTimeMillis(),
  val savedBy: String = "Mahesh Janni",
)

@Entity(
  tableName = "attendance_records",
  indices = [
    Index(value = ["sessionId", "studentId"], unique = true),
    Index(value = ["studentId"]),
  ],
)
data class AttendanceRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sessionId: Long,
  val studentId: Long,
  val status: AttendanceStatus,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "audit_logs",
  indices = [Index(value = ["studentId", "timestamp"])],
)
data class AuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val studentId: Long,
  val sessionId: Long,
  val date: String,
  val subjectName: String,
  val newStatus: AttendanceStatus,
  val previousStatus: AttendanceStatus?,
  val actorName: String,
  val timestamp: Long,
  val message: String,
)

@Entity(tableName = "class_settings")
data class ClassSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val universityName: String = "Rajiv Gandhi University of Knowledge Technologies",
  val campusName: String = "Ongole",
  val sectionName: String = "CSE 4-O23",
  val leaderName: String = "Mahesh Janni",
  val leaderRole: String = "Class Leader",
  val isDarkTheme: Boolean = false,
)
