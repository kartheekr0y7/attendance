package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AuditLogEntity
import com.example.data.local.StudentEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.DateUtils
import com.example.data.model.HistoryDateFilter
import com.example.data.model.StudentHistoryEntry
import com.example.data.model.StudentOverallStat
import com.example.data.model.StudentProfileTab
import com.example.data.model.SubjectAttendanceStat
import com.example.ui.components.AttendanceDonutRing
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.RguktCard
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.LocalRguktColors

@Composable
fun StudentProfileOverlay(
  student: StudentEntity,
  overallStat: StudentOverallStat,
  subjectStats: List<SubjectAttendanceStat>,
  historyEntries: List<StudentHistoryEntry>,
  recentLogs: List<AuditLogEntity>,
  activeFilter: HistoryDateFilter,
  customStart: String,
  customEnd: String,
  isWide: Boolean,
  onSelectFilter: (HistoryDateFilter) -> Unit,
  onSetCustomRange: (String, String) -> Unit,
  onRequestToggleRecord: (StudentHistoryEntry) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  if (isWide) {
    Dialog(
      onDismissRequest = onClose,
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        modifier = Modifier
          .widthIn(max = 880.dp)
          .fillMaxWidth(0.92f)
          .heightIn(max = 760.dp)
          .padding(16.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
      ) {
        StudentProfileBody(
          student = student,
          overallStat = overallStat,
          subjectStats = subjectStats,
          historyEntries = historyEntries,
          recentLogs = recentLogs,
          activeFilter = activeFilter,
          customStart = customStart,
          customEnd = customEnd,
          isWide = true,
          onSelectFilter = onSelectFilter,
          onSetCustomRange = onSetCustomRange,
          onRequestToggleRecord = onRequestToggleRecord,
          onClose = onClose,
        )
      }
    }
  } else {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      color = MaterialTheme.colorScheme.background,
    ) {
      StudentProfileBody(
        student = student,
        overallStat = overallStat,
        subjectStats = subjectStats,
        historyEntries = historyEntries,
        recentLogs = recentLogs,
        activeFilter = activeFilter,
        customStart = customStart,
        customEnd = customEnd,
        isWide = false,
        onSelectFilter = onSelectFilter,
        onSetCustomRange = onSetCustomRange,
        onRequestToggleRecord = onRequestToggleRecord,
        onClose = onClose,
      )
    }
  }
}

