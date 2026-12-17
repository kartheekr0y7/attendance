package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailySessionReport
import com.example.data.model.DateUtils
import com.example.data.model.MonthlyStudentReport
import com.example.data.model.ReportTab
import com.example.data.model.SubjectAttendanceStat
import com.example.ui.components.AttendanceDonutRing
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.RguktCard
import com.example.ui.components.StudentAvatar
import com.example.ui.components.ThemeSegmentedToggle
import com.example.ui.theme.LocalRguktColors
import com.example.ui.viewmodel.AttendanceUiState
import java.util.Calendar
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(
  state: AttendanceUiState,
  dailyReports: List<DailySessionReport>,
  subjectReports: List<SubjectAttendanceStat>,
  monthlyReports: List<MonthlyStudentReport>,
  isWide: Boolean,
  onSelectTab: (ReportTab) -> Unit,
  onSelectDate: (String) -> Unit,
  onSelectMonth: (String) -> Unit,
  onBuildCsv: () -> String,
  onNotify: (String) -> Unit,
  onOpenStudentProfile: (Long) -> Unit,
) {
  val context = LocalContext.current
  val ext = LocalRguktColors.current
  var showDatePicker by remember { mutableStateOf(false) }

  val csvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        runCatching {
          val csv = onBuildCsv()
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(csv.toByteArray(Charsets.UTF_8))
          }
        }.onSuccess {
          onNotify("CSV report exported successfully")
        }.onFailure {
          onNotify("Failed to export CSV: ${it.localizedMessage ?: "error"}")
        }
      }
    }

  if (showDatePicker) {
    IsoDatePickerDialog(
      initialIsoDate = state.selectedDate,
      onDateSelected = onSelectDate,
      onDismiss = { showDatePicker = false },
    )
  }

  val totalPresent: Int
  val totalAbsent: Int
  when (state.selectedReportTab) {
    ReportTab.DAILY -> {
      totalPresent = dailyReports.sumOf { it.presentCount }
      totalAbsent = dailyReports.sumOf { it.absentCount }
    }
    ReportTab.SUBJECT_WISE -> {
      totalPresent = subjectReports.sumOf { it.presentCount }
      totalAbsent = subjectReports.sumOf { it.absentCount }
    }
    ReportTab.MONTHLY -> {
      totalPresent = monthlyReports.sumOf { it.presentCount }
      totalAbsent = monthlyReports.sumOf { it.absentCount }
    }
  }
  val totalConducted = totalPresent + totalAbsent
  val overallPct = if (totalConducted == 0) 0 else ((totalPresent * 100.0) / totalConducted).toInt()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = if (isWide) 24.dp else 16.dp,
      vertical = if (isWide) 18.dp else 12.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Reports",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Attendance statistics and CSV exports",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = {
            val fileName = "rgukt_attendance_${state.selectedReportTab.name.lowercase()}_${state.selectedDate}.csv"
            csvLauncher.launch(fileName)
          },
          modifier = Modifier.testTag("export_csv_button"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ext.cardBorder),
        ) {
          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Export Report")
        }
      }
    }

    item {
      RguktCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          // 3 Tabs: Daily | Subject-wise | Monthly
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ReportTab.entries.forEach { tab ->
              val selected = state.selectedReportTab == tab
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onSelectTab(tab) }
                  .testTag("report_tab_${tab.name.lowercase()}"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Box(
                  modifier = Modifier.padding(vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          // Filter bar per tab
          if (state.selectedReportTab == ReportTab.DAILY) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Attendance Summary",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = DateUtils.formatDisplayDate(state.selectedDate),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Change Date")
              }
            }
          } else if (state.selectedReportTab == ReportTab.MONTHLY) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Monthly Summary",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = DateUtils.formatMonthYear("${state.selectedReportMonth}-01"),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelectMonth(shiftYearMonth(state.selectedReportMonth, -1)) }) {
                  Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                  text = state.selectedReportMonth,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { onSelectMonth(shiftYearMonth(state.selectedReportMonth, 1)) }) {
                  Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                }
              }
            }
          } else {
            Column {
              Text(
                text = "Subject-wise Summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Across ${state.sessions.size} conducted sessions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          // Donut summary matching Screenshot 1
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
          ) {
            AttendanceDonutRing(
              percentage = overallPct,
              ringColor = ext.presentColor,
              size = 98.dp,
              strokeWidth = 11.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(ext.presentColor),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                  text = "Present",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.width(72.dp),
                )
                Text(
                  text = totalPresent.toString(),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(ext.absentColor),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                  text = "Absent",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.width(72.dp),
                )
                Text(
                  text = totalAbsent.toString(),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    // Detailed list for active report tab
    when (state.selectedReportTab) {
      ReportTab.DAILY -> {
        if (dailyReports.isEmpty()) {
          item {
            EmptyModuleCard(
              icon = Icons.Filled.Assessment,
              title = "No Saved Sessions on ${DateUtils.formatDisplayDate(state.selectedDate)}",
              subtitle = "Mark and save attendance in Overview or Attendance Register to generate daily reports.",
            )
          }
        } else {
          items(dailyReports, key = { it.sessionId }) { rep ->
            RguktCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = rep.subjectName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${rep.timeSlot} • ${rep.presentCount}/${rep.totalCount} Present",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (rep.percentage >= 75) ext.presentBg else ext.absentBg,
                ) {
                  Text(
                    text = "${rep.percentage}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (rep.percentage >= 75) ext.presentText else ext.absentText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }
      ReportTab.SUBJECT_WISE -> {
        items(subjectReports, key = { it.subjectId }) { stat ->
          RguktCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stat.subjectName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${stat.subjectCode} • ${stat.presentCount} / ${stat.conductedCount} student-marks present",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = "${stat.percentage}%",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (stat.percentage >= 75) ext.presentText else ext.absentText,
                )
              }
              LinearProgressIndicator(
                progress = { (stat.percentage / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(50)),
                color = if (stat.percentage >= 75) ext.presentColor else ext.absentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
            }
          }
        }
      }
      ReportTab.MONTHLY -> {
        items(monthlyReports, key = { it.studentId }) { m ->
          RguktCard(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenStudentProfile(m.studentId) },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = m.rollNo,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(60.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = m.name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${m.presentCount} / ${m.conductedCount} Classes",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = if (m.percentage >= 75) ext.presentBg else ext.absentBg,
              ) {
                Text(
                  text = "${m.percentage}%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (m.percentage >= 75) ext.presentText else ext.absentText,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  state: AttendanceUiState,
  isWide: Boolean,
  onToggleDarkTheme: (Boolean) -> Unit,
  onUpdateSettings: (String, String, String, String, String) -> Unit,
  onExportJsonBackup: suspend () -> String,
  onRestoreJsonBackup: (String) -> Unit,
  onResetSampleData: () -> Unit,
  onNotify: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val ext = LocalRguktColors.current

  var showEditProfileDialog by remember { mutableStateOf(false) }
  var showEditClassDialog by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }

  val backupExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val json = onExportJsonBackup()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
            }
          }.onSuccess {
            onNotify("JSON backup exported")
          }.onFailure {
            onNotify("Export failed: ${it.localizedMessage ?: "error"}")
          }
        }
      }
    }

  val backupRestoreLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { raw ->
          if (raw != null) onRestoreJsonBackup(raw)
        }.onFailure {
          onNotify("Could not read backup file")
        }
      }
    }

  if (showEditProfileDialog) {
    var name by remember { mutableStateOf(state.settings.leaderName) }
    var role by remember { mutableStateOf(state.settings.leaderRole) }
    AlertDialog(
      onDismissRequest = { showEditProfileDialog = false },
      title = { Text("Edit Leader Profile", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
          OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role") }, singleLine = true)
        }
      },
      dismissButton = { TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(
          onClick = {
            onUpdateSettings(
              state.settings.universityName,
              state.settings.campusName,
              state.settings.sectionName,
              name,
              role,
            )
            showEditProfileDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) { Text("Save", color = Color.White) }
      },
    )
  }

  if (showEditClassDialog) {
    var uni by remember { mutableStateOf(state.settings.universityName) }
    var campus by remember { mutableStateOf(state.settings.campusName) }
    var section by remember { mutableStateOf(state.settings.sectionName) }
    AlertDialog(
      onDismissRequest = { showEditClassDialog = false },
      title = { Text("Edit Class Information", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, singleLine = true)
          OutlinedTextField(value = campus, onValueChange = { campus = it }, label = { Text("Campus") }, singleLine = true)
          OutlinedTextField(value = uni, onValueChange = { uni = it }, label = { Text("University Name") })
        }
      },
      dismissButton = { TextButton(onClick = { showEditClassDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(
          onClick = {
            onUpdateSettings(uni, campus, section, state.settings.leaderName, state.settings.leaderRole)
            showEditClassDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) { Text("Save", color = Color.White) }
      },
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("Reset Sample Data?", fontWeight = FontWeight.Bold) },
      text = { Text("This will restore the default 75-student RGUKT Ongole dataset and replace current local records.") },
      dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } },
      confirmButton = {
        Button(
          onClick = {
            onResetSampleData()
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = ext.absentColor),
        ) { Text("Reset", color = Color.White) }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = if (isWide) 24.dp else 16.dp,
      vertical = if (isWide) 18.dp else 12.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Profile, class details, appearance, and JSON backup",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      RguktCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = { showEditProfileDialog = true }) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            StudentAvatar(name = state.settings.leaderName, isLeader = true, size = 50.dp)
            Spacer(Modifier.width(14.dp))
            Column {
              Text(
                text = state.settings.leaderName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = state.settings.leaderRole,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          HorizontalDivider(color = ext.cardBorder)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Class Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = { showEditClassDialog = true }) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit class information")
            }
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = state.settings.sectionName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "RGUKT, ${state.settings.campusName}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = state.settings.universityName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          HorizontalDivider(color = ext.cardBorder)

          Text("Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          ThemeSegmentedToggle(
            isDarkTheme = state.settings.isDarkTheme,
            onToggleDark = onToggleDarkTheme,
            showLabels = true,
          )
        }
      }
    }

    item {
      RguktCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Backup & Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "Export all students, subjects, timetable, schedule changes, and attendance history as JSON, or restore from a saved file.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { backupExportLauncher.launch("rgukt_attendance_backup_${DateUtils.todayIso()}.json") },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("export_json_backup_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
              Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Backup JSON", color = Color.White)
            }
            OutlinedButton(
              onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("restore_json_backup_button"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, ext.cardBorder),
            ) {
              Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Restore JSON")
            }
          }
          OutlinedButton(
            onClick = { showResetConfirm = true },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ext.absentColor.copy(alpha = 0.4f)),
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null, tint = ext.absentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Reset to 75-Student Sample Data", color = ext.absentColor)
          }
        }
      }
    }
  }
}

private fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
  val cal = DateUtils.parseIso("$yearMonth-01")
  cal.add(Calendar.MONTH, deltaMonths)
  return DateUtils.yearMonthPrefix(DateUtils.formatIso(cal))
}
