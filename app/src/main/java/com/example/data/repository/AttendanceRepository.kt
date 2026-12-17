package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ClassSettingsEntity
import com.example.data.local.ScheduleChangeEntity
import com.example.data.local.SeedDataProvider
import com.example.data.local.StudentEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetablePeriodEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.DateUtils
import com.example.data.model.EffectiveSession
import com.example.data.model.ScheduleChangeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class AttendanceRepository(private val dao: AttendanceDao) {

  val students: Flow<List<StudentEntity>> = dao.observeStudents()
  val subjects: Flow<List<SubjectEntity>> = dao.observeSubjects()
  val timetable: Flow<List<TimetablePeriodEntity>> = dao.observeTimetablePeriods()
  val scheduleChanges: Flow<List<ScheduleChangeEntity>> = dao.observeScheduleChanges()
  val sessions: Flow<List<AttendanceSessionEntity>> = dao.observeAttendanceSessions()
  val records: Flow<List<AttendanceRecordEntity>> = dao.observeAttendanceRecords()
  val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
  val settings: Flow<ClassSettingsEntity> =
    dao.observeSettings().map { it ?: ClassSettingsEntity() }

  suspend fun ensureSeeded() {
    if (dao.getStudentCount() == 0) {
      val seed = SeedDataProvider.buildInitialSeed()
      dao.replaceAllData(
        students = seed.students,
        subjects = seed.subjects,
        timetable = seed.timetable,
        scheduleChanges = seed.scheduleChanges,
        sessions = seed.sessions,
        records = seed.records,
        auditLogs = seed.auditLogs,
        settings = seed.settings,
      )
    } else if (dao.getSettingsOnce() == null) {
      dao.upsertSettings(ClassSettingsEntity())
    }
  }

  suspend fun resetToSampleData() {
    val seed = SeedDataProvider.buildInitialSeed()
    dao.replaceAllData(
      students = seed.students,
      subjects = seed.subjects,
      timetable = seed.timetable,
      scheduleChanges = seed.scheduleChanges,
      sessions = seed.sessions,
      records = seed.records,
      auditLogs = seed.auditLogs,
      settings = seed.settings,
    )
  }

  suspend fun addStudent(rollNo: String, name: String, section: String) {
    dao.insertStudent(
      StudentEntity(
        rollNo = rollNo.trim(),
        name = name.trim(),
        section = section.trim(),
      )
    )
  }

  suspend fun updateStudent(student: StudentEntity) {
    dao.updateStudent(student)
  }

  suspend fun deleteStudent(student: StudentEntity) {
    dao.deleteRecordsForStudent(student.id)
    dao.deleteAuditLogsForStudent(student.id)
    dao.deleteStudent(student)
  }

  suspend fun addSubject(code: String, name: String, facultyName: String) {
    dao.insertSubject(
      SubjectEntity(
        code = code.trim().uppercase(),
        name = name.trim(),
        facultyName = facultyName.trim(),
      )
    )
  }

  suspend fun updateSubject(subject: SubjectEntity) {
    dao.updateSubject(subject)
  }

  suspend fun deleteSubject(subject: SubjectEntity) {
    dao.deleteSubject(subject)
  }

  suspend fun addTimetablePeriod(dayOfWeek: Int, timeSlot: String, sortOrder: Int, subjectId: Long) {
    dao.insertTimetablePeriod(
      TimetablePeriodEntity(
        dayOfWeek = dayOfWeek,
        timeSlot = timeSlot.trim(),
        sortOrder = sortOrder,
        subjectId = subjectId,
      )
    )
  }

  suspend fun updateTimetablePeriod(period: TimetablePeriodEntity) {
    dao.updateTimetablePeriod(period)
  }

  suspend fun deleteTimetablePeriod(period: TimetablePeriodEntity) {
    dao.deleteTimetablePeriod(period)
  }

  suspend fun addScheduleChange(
    date: String,
    type: ScheduleChangeType,
    timeSlot: String,
    subjectId: Long?,
    note: String,
  ) {
    dao.insertScheduleChange(
      ScheduleChangeEntity(
        date = date,
        type = type,
        timeSlot = timeSlot,
        subjectId = subjectId,
        note = note.trim(),
      )
    )
  }

  suspend fun deleteScheduleChange(change: ScheduleChangeEntity) {
    dao.deleteScheduleChange(change)
  }

  suspend fun updateSettings(settings: ClassSettingsEntity) {
    dao.upsertSettings(settings)
  }

  /**
   * Saves or updates attendance for a session. Prevents duplicate entries for the same
   * (date, timeSlot, subjectId) by looking up any existing session first.
   */
  suspend fun saveSessionAttendance(
    date: String,
    timeSlot: String,
    subjectId: Long,
    subjectName: String,
    isExtraClass: Boolean,
    statusesByStudentId: Map<Long, AttendanceStatus>,
    actorName: String,
  ): Long {
    val now = System.currentTimeMillis()
    val existingSession = dao.findSession(date, timeSlot, subjectId)
    val sessionId =
      if (existingSession != null) {
        dao.updateSession(existingSession.copy(savedAt = now, savedBy = actorName))
        existingSession.id
      } else {
        dao.insertSession(
          AttendanceSessionEntity(
            date = date,
            timeSlot = timeSlot,
            subjectId = subjectId,
            isExtraClass = isExtraClass,
            savedAt = now,
            savedBy = actorName,
          )
        )
      }

    val existingRecords = dao.getRecordsForSession(sessionId).associateBy { it.studentId }
    val recordsToUpsert = mutableListOf<AttendanceRecordEntity>()
    val logsToInsert = mutableListOf<AuditLogEntity>()

    statusesByStudentId.forEach { (studentId, newStatus) ->
      val prev = existingRecords[studentId]
      if (prev == null) {
        recordsToUpsert.add(
          AttendanceRecordEntity(
            sessionId = sessionId,
            studentId = studentId,
            status = newStatus,
            updatedAt = now,
          )
        )
        logsToInsert.add(
          AuditLogEntity(
            studentId = studentId,
            sessionId = sessionId,
            date = date,
            subjectName = subjectName,
            newStatus = newStatus,
            previousStatus = null,
            actorName = actorName,
            timestamp = now,
            message = "Marked as ${if (newStatus == AttendanceStatus.PRESENT) "Present" else "Absent"} by $actorName",
          )
        )
      } else if (prev.status != newStatus) {
        recordsToUpsert.add(prev.copy(status = newStatus, updatedAt = now))
        logsToInsert.add(
          AuditLogEntity(
            studentId = studentId,
            sessionId = sessionId,
            date = date,
            subjectName = subjectName,
            newStatus = newStatus,
            previousStatus = prev.status,
            actorName = actorName,
            timestamp = now,
            message = "Updated to ${if (newStatus == AttendanceStatus.PRESENT) "Present" else "Absent"} by $actorName",
          )
        )
      }
    }

    if (recordsToUpsert.isNotEmpty()) {
      dao.insertRecords(recordsToUpsert)
    }
    if (logsToInsert.isNotEmpty()) {
      dao.insertAuditLogs(logsToInsert)
    }
    return sessionId
  }

  suspend fun updateSingleRecord(
    record: AttendanceRecordEntity,
    newStatus: AttendanceStatus,
    date: String,
    subjectName: String,
    actorName: String,
  ) {
    if (record.status == newStatus) return
    val now = System.currentTimeMillis()
    dao.updateRecord(record.copy(status = newStatus, updatedAt = now))
    dao.insertAuditLogs(
      listOf(
        AuditLogEntity(
          studentId = record.studentId,
          sessionId = record.sessionId,
          date = date,
          subjectName = subjectName,
          newStatus = newStatus,
          previousStatus = record.status,
          actorName = actorName,
          timestamp = now,
          message = "Updated to ${if (newStatus == AttendanceStatus.PRESENT) "Present" else "Absent"} by $actorName",
        )
      )
    )
  }

  suspend fun exportJsonBackup(): String {
    val students = dao.getAllStudentsOnce()
    val subjects = dao.getAllSubjectsOnce()
    val timetable = dao.getTimetablePeriodsOnce()
    val changes = dao.getScheduleChangesOnce()
    val sessions = dao.getAttendanceSessionsOnce()
    val records = dao.getAttendanceRecordsOnce()
    val logs = dao.getAuditLogsOnce()
    val settings = dao.getSettingsOnce() ?: ClassSettingsEntity()

    val root = JSONObject().apply {
      put("version", 1)
      put("exportedAt", System.currentTimeMillis())
      put("students", JSONArray().apply {
        students.forEach { s ->
          put(JSONObject().apply {
            put("id", s.id)
            put("rollNo", s.rollNo)
            put("name", s.name)
            put("section", s.section)
            put("isLeader", s.isLeader)
          })
        }
      })
      put("subjects", JSONArray().apply {
        subjects.forEach { s ->
          put(JSONObject().apply {
            put("id", s.id)
            put("code", s.code)
            put("name", s.name)
            put("facultyName", s.facultyName)
          })
        }
      })
      put("timetable", JSONArray().apply {
        timetable.forEach { t ->
          put(JSONObject().apply {
            put("id", t.id)
            put("dayOfWeek", t.dayOfWeek)
            put("timeSlot", t.timeSlot)
            put("sortOrder", t.sortOrder)
            put("subjectId", t.subjectId)
          })
        }
      })
      put("scheduleChanges", JSONArray().apply {
        changes.forEach { c ->
          put(JSONObject().apply {
            put("id", c.id)
            put("date", c.date)
            put("type", c.type.name)
            put("timeSlot", c.timeSlot)
            put("subjectId", c.subjectId ?: JSONObject.NULL)
            put("note", c.note)
            put("createdAt", c.createdAt)
          })
        }
      })
      put("sessions", JSONArray().apply {
        sessions.forEach { s ->
          put(JSONObject().apply {
            put("id", s.id)
            put("date", s.date)
            put("timeSlot", s.timeSlot)
            put("subjectId", s.subjectId)
            put("isExtraClass", s.isExtraClass)
            put("savedAt", s.savedAt)
            put("savedBy", s.savedBy)
          })
        }
      })
      put("records", JSONArray().apply {
        records.forEach { r ->
          put(JSONObject().apply {
            put("id", r.id)
            put("sessionId", r.sessionId)
            put("studentId", r.studentId)
            put("status", r.status.name)
            put("updatedAt", r.updatedAt)
          })
        }
      })
      put("auditLogs", JSONArray().apply {
        logs.forEach { l ->
          put(JSONObject().apply {
            put("id", l.id)
            put("studentId", l.studentId)
            put("sessionId", l.sessionId)
            put("date", l.date)
            put("subjectName", l.subjectName)
            put("newStatus", l.newStatus.name)
            put("previousStatus", l.previousStatus?.name ?: JSONObject.NULL)
            put("actorName", l.actorName)
            put("timestamp", l.timestamp)
            put("message", l.message)
          })
        }
      })
      put("settings", JSONObject().apply {
        put("universityName", settings.universityName)
        put("campusName", settings.campusName)
        put("sectionName", settings.sectionName)
        put("leaderName", settings.leaderName)
        put("leaderRole", settings.leaderRole)
        put("isDarkTheme", settings.isDarkTheme)
      })
    }
    return root.toString(2)
  }

  suspend fun restoreJsonBackup(rawJson: String): Result<Unit> = runCatching {
    val root = JSONObject(rawJson)
    val studentsArr = root.getJSONArray("students")
    val subjectsArr = root.getJSONArray("subjects")
    val timetableArr = root.getJSONArray("timetable")
    val changesArr = root.optJSONArray("scheduleChanges") ?: JSONArray()
    val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
    val recordsArr = root.optJSONArray("records") ?: JSONArray()
    val logsArr = root.optJSONArray("auditLogs") ?: JSONArray()
    val settingsObj = root.optJSONObject("settings")

    val students = List(studentsArr.length()) { i ->
      val o = studentsArr.getJSONObject(i)
      StudentEntity(
        id = o.getLong("id"),
        rollNo = o.getString("rollNo"),
        name = o.getString("name"),
        section = o.optString("section", "CSE 4-O23"),
        isLeader = o.optBoolean("isLeader", false),
      )
    }
    val subjects = List(subjectsArr.length()) { i ->
      val o = subjectsArr.getJSONObject(i)
      SubjectEntity(
        id = o.getLong("id"),
        code = o.getString("code"),
        name = o.getString("name"),
        facultyName = o.optString("facultyName", ""),
      )
    }
    val timetable = List(timetableArr.length()) { i ->
      val o = timetableArr.getJSONObject(i)
      TimetablePeriodEntity(
        id = o.getLong("id"),
        dayOfWeek = o.getInt("dayOfWeek"),
        timeSlot = o.getString("timeSlot"),
        sortOrder = o.getInt("sortOrder"),
        subjectId = o.getLong("subjectId"),
      )
    }
    val changes = List(changesArr.length()) { i ->
      val o = changesArr.getJSONObject(i)
      ScheduleChangeEntity(
        id = o.getLong("id"),
        date = o.getString("date"),
        type = ScheduleChangeType.valueOf(o.getString("type")),
        timeSlot = o.getString("timeSlot"),
        subjectId = if (o.isNull("subjectId")) null else o.getLong("subjectId"),
        note = o.optString("note", ""),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
      )
    }
    val sessions = List(sessionsArr.length()) { i ->
      val o = sessionsArr.getJSONObject(i)
      AttendanceSessionEntity(
        id = o.getLong("id"),
        date = o.getString("date"),
        timeSlot = o.getString("timeSlot"),
        subjectId = o.getLong("subjectId"),
        isExtraClass = o.optBoolean("isExtraClass", false),
        savedAt = o.optLong("savedAt", System.currentTimeMillis()),
        savedBy = o.optString("savedBy", "Class Leader"),
      )
    }
    val records = List(recordsArr.length()) { i ->
      val o = recordsArr.getJSONObject(i)
      AttendanceRecordEntity(
        id = o.getLong("id"),
        sessionId = o.getLong("sessionId"),
        studentId = o.getLong("studentId"),
        status = AttendanceStatus.valueOf(o.getString("status")),
        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
      )
    }
    val logs = List(logsArr.length()) { i ->
      val o = logsArr.getJSONObject(i)
      AuditLogEntity(
        id = o.getLong("id"),
        studentId = o.getLong("studentId"),
        sessionId = o.getLong("sessionId"),
        date = o.getString("date"),
        subjectName = o.getString("subjectName"),
        newStatus = AttendanceStatus.valueOf(o.getString("newStatus")),
        previousStatus =
          if (o.isNull("previousStatus")) null
          else AttendanceStatus.valueOf(o.getString("previousStatus")),
        actorName = o.optString("actorName", "Class Leader"),
        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
        message = o.getString("message"),
      )
    }
    val settings =
      if (settingsObj != null) {
        ClassSettingsEntity(
          id = 1,
          universityName = settingsObj.optString("universityName", "Rajiv Gandhi University of Knowledge Technologies"),
          campusName = settingsObj.optString("campusName", "Ongole"),
          sectionName = settingsObj.optString("sectionName", "CSE 4-O23"),
          leaderName = settingsObj.optString("leaderName", "Mahesh Janni"),
          leaderRole = settingsObj.optString("leaderRole", "Class Leader"),
          isDarkTheme = settingsObj.optBoolean("isDarkTheme", false),
        )
      } else {
        ClassSettingsEntity()
      }

    dao.replaceAllData(students, subjects, timetable, changes, sessions, records, logs, settings)
  }

  companion object {
    /**
     * Computes effective scheduled sessions for [date] combining weekly timetable,
     * schedule changes (Holiday, Cancelled, Faculty Leave, Extra Class), and saved sessions.
     */
    fun computeEffectiveSessions(
      date: String,
      subjects: List<SubjectEntity>,
      timetable: List<TimetablePeriodEntity>,
      scheduleChanges: List<ScheduleChangeEntity>,
      savedSessions: List<AttendanceSessionEntity>,
    ): List<EffectiveSession> {
      val subjectMap = subjects.associateBy { it.id }
      val dow = DateUtils.dayOfWeekMonToSun(date)
      val dayChanges = scheduleChanges.filter { it.date == date }
      val holidayChange = dayChanges.firstOrNull { it.type == ScheduleChangeType.HOLIDAY }

      val sessionsForDate = savedSessions.filter { it.date == date }
      val result = mutableListOf<EffectiveSession>()

      val dayPeriods = timetable.filter { it.dayOfWeek == dow }.sortedBy { it.sortOrder }
      dayPeriods.forEach { period ->
        val subject = subjectMap[period.subjectId] ?: return@forEach
        val cancelled =
          holidayChange != null ||
            dayChanges.any {
              it.type == ScheduleChangeType.CANCELLED &&
                (it.timeSlot == period.timeSlot || it.subjectId == period.subjectId)
            }
        val facultyLeave =
          dayChanges.firstOrNull {
            it.type == ScheduleChangeType.FACULTY_LEAVE &&
              (it.timeSlot == period.timeSlot || it.subjectId == period.subjectId)
          }
        val saved =
          sessionsForDate.firstOrNull {
            it.subjectId == period.subjectId && it.timeSlot == period.timeSlot
          }
        result.add(
          EffectiveSession(
            key = "$date|${period.timeSlot}|${period.subjectId}",
            date = date,
            timeSlot = period.timeSlot,
            subjectId = period.subjectId,
            subjectName = subject.name,
            subjectCode = subject.code,
            facultyName = subject.facultyName,
            isExtraClass = false,
            isCancelled = cancelled || facultyLeave != null,
            isHoliday = holidayChange != null,
            isFacultyLeave = facultyLeave != null,
            statusNote =
              when {
                holidayChange != null -> holidayChange.note.ifBlank { "Holiday" }
                facultyLeave != null -> facultyLeave.note.ifBlank { "Faculty Leave" }
                cancelled -> "Class Cancelled"
                else -> null
              },
            savedSessionId = if (holidayChange == null && !cancelled && facultyLeave == null) saved?.id else null,
          )
        )
      }

      // Add extra classes (unless holiday overrides)
      dayChanges
        .filter { it.type == ScheduleChangeType.EXTRA_CLASS && it.subjectId != null }
        .forEach { extra ->
          val subject = subjectMap[extra.subjectId] ?: return@forEach
          val saved =
            sessionsForDate.firstOrNull {
              it.subjectId == subject.id && it.timeSlot == extra.timeSlot
            }
          result.add(
            EffectiveSession(
              key = "$date|${extra.timeSlot}|${subject.id}",
              date = date,
              timeSlot = extra.timeSlot,
              subjectId = subject.id,
              subjectName = subject.name,
              subjectCode = subject.code,
              facultyName = subject.facultyName,
              isExtraClass = true,
              isCancelled = holidayChange != null,
              isHoliday = holidayChange != null,
              isFacultyLeave = false,
              statusNote = extra.note.ifBlank { "Extra Class" },
              savedSessionId = if (holidayChange == null) saved?.id else null,
            )
          )
        }

      // Include any saved sessions whose timetable slot was later modified so history remains accessible
      sessionsForDate.forEach { saved ->
        val exists = result.any { it.subjectId == saved.subjectId && it.timeSlot == saved.timeSlot }
        if (!exists && holidayChange == null) {
          val subject = subjectMap[saved.subjectId]
          if (subject != null) {
            result.add(
              EffectiveSession(
                key = "$date|${saved.timeSlot}|${saved.subjectId}",
                date = date,
                timeSlot = saved.timeSlot,
                subjectId = saved.subjectId,
                subjectName = subject.name,
                subjectCode = subject.code,
                facultyName = subject.facultyName,
                isExtraClass = saved.isExtraClass,
                isCancelled = false,
                isHoliday = false,
                isFacultyLeave = false,
                statusNote = null,
                savedSessionId = saved.id,
              )
            )
          }
        }
      }

      return result
    }
  }
}
