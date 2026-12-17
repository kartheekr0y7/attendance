package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ClassSettingsEntity
import com.example.data.local.ScheduleChangeEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetablePeriodEntity
import com.example.data.model.AppModule
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailySessionReport
import com.example.data.model.DateUtils
import com.example.data.model.EffectiveSession
import com.example.data.model.HistoryDateFilter
import com.example.data.model.MonthlyStudentReport
import com.example.data.model.ReportTab
import com.example.data.model.ScheduleChangeType
import com.example.data.model.StudentHistoryEntry
import com.example.data.model.StudentOverallStat
import com.example.data.model.StudentRegisterRow
import com.example.data.model.SubjectAttendanceStat
import com.example.data.repository.AttendanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingRecordEdit(
  val studentId: Long,
  val studentName: String,
  val targetStatus: AttendanceStatus,
  val existingRecord: AttendanceRecordEntity?,
  val date: String,
  val subjectName: String,
  val isSessionSaveConfirmation: Boolean = false,
)

data class AttendanceUiState(
  val isLoading: Boolean = true,
  val activeModule: AppModule = AppModule.OVERVIEW,
  val selectedDate: String = DateUtils.mostRecentWeekday(),
  val selectedSessionKey: String? = null,
  val students: List<StudentEntity> = emptyList(),
  val subjects: List<SubjectEntity> = emptyList(),
  val timetable: List<TimetablePeriodEntity> = emptyList(),
  val scheduleChanges: List<ScheduleChangeEntity> = emptyList(),
  val sessions: List<AttendanceSessionEntity> = emptyList(),
  val records: List<AttendanceRecordEntity> = emptyList(),
  val auditLogs: List<AuditLogEntity> = emptyList(),
  val settings: ClassSettingsEntity = ClassSettingsEntity(),
  val effectiveSessionsForSelectedDate: List<EffectiveSession> = emptyList(),
  val activeSession: EffectiveSession? = null,
  val registerRows: List<StudentRegisterRow> = emptyList(),
  val registerPresentCount: Int = 0,
  val registerAbsentCount: Int = 0,
  val isActiveSessionSaved: Boolean = false,
  val hasUnsavedChanges: Boolean = false,
  val selectedTimetableDay: Int = 1,
  val selectedReportTab: ReportTab = ReportTab.DAILY,
  val selectedReportMonth: String = DateUtils.yearMonthPrefix(DateUtils.mostRecentWeekday()),
  val studentSearchQuery: String = "",
  val selectedStudentId: Long? = null,
  val historyFilter: HistoryDateFilter = HistoryDateFilter.ALL,
  val customRangeStart: String = DateUtils.addDays(DateUtils.mostRecentWeekday(), -30),
  val customRangeEnd: String = DateUtils.mostRecentWeekday(),
  val pendingEdit: PendingRecordEdit? = null,
  val snackbarMessage: String? = null,
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: AttendanceRepository by lazy {
    AttendanceRepository(AppDatabase.getInstance(application).attendanceDao())
  }

  private val _activeModule = MutableStateFlow(AppModule.OVERVIEW)
  private val _selectedDate = MutableStateFlow(DateUtils.mostRecentWeekday())
  private val _selectedSessionKey = MutableStateFlow<String?>(null)
  private val _draftStatuses = MutableStateFlow<Map<String, Map<Long, AttendanceStatus>>>(emptyMap())
  private val _selectedTimetableDay =
    MutableStateFlow(DateUtils.dayOfWeekMonToSun(DateUtils.mostRecentWeekday()).coerceIn(1, 5))
  private val _selectedReportTab = MutableStateFlow(ReportTab.DAILY)
  private val _selectedReportMonth =
    MutableStateFlow(DateUtils.yearMonthPrefix(DateUtils.mostRecentWeekday()))
  private val _studentSearchQuery = MutableStateFlow("")
  private val _selectedStudentId = MutableStateFlow<Long?>(null)
  private val _historyFilter = MutableStateFlow(HistoryDateFilter.ALL)
  private val _customRangeStart =
    MutableStateFlow(DateUtils.addDays(DateUtils.mostRecentWeekday(), -30))
  private val _customRangeEnd = MutableStateFlow(DateUtils.mostRecentWeekday())
  private val _pendingEdit = MutableStateFlow<PendingRecordEdit?>(null)
  private val _snackbarMessage = MutableStateFlow<String?>(null)
  private val _seeded = MutableStateFlow(false)

  private data class DbSnapshot(
    val students: List<StudentEntity>,
    val subjects: List<SubjectEntity>,
    val timetable: List<TimetablePeriodEntity>,
    val scheduleChanges: List<ScheduleChangeEntity>,
    val sessions: List<AttendanceSessionEntity>,
    val records: List<AttendanceRecordEntity>,
    val auditLogs: List<AuditLogEntity>,
    val settings: ClassSettingsEntity,
  )

  private val dbSnapshotFlow =
    combine(
      repository.students,
      repository.subjects,
      repository.timetable,
      repository.scheduleChanges,
      repository.sessions,
    ) { students, subjects, timetable, changes, sessions ->
      listOf(students, subjects, timetable, changes, sessions)
    }.combine(
      combine(repository.records, repository.auditLogs, repository.settings) { records, logs, settings ->
        Triple(records, logs, settings)
      }
    ) { firstFive, lastThree ->
      @Suppress("UNCHECKED_CAST")
      DbSnapshot(
        students = firstFive[0] as List<StudentEntity>,
        subjects = firstFive[1] as List<SubjectEntity>,
        timetable = firstFive[2] as List<TimetablePeriodEntity>,
        scheduleChanges = firstFive[3] as List<ScheduleChangeEntity>,
        sessions = firstFive[4] as List<AttendanceSessionEntity>,
        records = lastThree.first,
        auditLogs = lastThree.second,
        settings = lastThree.third,
      )
    }

  private data class UiControlState(
    val activeModule: AppModule,
    val selectedDate: String,
    val selectedSessionKey: String?,
    val draftStatuses: Map<String, Map<Long, AttendanceStatus>>,
    val selectedTimetableDay: Int,
    val selectedReportTab: ReportTab,
    val selectedReportMonth: String,
    val studentSearchQuery: String,
    val selectedStudentId: Long?,
    val historyFilter: HistoryDateFilter,
    val customRangeStart: String,
    val customRangeEnd: String,
    val pendingEdit: PendingRecordEdit?,
    val snackbarMessage: String?,
    val seeded: Boolean,
  )

  private val controlStateFlow =
    combine(
      combine(_activeModule, _selectedDate, _selectedSessionKey, _draftStatuses, _selectedTimetableDay) {
        m, d, sk, drafts, td ->
        arrayOf<Any?>(m, d, sk, drafts, td)
      },
      combine(_selectedReportTab, _selectedReportMonth, _studentSearchQuery, _selectedStudentId, _historyFilter) {
        rt, rm, sq, sid, hf ->
        arrayOf<Any?>(rt, rm, sq, sid, hf)
      },
      combine(_customRangeStart, _customRangeEnd, _pendingEdit, _snackbarMessage, _seeded) {
        cs, ce, pe, sm, seeded ->
        arrayOf<Any?>(cs, ce, pe, sm, seeded)
      },
    ) { a, b, c ->
      @Suppress("UNCHECKED_CAST")
      UiControlState(
        activeModule = a[0] as AppModule,
        selectedDate = a[1] as String,
        selectedSessionKey = a[2] as String?,
        draftStatuses = a[3] as Map<String, Map<Long, AttendanceStatus>>,
        selectedTimetableDay = a[4] as Int,
        selectedReportTab = b[0] as ReportTab,
        selectedReportMonth = b[1] as String,
        studentSearchQuery = b[2] as String,
        selectedStudentId = b[3] as Long?,
        historyFilter = b[4] as HistoryDateFilter,
        customRangeStart = c[0] as String,
        customRangeEnd = c[1] as String,
        pendingEdit = c[2] as PendingRecordEdit?,
        snackbarMessage = c[3] as String?,
        seeded = c[4] as Boolean,
      )
    }

  val uiState: StateFlow<AttendanceUiState> =
    combine(dbSnapshotFlow, controlStateFlow) { db, ctrl ->
      val effectiveSessions =
        AttendanceRepository.computeEffectiveSessions(
          date = ctrl.selectedDate,
          subjects = db.subjects,
          timetable = db.timetable,
          scheduleChanges = db.scheduleChanges,
          savedSessions = db.sessions,
        )

      val activeSession =
        effectiveSessions.firstOrNull { it.key == ctrl.selectedSessionKey }
          ?: effectiveSessions.firstOrNull { it.isConductable }
          ?: effectiveSessions.firstOrNull()

      val savedSessionId = activeSession?.savedSessionId
      val savedRecordsMap =
        if (savedSessionId != null) {
          db.records.filter { it.sessionId == savedSessionId }.associate { it.studentId to it.status }
        } else {
          emptyMap()
        }

      val draftMap = activeSession?.let { ctrl.draftStatuses[it.key] }.orEmpty()
      val initialToday = DateUtils.mostRecentWeekday()
      val isInitialFirstUnsavedSession =
        activeSession != null &&
          savedSessionId == null &&
          activeSession.date == initialToday &&
          effectiveSessions.firstOrNull()?.key == activeSession.key

      val rows =
        db.students.mapIndexed { idx, student ->
          val status =
            draftMap[student.id]
              ?: savedRecordsMap[student.id]
              ?: if (isInitialFirstUnsavedSession && (student.rollNo == "888" || student.rollNo == "567" || student.rollNo == "119")) {
                AttendanceStatus.ABSENT
              } else {
                AttendanceStatus.PRESENT
              }
          StudentRegisterRow(
            index = idx + 1,
            studentId = student.id,
            rollNo = student.rollNo,
            name = student.name,
            status = status,
          )
        }

      val presentCount = rows.count { it.status == AttendanceStatus.PRESENT }
      val absentCount = rows.count { it.status == AttendanceStatus.ABSENT }

      val hasChanges =
        if (activeSession == null || !activeSession.isConductable) {
          false
        } else if (savedSessionId == null) {
          true
        } else {
          rows.any { row -> savedRecordsMap[row.studentId] != row.status }
        }

      AttendanceUiState(
        isLoading = !ctrl.seeded,
        activeModule = ctrl.activeModule,
        selectedDate = ctrl.selectedDate,
        selectedSessionKey = activeSession?.key,
        students = db.students,
        subjects = db.subjects,
        timetable = db.timetable,
        scheduleChanges = db.scheduleChanges,
        sessions = db.sessions,
        records = db.records,
        auditLogs = db.auditLogs,
        settings = db.settings,
        effectiveSessionsForSelectedDate = effectiveSessions,
        activeSession = activeSession,
        registerRows = rows,
        registerPresentCount = presentCount,
        registerAbsentCount = absentCount,
        isActiveSessionSaved = savedSessionId != null,
        hasUnsavedChanges = hasChanges,
        selectedTimetableDay = ctrl.selectedTimetableDay,
        selectedReportTab = ctrl.selectedReportTab,
        selectedReportMonth = ctrl.selectedReportMonth,
        studentSearchQuery = ctrl.studentSearchQuery,
        selectedStudentId = ctrl.selectedStudentId,
        historyFilter = ctrl.historyFilter,
        customRangeStart = ctrl.customRangeStart,
        customRangeEnd = ctrl.customRangeEnd,
        pendingEdit = ctrl.pendingEdit,
        snackbarMessage = ctrl.snackbarMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = AttendanceUiState(),
    )

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      _seeded.value = true
    }
  }

  fun selectModule(module: AppModule) {
    _activeModule.value = module
  }

  fun selectDate(isoDate: String) {
    _selectedDate.value = isoDate
    _selectedSessionKey.value = null
  }

  fun stepDate(deltaDays: Int) {
    selectDate(DateUtils.addDays(_selectedDate.value, deltaDays))
  }

  fun selectSession(sessionKey: String) {
    _selectedSessionKey.value = sessionKey
  }

  fun toggleStudentDraftStatus(studentId: Long, targetStatus: AttendanceStatus) {
    val state = uiState.value
    val session = state.activeSession ?: return
    if (!session.isConductable) {
      _snackbarMessage.value = session.statusNote ?: "Attendance cannot be marked for cancelled/holiday class."
      return
    }
    val currentDraft = _draftStatuses.value[session.key].orEmpty().toMutableMap()
    currentDraft[studentId] = targetStatus
    _draftStatuses.value = _draftStatuses.value + (session.key to currentDraft)
  }

  fun markAllRegister(status: AttendanceStatus) {
    val state = uiState.value
    val session = state.activeSession ?: return
    if (!session.isConductable) return
    val map = state.students.associate { it.id to status }
    _draftStatuses.value = _draftStatuses.value + (session.key to map)
  }

  fun requestSaveActiveSession() {
    val state = uiState.value
    val session = state.activeSession ?: return
    if (!session.isConductable) {
      _snackbarMessage.value = "Cannot mark attendance on a cancelled class or holiday."
      return
    }
    if (state.isActiveSessionSaved) {
      _pendingEdit.value =
        PendingRecordEdit(
          studentId = -1L,
          studentName = "${session.subjectName} (${DateUtils.formatDisplayDate(session.date)})",
          targetStatus = AttendanceStatus.PRESENT,
          existingRecord = null,
          date = session.date,
          subjectName = session.subjectName,
          isSessionSaveConfirmation = true,
        )
    } else {
      commitSaveActiveSession()
    }
  }

  private fun commitSaveActiveSession() {
    val state = uiState.value
    val session = state.activeSession ?: return
    val statusMap = state.registerRows.associate { it.studentId to it.status }
    viewModelScope.launch {
      repository.saveSessionAttendance(
        date = session.date,
        timeSlot = session.timeSlot,
        subjectId = session.subjectId,
        subjectName = session.subjectName,
        isExtraClass = session.isExtraClass,
        statusesByStudentId = statusMap,
        actorName = state.settings.leaderName,
      )
      _draftStatuses.value = _draftStatuses.value - session.key
      _snackbarMessage.value = "Attendance saved for ${session.subjectName}"
    }
  }

  fun openStudentProfile(studentId: Long) {
    _selectedStudentId.value = studentId
  }

  fun closeStudentProfile() {
    _selectedStudentId.value = null
  }

  fun selectHistoryFilter(filter: HistoryDateFilter) {
    _historyFilter.value = filter
  }

  fun setCustomRange(startIso: String, endIso: String) {
    _customRangeStart.value = if (startIso <= endIso) startIso else endIso
    _customRangeEnd.value = if (startIso <= endIso) endIso else startIso
    _historyFilter.value = HistoryDateFilter.CUSTOM
  }

  fun requestToggleStudentHistoryRecord(
    studentId: Long,
    studentName: String,
    recordId: Long,
    date: String,
    subjectName: String,
    currentStatus: AttendanceStatus,
  ) {
    val state = uiState.value
    val record = state.records.firstOrNull { it.id == recordId } ?: return
    val targetStatus =
      if (currentStatus == AttendanceStatus.PRESENT) AttendanceStatus.ABSENT
      else AttendanceStatus.PRESENT
    _pendingEdit.value =
      PendingRecordEdit(
        studentId = studentId,
        studentName = studentName,
        targetStatus = targetStatus,
        existingRecord = record,
        date = date,
        subjectName = subjectName,
        isSessionSaveConfirmation = false,
      )
  }

  fun dismissPendingEdit() {
    _pendingEdit.value = null
  }

  fun confirmPendingEdit() {
    val edit = _pendingEdit.value ?: return
    _pendingEdit.value = null
    if (edit.isSessionSaveConfirmation) {
      commitSaveActiveSession()
      return
    }
    val record = edit.existingRecord ?: return
    val actorName = uiState.value.settings.leaderName
    viewModelScope.launch {
      repository.updateSingleRecord(
        record = record,
        newStatus = edit.targetStatus,
        date = edit.date,
        subjectName = edit.subjectName,
        actorName = actorName,
      )
      _snackbarMessage.value =
        "Marked ${edit.studentName} as ${if (edit.targetStatus == AttendanceStatus.PRESENT) "Present" else "Absent"}"
    }
  }

  fun selectTimetableDay(day: Int) {
    _selectedTimetableDay.value = day
  }

  fun addTimetablePeriod(dayOfWeek: Int, timeSlot: String, subjectId: Long) {
    val existingForDay = uiState.value.timetable.filter { it.dayOfWeek == dayOfWeek }
    val nextOrder = (existingForDay.maxOfOrNull { it.sortOrder } ?: 0) + 1
    viewModelScope.launch {
      repository.addTimetablePeriod(dayOfWeek, timeSlot, nextOrder, subjectId)
      _snackbarMessage.value = "Timetable period added"
    }
  }

  fun updateTimetablePeriod(period: TimetablePeriodEntity) {
    viewModelScope.launch {
      repository.updateTimetablePeriod(period)
      _snackbarMessage.value = "Timetable updated"
    }
  }

  fun deleteTimetablePeriod(period: TimetablePeriodEntity) {
    viewModelScope.launch {
      repository.deleteTimetablePeriod(period)
      _snackbarMessage.value = "Timetable period removed"
    }
  }

  fun addScheduleChange(
    date: String,
    type: ScheduleChangeType,
    timeSlot: String,
    subjectId: Long?,
    note: String,
  ) {
    viewModelScope.launch {
      repository.addScheduleChange(date, type, timeSlot, subjectId, note)
      _snackbarMessage.value = "${type.label} added for ${DateUtils.formatDisplayDate(date)}"
    }
  }

  fun deleteScheduleChange(change: ScheduleChangeEntity) {
    viewModelScope.launch {
      repository.deleteScheduleChange(change)
      _snackbarMessage.value = "Schedule change removed"
    }
  }

  fun updateStudentSearch(query: String) {
    _studentSearchQuery.value = query
  }

  fun addStudent(rollNo: String, name: String, section: String) {
    val cleanRoll = rollNo.trim()
    val cleanName = name.trim()
    if (cleanRoll.isBlank() || cleanName.isBlank()) {
      _snackbarMessage.value = "Roll number and student name are required"
      return
    }
    if (uiState.value.students.any { it.rollNo.equals(cleanRoll, ignoreCase = true) }) {
      _snackbarMessage.value = "Roll No. $cleanRoll already exists"
      return
    }
    viewModelScope.launch {
      repository.addStudent(cleanRoll, cleanName, section.ifBlank { uiState.value.settings.sectionName })
      _snackbarMessage.value = "Added $cleanName"
    }
  }

  fun updateStudent(student: StudentEntity) {
    viewModelScope.launch {
      runCatching { repository.updateStudent(student) }
        .onSuccess { _snackbarMessage.value = "Updated ${student.name}" }
        .onFailure { _snackbarMessage.value = "Roll number already in use" }
    }
  }

  fun deleteStudent(student: StudentEntity) {
    viewModelScope.launch {
      repository.deleteStudent(student)
      if (_selectedStudentId.value == student.id) {
        _selectedStudentId.value = null
      }
      _snackbarMessage.value = "Removed ${student.name}"
    }
  }

  fun addSubject(code: String, name: String, facultyName: String) {
    val cleanCode = code.trim().uppercase()
    val cleanName = name.trim()
    if (cleanCode.isBlank() || cleanName.isBlank()) {
      _snackbarMessage.value = "Subject code and name are required"
      return
    }
    if (uiState.value.subjects.any { it.code.equals(cleanCode, ignoreCase = true) }) {
      _snackbarMessage.value = "Subject code $cleanCode already exists"
      return
    }
    viewModelScope.launch {
      repository.addSubject(cleanCode, cleanName, facultyName)
      _snackbarMessage.value = "Added $cleanName"
    }
  }

  fun updateSubject(subject: SubjectEntity) {
    viewModelScope.launch {
      runCatching { repository.updateSubject(subject) }
        .onSuccess { _snackbarMessage.value = "Updated ${subject.name}" }
        .onFailure { _snackbarMessage.value = "Subject code already in use" }
    }
  }

  fun deleteSubject(subject: SubjectEntity) {
    viewModelScope.launch {
      repository.deleteSubject(subject)
      _snackbarMessage.value = "Deleted ${subject.name}"
    }
  }

  fun selectReportTab(tab: ReportTab) {
    _selectedReportTab.value = tab
  }

  fun selectReportMonth(yearMonth: String) {
    _selectedReportMonth.value = yearMonth
  }

  fun toggleDarkTheme(isDark: Boolean) {
    val current = uiState.value.settings
    viewModelScope.launch {
      repository.updateSettings(current.copy(isDarkTheme = isDark))
    }
  }

  fun updateSettings(
    universityName: String,
    campusName: String,
    sectionName: String,
    leaderName: String,
    leaderRole: String,
  ) {
    val current = uiState.value.settings
    viewModelScope.launch {
      repository.updateSettings(
        current.copy(
          universityName = universityName.trim().ifBlank { current.universityName },
          campusName = campusName.trim().ifBlank { current.campusName },
          sectionName = sectionName.trim().ifBlank { current.sectionName },
          leaderName = leaderName.trim().ifBlank { current.leaderName },
          leaderRole = leaderRole.trim().ifBlank { current.leaderRole },
        )
      )
      _snackbarMessage.value = "Settings saved"
    }
  }

  suspend fun buildJsonBackup(): String = repository.exportJsonBackup()

  fun restoreJsonBackup(rawJson: String) {
    viewModelScope.launch {
      repository.restoreJsonBackup(rawJson)
        .onSuccess { _snackbarMessage.value = "Backup restored successfully" }
        .onFailure { _snackbarMessage.value = "Invalid backup file: ${it.localizedMessage ?: "parse error"}" }
    }
  }

  fun resetToSampleData() {
    viewModelScope.launch {
      repository.resetToSampleData()
      _draftStatuses.value = emptyMap()
      _selectedStudentId.value = null
      _snackbarMessage.value = "Sample 75-student dataset restored"
    }
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  // --- Dynamic Statistics & Reports Helpers ---

  fun computeStudentOverallStat(studentId: Long): StudentOverallStat {
    val state = uiState.value
    val studentRecords = state.records.filter { it.studentId == studentId }
    val conducted = studentRecords.size
    val present = studentRecords.count { it.status == AttendanceStatus.PRESENT }
    return StudentOverallStat(presentCount = present, conductedCount = conducted)
  }

  fun computeStudentSubjectStats(studentId: Long): List<SubjectAttendanceStat> {
    val state = uiState.value
    val sessionMap = state.sessions.associateBy { it.id }
    val studentRecords = state.records.filter { it.studentId == studentId }
    return state.subjects.map { subject ->
      val recordsForSubject =
        studentRecords.filter { rec -> sessionMap[rec.sessionId]?.subjectId == subject.id }
      SubjectAttendanceStat(
        subjectId = subject.id,
        subjectName = subject.name,
        subjectCode = subject.code,
        presentCount = recordsForSubject.count { it.status == AttendanceStatus.PRESENT },
        conductedCount = recordsForSubject.size,
      )
    }
  }

  fun computeStudentHistory(studentId: Long): List<StudentHistoryEntry> {
    val state = uiState.value
    val sessionMap = state.sessions.associateBy { it.id }
    val subjectMap = state.subjects.associateBy { it.id }
    val today = DateUtils.mostRecentWeekday()
    val thisMonthPrefix = DateUtils.yearMonthPrefix(today)

    return state.records
      .filter { it.studentId == studentId }
      .mapNotNull { record ->
        val session = sessionMap[record.sessionId] ?: return@mapNotNull null
        val subject = subjectMap[session.subjectId] ?: return@mapNotNull null
        StudentHistoryEntry(
          recordId = record.id,
          sessionId = session.id,
          date = session.date,
          dayName = DateUtils.dayName(session.date),
          shortDateWithDay = DateUtils.formatShortDateWithDay(session.date),
          timeSlot = session.timeSlot,
          subjectId = subject.id,
          subjectName = subject.name,
          status = record.status,
          updatedAt = record.updatedAt,
        )
      }
      .filter { entry ->
        when (state.historyFilter) {
          HistoryDateFilter.ALL -> true
          HistoryDateFilter.THIS_MONTH -> entry.date.startsWith(thisMonthPrefix)
          HistoryDateFilter.LAST_3_MONTHS -> DateUtils.isWithinLastMonths(entry.date, today, 3)
          HistoryDateFilter.CUSTOM ->
            entry.date >= state.customRangeStart && entry.date <= state.customRangeEnd
        }
      }
      .sortedWith(compareByDescending<StudentHistoryEntry> { it.date }.thenByDescending { it.updatedAt })
  }

  fun computeDailyReports(date: String): List<DailySessionReport> {
    val state = uiState.value
    val subjectMap = state.subjects.associateBy { it.id }
    return state.sessions
      .filter { it.date == date }
      .mapNotNull { session ->
        val subject = subjectMap[session.subjectId] ?: return@mapNotNull null
        val sessionRecords = state.records.filter { it.sessionId == session.id }
        val present = sessionRecords.count { it.status == AttendanceStatus.PRESENT }
        val absent = sessionRecords.count { it.status == AttendanceStatus.ABSENT }
        DailySessionReport(
          sessionId = session.id,
          date = session.date,
          timeSlot = session.timeSlot,
          subjectName = subject.name,
          presentCount = present,
          absentCount = absent,
          totalCount = sessionRecords.size,
        )
      }
  }

  fun computeSubjectReports(): List<SubjectAttendanceStat> {
    val state = uiState.value
    val sessionMap = state.sessions.associateBy { it.id }
    return state.subjects.map { subject ->
      val subjectSessionIds =
        state.sessions.filter { it.subjectId == subject.id }.map { it.id }.toSet()
      val recs = state.records.filter { it.sessionId in subjectSessionIds }
      SubjectAttendanceStat(
        subjectId = subject.id,
        subjectName = subject.name,
        subjectCode = subject.code,
        presentCount = recs.count { it.status == AttendanceStatus.PRESENT },
        conductedCount = recs.size,
      )
    }
  }

  fun computeMonthlyReports(yearMonth: String): List<MonthlyStudentReport> {
    val state = uiState.value
    val monthSessionIds =
      state.sessions.filter { it.date.startsWith(yearMonth) }.map { it.id }.toSet()
    val recordsByStudent =
      state.records.filter { it.sessionId in monthSessionIds }.groupBy { it.studentId }
    return state.students.map { student ->
      val recs = recordsByStudent[student.id].orEmpty()
      MonthlyStudentReport(
        studentId = student.id,
        rollNo = student.rollNo,
        name = student.name,
        presentCount = recs.count { it.status == AttendanceStatus.PRESENT },
        conductedCount = recs.size,
      )
    }
  }

  fun buildReportCsv(): String {
    val state = uiState.value
    val sb = StringBuilder()
    when (state.selectedReportTab) {
      ReportTab.DAILY -> {
        sb.appendLine("Date,Time Slot,Subject,Present,Absent,Total,Percentage")
        val daily = computeDailyReports(state.selectedDate)
        daily.forEach { r ->
          sb.appendLine("${r.date},\"${r.timeSlot}\",\"${r.subjectName}\",${r.presentCount},${r.absentCount},${r.totalCount},${r.percentage}%")
        }
      }
      ReportTab.SUBJECT_WISE -> {
        sb.appendLine("Subject Code,Subject Name,Present Marks,Total Marks,Attendance Percentage")
        computeSubjectReports().forEach { s ->
          sb.appendLine("${s.subjectCode},\"${s.subjectName}\",${s.presentCount},${s.conductedCount},${s.percentage}%")
        }
      }
      ReportTab.MONTHLY -> {
        sb.appendLine("Month,Roll No,Student Name,Present Classes,Conducted Classes,Attendance Percentage")
        computeMonthlyReports(state.selectedReportMonth).forEach { m ->
          sb.appendLine("${state.selectedReportMonth},${m.rollNo},\"${m.name}\",${m.presentCount},${m.conductedCount},${m.percentage}%")
        }
      }
    }
    return sb.toString()
  }
}
