package com.example.data.local

import com.example.data.model.AttendanceStatus
import com.example.data.model.DateUtils
import com.example.data.model.ScheduleChangeType

object SeedDataProvider {

  data class SeedBundle(
    val students: List<StudentEntity>,
    val subjects: List<SubjectEntity>,
    val timetable: List<TimetablePeriodEntity>,
    val scheduleChanges: List<ScheduleChangeEntity>,
    val sessions: List<AttendanceSessionEntity>,
    val records: List<AttendanceRecordEntity>,
    val auditLogs: List<AuditLogEntity>,
    val settings: ClassSettingsEntity,
  )

  fun buildInitialSeed(referenceDateIso: String = DateUtils.mostRecentWeekday()): SeedBundle {
    val students = build75Students()
    val subjects = buildSubjects()
    val timetable = buildWeeklyTimetable()

    val yesterday = previousWeekday(referenceDateIso, 1)
    val twoDaysAgo = previousWeekday(referenceDateIso, 2)
    val threeDaysAgo = previousWeekday(referenceDateIso, 3)

    val scheduleChanges = listOf(
      ScheduleChangeEntity(
        id = 1L,
        date = referenceDateIso,
        type = ScheduleChangeType.EXTRA_CLASS,
        timeSlot = "3:00 – 4:00 PM",
        subjectId = 1L,
        note = "Lab problem solving & tree traversals",
      ),
      ScheduleChangeEntity(
        id = 2L,
        date = threeDaysAgo,
        type = ScheduleChangeType.CANCELLED,
        timeSlot = "2:00 – 3:00 PM",
        subjectId = 4L,
        note = "Department seminar",
      ),
    )

    // Build 18 past weekdays of conducted sessions (excluding today's current 10-11 AM session so Overview shows "Attendance Due")
    val sessions = mutableListOf<AttendanceSessionEntity>()
    val records = mutableListOf<AttendanceRecordEntity>()
    val auditLogs = mutableListOf<AuditLogEntity>()

    var sessionIdCounter = 1L
    var recordIdCounter = 1L
    var auditIdCounter = 1L
    val now = System.currentTimeMillis()

    // Collect 18 past weekdays (skipping referenceDateIso so today's register stays ready to mark!)
    val pastWeekdays = mutableListOf<String>()
    var cursor = previousWeekday(referenceDateIso, 1)
    repeat(18) {
      pastWeekdays.add(cursor)
      cursor = previousWeekday(cursor, 1)
    }

    // Create ~3 conducted sessions per past weekday (total ~53 conducted sessions across subjects)
    for ((dayIndex, isoDate) in pastWeekdays.withIndex()) {
      val dow = DateUtils.dayOfWeekMonToSun(isoDate)
      val dayPeriods = timetable.filter { it.dayOfWeek == dow }
      for ((periodIdx, period) in dayPeriods.withIndex()) {
        // Respect the cancelled change on threeDaysAgo 2-3 PM
        if (isoDate == threeDaysAgo && period.subjectId == 4L && period.timeSlot == "2:00 – 3:00 PM") {
          continue
        }
        val sessionId = sessionIdCounter++
        val savedTimestamp = now - ((dayIndex + 1) * 86_400_000L) + (periodIdx * 3_600_000L)
        sessions.add(
          AttendanceSessionEntity(
            id = sessionId,
            date = isoDate,
            timeSlot = period.timeSlot,
            subjectId = period.subjectId,
            isExtraClass = false,
            savedAt = savedTimestamp,
            savedBy = "Mahesh Janni",
          )
        )

        for ((studentIdx, student) in students.withIndex()) {
          // Deterministic realistic attendance pattern:
          // Mahesh Janni (id=2) has ~96% attendance; Gowtham Reddy (id=3) & Siva Teja (id=7) ~84%, others 86%-98%
          val isAbsent = when (student.id) {
            2L -> (sessionId == 6L || sessionId == 23L || sessionId == 44L) // 3 absences across ~53+ classes
            3L, 7L -> ((sessionId + studentIdx) % 7L == 0L)
            else -> ((sessionId * 7 + studentIdx * 3) % 19L == 0L)
          }
          val status = if (isAbsent) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT
          records.add(
            AttendanceRecordEntity(
              id = recordIdCounter++,
              sessionId = sessionId,
              studentId = student.id,
              status = status,
              updatedAt = savedTimestamp,
            )
          )

          // Add clean audit log entries for recent sessions for top students so Student Profile Recent Updates is rich
          if (dayIndex < 2 && student.id <= 8L) {
            val subjectName = subjects.first { it.id == period.subjectId }.name
            auditLogs.add(
              AuditLogEntity(
                id = auditIdCounter++,
                studentId = student.id,
                sessionId = sessionId,
                date = isoDate,
                subjectName = subjectName,
                newStatus = status,
                previousStatus = null,
                actorName = if (dayIndex == 0) "Mahesh Janni" else "Class Leader",
                timestamp = savedTimestamp,
                message = "Marked as ${if (status == AttendanceStatus.PRESENT) "Present" else "Absent"} by ${if (dayIndex == 0) "Mahesh Janni" else "Class Leader"}",
              )
            )
          }
        }
      }
    }

    // Add a realistic edit audit log on yesterday's DBMS session for Mahesh Janni if present
    val latestSession = sessions.firstOrNull()
    if (latestSession != null) {
      val subjName = subjects.firstOrNull { it.id == latestSession.subjectId }?.name ?: "DBMS"
      auditLogs.add(
        AuditLogEntity(
          id = auditIdCounter++,
          studentId = 2L,
          sessionId = latestSession.id,
          date = yesterday,
          subjectName = subjName,
          newStatus = AttendanceStatus.PRESENT,
          previousStatus = AttendanceStatus.ABSENT,
          actorName = "Mahesh Janni",
          timestamp = now - 3_600_000L,
          message = "Marked as Present by Mahesh Janni",
        )
      )
      auditLogs.add(
        AuditLogEntity(
          id = auditIdCounter,
          studentId = 2L,
          sessionId = latestSession.id,
          date = twoDaysAgo,
          subjectName = "DBMS",
          newStatus = AttendanceStatus.ABSENT,
          previousStatus = AttendanceStatus.PRESENT,
          actorName = "Class Leader",
          timestamp = now - 7_200_000L,
          message = "Updated to Absent by Class Leader",
        )
      )
    }

    return SeedBundle(
      students = students,
      subjects = subjects,
      timetable = timetable,
      scheduleChanges = scheduleChanges,
      sessions = sessions,
      records = records,
      auditLogs = auditLogs,
      settings = ClassSettingsEntity(),
    )
  }

