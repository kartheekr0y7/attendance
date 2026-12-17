package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AttendanceStatus
import com.example.data.model.DateUtils
import com.example.data.model.ScheduleChangeType
import com.example.data.repository.AttendanceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttendanceWorkflowTest {

  private lateinit var db: AppDatabase
  private lateinit var repo: AttendanceRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = AttendanceRepository(db.attendanceDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun seedCreates75StudentsAndPreventsDuplicateSessions() = runTest {
    repo.ensureSeeded()
    val students = repo.students.first()
    assertEquals(75, students.size)
    assertEquals("233", students[0].rollNo)
    assertEquals("Yathish Kumar", students[0].name)
    assertEquals("254", students[1].rollNo)
    assertEquals("Mahesh Janni", students[1].name)

    val date = DateUtils.mostRecentWeekday()
    val subjects = repo.subjects.first()
    val ds = subjects.first { it.name == "Data Structures" }

    val statusMap1 = students.associate { it.id to AttendanceStatus.PRESENT }
    val sessionId1 = repo.saveSessionAttendance(
      date = date,
      timeSlot = "10:00 – 11:00 AM",
      subjectId = ds.id,
      subjectName = ds.name,
      isExtraClass = false,
      statusesByStudentId = statusMap1,
      actorName = "Mahesh Janni",
    )

    val statusMap2 = students.associate {
      it.id to if (it.rollNo == "888") AttendanceStatus.ABSENT else AttendanceStatus.PRESENT
    }
    val sessionId2 = repo.saveSessionAttendance(
      date = date,
      timeSlot = "10:00 – 11:00 AM",
      subjectId = ds.id,
      subjectName = ds.name,
      isExtraClass = false,
      statusesByStudentId = statusMap2,
      actorName = "Mahesh Janni",
    )

    assertEquals("Duplicate session should update existing session ID", sessionId1, sessionId2)
    val records = db.attendanceDao().getRecordsForSession(sessionId1)
    assertEquals(75, records.size)
  }

  @Test
  fun holidayAndCancelledClassesAreNotConductableAndBackupRestores() = runTest {
    repo.ensureSeeded()
    val date = DateUtils.mostRecentWeekday()
    repo.addScheduleChange(
      date = date,
      type = ScheduleChangeType.HOLIDAY,
      timeSlot = "All Day",
      subjectId = null,
      note = "Pongal Holiday",
    )

    val effective = AttendanceRepository.computeEffectiveSessions(
      date = date,
      subjects = repo.subjects.first(),
      timetable = repo.timetable.first(),
      scheduleChanges = repo.scheduleChanges.first(),
      savedSessions = repo.sessions.first(),
    )

    assertTrue(effective.isNotEmpty())
    assertTrue(effective.all { !it.isConductable && it.isHoliday })

    val backupJson = repo.exportJsonBackup()
    repo.deleteStudent(repo.students.first().last())
    assertEquals(74, repo.students.first().size)

    val restoreResult = repo.restoreJsonBackup(backupJson)
    assertTrue(restoreResult.isSuccess)
    assertEquals(75, repo.students.first().size)
    assertFalse(backupJson.isBlank())
  }
}
