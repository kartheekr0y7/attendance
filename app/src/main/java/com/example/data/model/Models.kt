package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AttendanceStatus {
  PRESENT,
  ABSENT,
}

enum class ScheduleChangeType(val label: String, val helperText: String) {
  EXTRA_CLASS("Extra Class", "Add a one-time extra class"),
  FACULTY_LEAVE("Faculty Leave", "Mark faculty leave for a scheduled period"),
  CANCELLED("Cancelled", "Cancel a class (excluded from conducted classes)"),
  HOLIDAY("Holiday", "Mark a holiday (all regular classes cancelled)"),
}

enum class AppModule(val label: String) {
  OVERVIEW("Overview"),
  ATTENDANCE("Attendance"),
  TIMETABLE("Timetable"),
  STUDENTS("Students"),
  SUBJECTS("Subjects"),
  REPORTS("Reports"),
  SCHEDULE_CHANGES("Schedule Changes"),
  SETTINGS("Settings"),
}

enum class HistoryDateFilter(val label: String) {
  ALL("All"),
  THIS_MONTH("This Month"),
  LAST_3_MONTHS("Last 3 Months"),
  CUSTOM("Custom Range"),
}

enum class ReportTab(val label: String) {
  DAILY("Daily"),
  SUBJECT_WISE("Subject-wise"),
  MONTHLY("Monthly"),
}

enum class StudentProfileTab(val label: String, val mobileLabel: String) {
  HISTORY("Attendance History", "History"),
  SUBJECT_WISE("Subject-wise", "Subjects"),
  SUMMARY("Summary", "Summary"),
}

data class EffectiveSession(
  val key: String,
  val date: String,
  val timeSlot: String,
  val subjectId: Long,
  val subjectName: String,
  val subjectCode: String,
  val facultyName: String,
  val isExtraClass: Boolean,
  val isCancelled: Boolean,
  val isHoliday: Boolean,
  val isFacultyLeave: Boolean,
  val statusNote: String?,
  val savedSessionId: Long?,
) {
  val isConductable: Boolean
    get() = !isCancelled && !isHoliday
}

data class StudentRegisterRow(
  val index: Int,
  val studentId: Long,
  val rollNo: String,
  val name: String,
  val status: AttendanceStatus,
)

data class StudentHistoryEntry(
  val recordId: Long,
  val sessionId: Long,
  val date: String,
  val dayName: String,
  val shortDateWithDay: String,
  val timeSlot: String,
  val subjectId: Long,
  val subjectName: String,
  val status: AttendanceStatus,
  val updatedAt: Long,
)

data class SubjectAttendanceStat(
  val subjectId: Long,
  val subjectName: String,
  val subjectCode: String,
  val presentCount: Int,
  val conductedCount: Int,
) {
  val absentCount: Int
    get() = (conductedCount - presentCount).coerceAtLeast(0)

  val percentage: Int
    get() = if (conductedCount == 0) 0 else ((presentCount * 100.0) / conductedCount).toInt()
}

data class StudentOverallStat(
  val presentCount: Int,
  val conductedCount: Int,
) {
  val absentCount: Int
    get() = (conductedCount - presentCount).coerceAtLeast(0)

  val percentage: Int
    get() = if (conductedCount == 0) 0 else ((presentCount * 100.0) / conductedCount).toInt()
}

data class DailySessionReport(
  val sessionId: Long,
  val date: String,
  val timeSlot: String,
  val subjectName: String,
  val presentCount: Int,
  val absentCount: Int,
  val totalCount: Int,
) {
  val percentage: Int
    get() = if (totalCount == 0) 0 else ((presentCount * 100.0) / totalCount).toInt()
}

data class MonthlyStudentReport(
  val studentId: Long,
  val rollNo: String,
  val name: String,
  val presentCount: Int,
  val conductedCount: Int,
) {
  val absentCount: Int
    get() = (conductedCount - presentCount).coerceAtLeast(0)

  val percentage: Int
    get() = if (conductedCount == 0) 0 else ((presentCount * 100.0) / conductedCount).toInt()
}

object DateUtils {
  private const val ISO_PATTERN = "yyyy-MM-dd"

  fun todayIso(): String = formatIso(Calendar.getInstance())

  fun formatIso(cal: Calendar): String =
    SimpleDateFormat(ISO_PATTERN, Locale.US).format(cal.time)

  fun parseIso(isoDate: String): Calendar {
    val cal = Calendar.getInstance()
    val parsed = runCatching {
      SimpleDateFormat(ISO_PATTERN, Locale.US).apply { isLenient = false }.parse(isoDate)
    }.getOrNull()
    if (parsed != null) {
      cal.time = parsed
    }
    return cal
  }

  fun addDays(isoDate: String, days: Int): String {
    val cal = parseIso(isoDate)
    cal.add(Calendar.DAY_OF_MONTH, days)
    return formatIso(cal)
  }

  fun dayOfWeekMonToSun(isoDate: String): Int {
    val cal = parseIso(isoDate)
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 1
      Calendar.TUESDAY -> 2
      Calendar.WEDNESDAY -> 3
      Calendar.THURSDAY -> 4
      Calendar.FRIDAY -> 5
      Calendar.SATURDAY -> 6
      else -> 7
    }
  }

  fun dayName(isoDate: String): String {
    val cal = parseIso(isoDate)
    return SimpleDateFormat("EEEE", Locale.US).format(cal.time)
  }

  fun dayShortName(dayOfWeek: Int): String =
    when (dayOfWeek) {
      1 -> "Mon"
      2 -> "Tue"
      3 -> "Wed"
      4 -> "Thu"
      5 -> "Fri"
      6 -> "Sat"
      else -> "Sun"
    }

  fun formatDisplayDate(isoDate: String): String {
    val cal = parseIso(isoDate)
    return SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(cal.time)
  }

  fun formatShortDateWithDay(isoDate: String): String {
    val cal = parseIso(isoDate)
    return SimpleDateFormat("dd MMM • EEE", Locale.US).format(cal.time)
  }

  fun formatMonthYear(isoDate: String): String {
    val cal = parseIso(isoDate)
    return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
  }

  fun yearMonthPrefix(isoDate: String): String =
    if (isoDate.length >= 7) isoDate.substring(0, 7) else isoDate

  fun formatTimestamp(millis: Long): String =
    SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.US).format(Date(millis))

  fun formatTimeOnly(millis: Long): String =
    SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))

  fun isWithinLastMonths(isoDate: String, referenceIso: String, months: Int): Boolean {
    val refCal = parseIso(referenceIso)
    refCal.add(Calendar.MONTH, -months)
    val cutoff = formatIso(refCal)
    return isoDate >= cutoff && isoDate <= referenceIso
  }

  fun isWeekday(isoDate: String): Boolean {
    val dow = dayOfWeekMonToSun(isoDate)
    return dow in 1..5
  }

  fun mostRecentWeekday(fromIso: String = todayIso()): String {
    var date = fromIso
    var guard = 0
    while (dayOfWeekMonToSun(date) == 7 && guard < 7) {
      date = addDays(date, -1)
      guard++
    }
    return date
  }
}