  private fun previousWeekday(fromIso: String, steps: Int): String {
    var date = fromIso
    var remaining = steps
    while (remaining > 0) {
      date = DateUtils.addDays(date, -1)
      if (DateUtils.isWeekday(date)) {
        remaining--
      }
    }
    return date
  }

  private fun buildSubjects(): List<SubjectEntity> =
    listOf(
      SubjectEntity(id = 1L, code = "CS2101", name = "Data Structures", facultyName = "Dr. Srinivas Rao"),
      SubjectEntity(id = 2L, code = "MA2101", name = "Mathematics", facultyName = "Prof. Lakshmi Devi"),
      SubjectEntity(id = 3L, code = "CS2102", name = "DBMS", facultyName = "Dr. Ramesh Babu"),
      SubjectEntity(id = 4L, code = "CS2103", name = "Computer Networks", facultyName = "Prof. Anitha Kumari"),
      SubjectEntity(id = 5L, code = "CS2104", name = "Operating Systems", facultyName = "Dr. Venkatesh M"),
      SubjectEntity(id = 6L, code = "CS2105", name = "Software Engineering", facultyName = "Prof. Kiranmai P"),
    )

  private fun buildWeeklyTimetable(): List<TimetablePeriodEntity> {
    var id = 1L
    val list = mutableListOf<TimetablePeriodEntity>()
    val scheduleByDay = mapOf(
      1 to listOf(1L, 2L, 3L, 4L), // Mon: 10-11 Data Structures, 11-12 Math, 1-2 DBMS, 2-3 CN
      2 to listOf(2L, 1L, 5L, 3L), // Tue
      3 to listOf(5L, 3L, 1L, 6L), // Wed
      4 to listOf(3L, 6L, 2L, 4L), // Thu
      5 to listOf(1L, 4L, 3L, 5L), // Fri
      6 to listOf(6L, 2L),         // Sat morning
    )
    val slots = listOf(
      "10:00 – 11:00 AM",
      "11:00 – 12:00 PM",
      "1:00 – 2:00 PM",
      "2:00 – 3:00 PM",
    )
    for ((dow, subjectIds) in scheduleByDay) {
      subjectIds.forEachIndexed { idx, subjectId ->
        list.add(
          TimetablePeriodEntity(
            id = id++,
            dayOfWeek = dow,
            timeSlot = slots[idx],
            sortOrder = idx + 1,
            subjectId = subjectId,
          )
        )
      }
    }
    return list
  }

