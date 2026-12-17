package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

  @Query("SELECT * FROM students ORDER BY id ASC")
  fun observeStudents(): Flow<List<StudentEntity>>

  @Query("SELECT * FROM students ORDER BY id ASC")
  suspend fun getAllStudentsOnce(): List<StudentEntity>

  @Query("SELECT COUNT(*) FROM students")
  suspend fun getStudentCount(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertStudent(student: StudentEntity): Long

  @Update
  suspend fun updateStudent(student: StudentEntity)

  @Delete
  suspend fun deleteStudent(student: StudentEntity)

  @Query("DELETE FROM attendance_records WHERE studentId = :studentId")
  suspend fun deleteRecordsForStudent(studentId: Long)

  @Query("DELETE FROM audit_logs WHERE studentId = :studentId")
  suspend fun deleteAuditLogsForStudent(studentId: Long)

  @Query("SELECT * FROM subjects ORDER BY name ASC")
  fun observeSubjects(): Flow<List<SubjectEntity>>

  @Query("SELECT * FROM subjects ORDER BY id ASC")
  suspend fun getAllSubjectsOnce(): List<SubjectEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertSubject(subject: SubjectEntity): Long

  @Update
  suspend fun updateSubject(subject: SubjectEntity)

  @Delete
  suspend fun deleteSubject(subject: SubjectEntity)

  @Query("SELECT * FROM timetable_periods ORDER BY dayOfWeek ASC, sortOrder ASC")
  fun observeTimetablePeriods(): Flow<List<TimetablePeriodEntity>>

  @Query("SELECT * FROM timetable_periods ORDER BY dayOfWeek ASC, sortOrder ASC")
  suspend fun getTimetablePeriodsOnce(): List<TimetablePeriodEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTimetablePeriod(period: TimetablePeriodEntity): Long

  @Update
  suspend fun updateTimetablePeriod(period: TimetablePeriodEntity)

  @Delete
  suspend fun deleteTimetablePeriod(period: TimetablePeriodEntity)

  @Query("SELECT * FROM schedule_changes ORDER BY date DESC, createdAt DESC")
  fun observeScheduleChanges(): Flow<List<ScheduleChangeEntity>>

  @Query("SELECT * FROM schedule_changes ORDER BY date DESC")
  suspend fun getScheduleChangesOnce(): List<ScheduleChangeEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScheduleChange(change: ScheduleChangeEntity): Long

  @Delete
  suspend fun deleteScheduleChange(change: ScheduleChangeEntity)

  @Query("SELECT * FROM attendance_sessions ORDER BY date DESC, savedAt DESC")
  fun observeAttendanceSessions(): Flow<List<AttendanceSessionEntity>>

  @Query("SELECT * FROM attendance_sessions ORDER BY date DESC")
  suspend fun getAttendanceSessionsOnce(): List<AttendanceSessionEntity>

  @Query(
    "SELECT * FROM attendance_sessions WHERE date = :date AND timeSlot = :timeSlot AND subjectId = :subjectId LIMIT 1"
  )
  suspend fun findSession(date: String, timeSlot: String, subjectId: Long): AttendanceSessionEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertSession(session: AttendanceSessionEntity): Long

  @Update
  suspend fun updateSession(session: AttendanceSessionEntity)

  @Query("SELECT * FROM attendance_records")
  fun observeAttendanceRecords(): Flow<List<AttendanceRecordEntity>>

  @Query("SELECT * FROM attendance_records")
  suspend fun getAttendanceRecordsOnce(): List<AttendanceRecordEntity>

  @Query("SELECT * FROM attendance_records WHERE sessionId = :sessionId")
  suspend fun getRecordsForSession(sessionId: Long): List<AttendanceRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecords(records: List<AttendanceRecordEntity>)

  @Update
  suspend fun updateRecord(record: AttendanceRecordEntity)

  @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
  fun observeAuditLogs(): Flow<List<AuditLogEntity>>

  @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
  suspend fun getAuditLogsOnce(): List<AuditLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

  @Query("SELECT * FROM class_settings WHERE id = 1")
  fun observeSettings(): Flow<ClassSettingsEntity?>

  @Query("SELECT * FROM class_settings WHERE id = 1")
  suspend fun getSettingsOnce(): ClassSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(settings: ClassSettingsEntity)

  @Query("DELETE FROM audit_logs")
  suspend fun clearAuditLogs()

  @Query("DELETE FROM attendance_records")
  suspend fun clearAttendanceRecords()

  @Query("DELETE FROM attendance_sessions")
  suspend fun clearAttendanceSessions()

  @Query("DELETE FROM schedule_changes")
  suspend fun clearScheduleChanges()

  @Query("DELETE FROM timetable_periods")
  suspend fun clearTimetablePeriods()

  @Query("DELETE FROM subjects")
  suspend fun clearSubjects()

  @Query("DELETE FROM students")
  suspend fun clearStudents()

  @Transaction
  suspend fun replaceAllData(
    students: List<StudentEntity>,
    subjects: List<SubjectEntity>,
    timetable: List<TimetablePeriodEntity>,
    scheduleChanges: List<ScheduleChangeEntity>,
    sessions: List<AttendanceSessionEntity>,
    records: List<AttendanceRecordEntity>,
    auditLogs: List<AuditLogEntity>,
    settings: ClassSettingsEntity,
  ) {
    clearAuditLogs()
    clearAttendanceRecords()
    clearAttendanceSessions()
    clearScheduleChanges()
    clearTimetablePeriods()
    clearSubjects()
    clearStudents()
    students.forEach { insertStudent(it) }
    subjects.forEach { insertSubject(it) }
    timetable.forEach { insertTimetablePeriod(it) }
    scheduleChanges.forEach { insertScheduleChange(it) }
    sessions.forEach { insertSession(it) }
    if (records.isNotEmpty()) insertRecords(records)
    if (auditLogs.isNotEmpty()) insertAuditLogs(auditLogs)
    upsertSettings(settings)
  }
}