@Composable
private fun StudentProfileBody(
  student: StudentEntity,
  overallStat: StudentOverallStat,
  subjectStats: List<SubjectAttendanceStat>,
  historyEntries: List<StudentHistoryEntry>,
  recentLogs: List<AuditLogEntity>,
  activeFilter: HistoryDateFilter,
  customStart: String,
  customEnd: String,
  isWide: Boolean,
  onSelectFilter: (HistoryDateFilter) -> Unit,
  onSetCustomRange: (String, String) -> Unit,
  onRequestToggleRecord: (StudentHistoryEntry) -> Unit,
  onClose: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(StudentProfileTab.HISTORY) }
  var showCustomRangeDialog by remember { mutableStateOf(false) }
  var selectedMobileEntry by remember(historyEntries) { mutableStateOf(historyEntries.firstOrNull()) }
  val ext = LocalRguktColors.current

  if (showCustomRangeDialog) {
    CustomDateRangeDialog(
      initialStart = customStart,
      initialEnd = customEnd,
      onDismiss = { showCustomRangeDialog = false },
      onApply = { s, e ->
        onSetCustomRange(s, e)
        showCustomRangeDialog = false
      },
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Top bar
    if (isWide) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, end = 10.dp),
        contentAlignment = Alignment.CenterEnd,
      ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("close_student_profile_button")) {
          Icon(Icons.Filled.Close, contentDescription = "Close profile")
        }
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, ext.cardBorder),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("mobile_profile_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
              text = "Student Profile",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = if (isWide) 28.dp else 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Profile Header + Overall Donut Ring (Screenshot 2)
      item {
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              StudentAvatar(name = student.name, isLeader = student.isLeader, size = 76.dp)
              Spacer(Modifier.width(18.dp))
              Column {
                Text(
                  text = student.name,
                  style = MaterialTheme.typography.headlineMedium,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Roll No. : ${student.rollNo}  |  ${student.section}",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              AttendanceDonutRing(
                percentage = overallStat.percentage,
                ringColor = MaterialTheme.colorScheme.primary,
                size = 86.dp,
                strokeWidth = 9.dp,
              )
              Spacer(Modifier.width(16.dp))
              Column {
                Text(
                  text = "Overall Attendance",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${overallStat.presentCount} / ${overallStat.conductedCount} Classes",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              StudentAvatar(name = student.name, isLeader = student.isLeader, size = 64.dp)
              Spacer(Modifier.width(14.dp))
              Column {
                Text(
                  text = student.name,
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Roll No. : ${student.rollNo} | ${student.section}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
              AttendanceDonutRing(
                percentage = overallStat.percentage,
                ringColor = MaterialTheme.colorScheme.primary,
                size = 94.dp,
                strokeWidth = 10.dp,
              )
              Column {
                Text(
                  text = "Overall Attendance",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${overallStat.presentCount} / ${overallStat.conductedCount} Classes",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // 3 Tabs: Attendance History | Subject-wise | Summary
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StudentProfileTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val tabIcon = when (tab) {
              StudentProfileTab.HISTORY -> Icons.Filled.History
              StudentProfileTab.SUBJECT_WISE -> Icons.Filled.BarChart
              StudentProfileTab.SUMMARY -> Icons.Filled.PieChart
            }
            Surface(
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .clickable { selectedTab = tab }
                .testTag("profile_tab_${tab.name.lowercase()}"),
              shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                if (isWide) {
                  Icon(
                    imageVector = tabIcon,
                    contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                }
                Text(
                  text = if (isWide) tab.label else tab.mobileLabel,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Tab Content
      when (selectedTab) {
        StudentProfileTab.HISTORY -> {
          // Date Filter Pills
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              HistoryDateFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                Surface(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                      if (filter == HistoryDateFilter.CUSTOM) {
                        showCustomRangeDialog = true
                      } else {
                        onSelectFilter(filter)
                      }
                    }
                    .testTag("history_filter_${filter.name.lowercase()}"),
                  shape = RoundedCornerShape(8.dp),
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                  border = if (selected) null else BorderStroke(1.dp, ext.cardBorder),
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = filter.label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
              IconButton(onClick = { showCustomRangeDialog = true }) {
                Icon(Icons.Filled.CalendarToday, contentDescription = "Pick custom date range")
              }
            }
          }

          // History Table Header
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
              color = ext.tableHeaderBg,
              border = BorderStroke(1.dp, ext.cardBorder),
            ) {
              if (isWide) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("Date", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.1f))
                  Text("Day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.85f))
                  Text("Time Slot", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.15f))
                  Text("Subject", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.25f))
                  Text("Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.95f))
                  Text("Action", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
                }
              } else {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("Date", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                  Text("Subject", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.1f))
                  Text("Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }

          if (historyEntries.isEmpty()) {
            item {
              RguktCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "No attendance records in this date range.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          } else {
            items(historyEntries.take(25), key = { it.recordId }) { entry ->
              val isSelectedMobile = !isWide && selectedMobileEntry?.recordId == entry.recordId
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    if (isWide) {
                      onRequestToggleRecord(entry)
                    } else {
                      selectedMobileEntry = entry
                    }
                  },
                color = if (isSelectedMobile) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface,
              ) {
                Column {
                  if (isWide) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = DateUtils.formatDisplayDate(entry.date),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1.1f),
                      )
                      Text(
                        text = entry.dayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.85f),
                      )
                      Text(
                        text = entry.timeSlot,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.15f),
                      )
                      Text(
                        text = entry.subjectName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                          .weight(1.25f)
                          .padding(end = 6.dp),
                      )
                      Box(modifier = Modifier.weight(0.95f)) {
                        AttendanceStatusPill(
                          status = entry.status,
                          enabled = true,
                          showDropdownChevron = false,
                          onSelectStatus = { onRequestToggleRecord(entry) },
                        )
                      }
                      OutlinedButton(
                        onClick = { onRequestToggleRecord(entry) },
                        modifier = Modifier
                          .width(80.dp)
                          .testTag("edit_history_${entry.recordId}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, ext.cardBorder),
                      ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                  } else {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = entry.shortDateWithDay,
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = entry.timeSlot,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        text = entry.subjectName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                          .weight(1.1f)
                          .padding(end = 8.dp),
                      )
                      IconButton(onClick = { onRequestToggleRecord(entry) }) {
                        Icon(
                          imageVector =
                            if (entry.status == AttendanceStatus.PRESENT) Icons.Filled.CheckCircle
                            else Icons.Filled.Cancel,
                          contentDescription = "Edit status",
                          tint =
                            if (entry.status == AttendanceStatus.PRESENT) ext.presentColor
                            else ext.absentColor,
                        )
                      }
                    }
                  }
                  HorizontalDivider(color = ext.cardBorder, thickness = 0.75.dp)
                }
              }
            }
          }

          // Recent Updates Card (Screenshot 2)
          item {
            RguktCard(
              modifier = Modifier.fillMaxWidth(),
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = if (isWide) "Recent Updates" else "Last Updated",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (recentLogs.isEmpty()) {
                  Text(
                    text = "No audit updates recorded yet for ${student.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  recentLogs.take(4).forEach { log ->
                    Text(
                      text = "${DateUtils.formatTimestamp(log.timestamp)} — ${log.message} (${log.subjectName})",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        StudentProfileTab.SUBJECT_WISE -> {
          items(subjectStats, key = { it.subjectId }) { stat ->
            RguktCard(modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(stat.subjectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                      text = "${stat.subjectCode} • ${stat.presentCount} / ${stat.conductedCount} Classes",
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

        StudentProfileTab.SUMMARY -> {
          item {
            RguktCard(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Attendance Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                SummaryRow("Conducted Classes", overallStat.conductedCount.toString())
                SummaryRow("Classes Attended (Present)", overallStat.presentCount.toString())
                SummaryRow("Classes Missed (Absent)", overallStat.absentCount.toString())
                SummaryRow("Overall Percentage", "${overallStat.percentage}%")
                SummaryRow(
                  "Standing",
                  if (overallStat.percentage >= 75) "Eligible (≥ 75%)" else "Shortage (< 75%)",
                )
              }
            }
          }
        }
      }
    }

    // Bottom action bar
    HorizontalDivider(color = ext.cardBorder)
    if (isWide) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterEnd,
      ) {
        OutlinedButton(
          onClick = onClose,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ext.cardBorder),
        ) {
          Text("Close")
        }
      }
    } else {
      val editTarget = selectedMobileEntry ?: historyEntries.firstOrNull()
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
      ) {
        Button(
          onClick = { if (editTarget != null) onRequestToggleRecord(editTarget) },
          enabled = editTarget != null,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("mobile_edit_record_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Edit Record", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
private fun SummaryRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun CustomDateRangeDialog(
  initialStart: String,
  initialEnd: String,
  onDismiss: () -> Unit,
  onApply: (String, String) -> Unit,
) {
  var start by remember { mutableStateOf(initialStart) }
  var end by remember { mutableStateOf(initialEnd) }
  var pickingStart by remember { mutableStateOf(false) }
  var pickingEnd by remember { mutableStateOf(false) }

  if (pickingStart) {
    IsoDatePickerDialog(
      initialIsoDate = start,
      onDateSelected = { start = it },
      onDismiss = { pickingStart = false },
    )
  }
  if (pickingEnd) {
    IsoDatePickerDialog(
      initialIsoDate = end,
      onDateSelected = { end = it },
      onDismiss = { pickingEnd = false },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Custom Date Range", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { pickingStart = true }, modifier = Modifier.fillMaxWidth()) {
          Text("From: ${DateUtils.formatDisplayDate(start)}")
        }
        OutlinedButton(onClick = { pickingEnd = true }, modifier = Modifier.fillMaxWidth()) {
          Text("To: ${DateUtils.formatDisplayDate(end)}")
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    confirmButton = {
      Button(
        onClick = { onApply(start, end) },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) { Text("Apply", color = Color.White) }
    },
  )
}