  private fun build75Students(): List<StudentEntity> {
    // First 8 match the exact screenshot register
    val initial = listOf(
      "233" to "Yathish Kumar",
      "254" to "Mahesh Janni",
      "888" to "Gowtham Reddy",
      "1274" to "Venu Kumar",
      "301" to "Rakesh Naik",
      "412" to "Sai Charan",
      "567" to "Siva Teja",
      "623" to "Karthikeya",
    )

    val remaining = listOf(
      "101" to "Aarav Krishna",
      "104" to "Abhishek Varma",
      "108" to "Adithya Narayana",
      "112" to "Ajayendra Babu",
      "115" to "Akhil Choudary",
      "119" to "Alekhya Sree",
      "124" to "Amrutha Devi",
      "129" to "Anand Mohan",
      "133" to "Ananya Sharma",
      "138" to "Anil Kumar",
      "142" to "Anusha Reddy",
      "147" to "Aravind Swamy",
      "153" to "Ashish Vardhan",
      "158" to "Bhargavi Priya",
      "164" to "Bhanu Prakash",
      "169" to "Bhavana Sri",
      "175" to "Chaitanya Sai",
      "181" to "Chandana Rao",
      "186" to "Deepak Raj",
      "192" to "Deepika Rani",
      "198" to "Dhanush Naidu",
      "204" to "Divya Bharathi",
      "209" to "Durga Prasad",
      "215" to "Eswar Chandra",
      "221" to "Gayathri Devi",
      "227" to "Gopi Krishna",
      "241" to "Harika Lakshmi",
      "248" to "Harish Babu",
      "261" to "Hema Latha",
      "268" to "Jagadeeshwar",
      "275" to "Jahnavi Chowdary",
      "283" to "Jaswanth Kumar",
      "291" to "Jyothika Sri",
      "312" to "Kalyan Chakravarthy",
      "319" to "Kavya Sree",
      "327" to "Keerthana Devi",
      "334" to "Kiran Kumar",
      "342" to "Koushik Reddy",
      "351" to "Lavanya Kumari",
      "360" to "Lokesh Naidu",
      "369" to "Madhavi Latha",
      "378" to "Manikanta Rao",
      "386" to "Manoj Kumar",
      "395" to "Meghana Sree",
      "404" to "Mounika Devi",
      "425" to "Naga Chaitanya",
      "433" to "Nandini Priya",
      "441" to "Naveen Chandra",
      "450" to "Nikhil Varma",
      "462" to "Niharika Rao",
      "471" to "Pavan Kalyan",
      "483" to "Poojitha Reddy",
      "494" to "Pranav Teja",
      "505" to "Prashanthi Devi",
      "518" to "Praveen Kumar",
      "529" to "Priyanka Sharma",
      "541" to "Rahul Varma",
      "554" to "Rajeshwari Devi",
      "579" to "Ramya Krishna",
      "591" to "Rishitha Sree",
      "604" to "Rohith Kumar",
      "612" to "Sahithi Priya",
      "638" to "Sandeep Naik",
      "652" to "Sanjana Reddy",
      "667" to "Shiva Prasad",
      "684" to "Sindhuja Devi",
      "702" to "Sravani Kumari",
    )

    val all = initial + remaining
    return all.mapIndexed { index, (roll, name) ->
      StudentEntity(
        id = (index + 1).toLong(),
        rollNo = roll,
        name = name,
        section = "CSE 4-O23",
        isLeader = (roll == "254"),
      )
    }
  }
}
