package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.AttendanceStatus
import com.example.data.model.DateUtils
import com.example.data.model.EffectiveSession
import com.example.data.model.StudentRegisterRow
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.CompactStatusIconToggle
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.RguktCard
import com.example.ui.components.StatSummaryCard
import com.example.ui.theme.LocalRguktColors
import com.example.ui.viewmodel.AttendanceUiState

@Composable
fun OverviewScreen(
  state: AttendanceUiState,
  isWide: Boolean,
  onSelectDate: (String) -> Unit,
  onSelectSession: (String) -> Unit,
  onToggleStudentStatus: (Long, AttendanceStatus) -> Unit,
  onSaveAttendance: () -> Unit,
  onOpenStudentProfile: (Long) -> Unit,
) {
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    IsoDatePickerDialog(
      initialIsoDate = state.selectedDate,
      onDateSelected = onSelectDate,
      onDismiss = { showDatePicker = false },
    )
  }

  val active = state.activeSession
  val ext = LocalRguktColors.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = if (isWide) 24.dp else 16.dp,
      vertical = if (isWide) 18.dp else 12.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DesktopSessionBanner(
            session = active,
            allSessions = state.effectiveSessionsForSelectedDate,
            isSaved = state.isActiveSessionSaved,
            onSelectSession = onSelectSession,
            modifier = Modifier.weight(1.75f),
          )
          DatePickerCard(
            selectedDate = state.selectedDate,
            onClick = { showDatePicker = true },
            modifier = Modifier.weight(0.95f),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          MobileMaroonSessionBanner(
            session = active,
            allSessions = state.effectiveSessionsForSelectedDate,
            isSaved = state.isActiveSessionSaved,
            onSelectSession = onSelectSession,
          )
          DatePickerCard(
            selectedDate = state.selectedDate,
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
            trailingChevronRight = true,
          )
        }
      }
    }

    if (active != null && !active.isConductable) {
      item {
        NonConductableBanner(note = active.statusNote ?: "Class cancelled / Holiday")
      }
    }

    item {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatSummaryCard(
            icon = Icons.Filled.Groups,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            count = state.students.size,
            label = "Total",
            modifier = Modifier.weight(1f),
          )
          StatSummaryCard(
            icon = Icons.Filled.CheckCircle,
            iconTint = ext.presentColor,
            count = state.registerPresentCount,
            label = "Present",
            modifier = Modifier.weight(1f),
          )
          StatSummaryCard(
            icon = Icons.Filled.Cancel,
            iconTint = ext.absentColor,
            count = state.registerAbsentCount,
            label = "Absent",
            modifier = Modifier.weight(1f),
          )
          SaveAttendanceButton(
            enabled = active?.isConductable == true && state.students.isNotEmpty(),
            isSaved = state.isActiveSessionSaved,
            onClick = onSaveAttendance,
            modifier = Modifier.weight(1.2f),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatSummaryCard(
              icon = Icons.Filled.Groups,
              iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
              count = state.students.size,
              label = "Total",
              compact = true,
              modifier = Modifier.weight(1f),
            )
            StatSummaryCard(
              icon = Icons.Filled.CheckCircle,
              iconTint = ext.presentColor,
              count = state.registerPresentCount,
              label = "Present",
              compact = true,
              modifier = Modifier.weight(1f),
            )
            StatSummaryCard(
              icon = Icons.Filled.Cancel,
              iconTint = ext.absentColor,
              count = state.registerAbsentCount,
              label = "Absent",
              compact = true,
              modifier = Modifier.weight(1f),
            )
          }
          SaveAttendanceButton(
            enabled = active?.isConductable == true && state.students.isNotEmpty(),
            isSaved = state.isActiveSessionSaved,
            onClick = onSaveAttendance,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    if (active == null) {
      item {
        EmptyModuleCard(
          icon = Icons.Filled.EventBusy,
          title = "No Scheduled Classes",
          subtitle = "No regular or extra classes scheduled on ${DateUtils.formatDisplayDate(state.selectedDate)}.",
        )
      }
    } else {
      item {
        RegisterTableHeader(isWide = isWide)
      }
      items(state.registerRows, key = { it.studentId }) { row ->
        RegisterStudentRow(
          row = row,
          isWide = isWide,
          enabled = active.isConductable,
          onSelectStatus = { status -> onToggleStudentStatus(row.studentId, status) },
          onRowClick = { onOpenStudentProfile(row.studentId) },
        )
      }
    }
  }
}

@Composable
fun AttendanceRegisterScreen(
  state: AttendanceUiState,
  isWide: Boolean,
  onSelectDate: (String) -> Unit,
  onSelectSession: (String) -> Unit,
  onToggleStudentStatus: (Long, AttendanceStatus) -> Unit,
  onMarkAll: (AttendanceStatus) -> Unit,
  onSaveAttendance: () -> Unit,
  onOpenStudentProfile: (Long) -> Unit,
) {
  var showDatePicker by remember { mutableStateOf(false) }
  var showSessionMenu by remember { mutableStateOf(false) }
  val active = state.activeSession
  val ext = LocalRguktColors.current

  if (showDatePicker) {
    IsoDatePickerDialog(
      initialIsoDate = state.selectedDate,
      onDateSelected = onSelectDate,
      onDismiss = { showDatePicker = false },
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Attendance Register",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        if (active?.isConductable == true) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { onMarkAll(AttendanceStatus.PRESENT) },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("All Present", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }

    item {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Date selector
          Surface(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { showDatePicker = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = DateUtils.formatDisplayDate(state.selectedDate),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(Modifier.width(6.dp))
              Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pick date", modifier = Modifier.size(18.dp))
            }
          }

          // Next session button
          Surface(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable(enabled = state.effectiveSessionsForSelectedDate.size > 1) {
                val list = state.effectiveSessionsForSelectedDate
                val idx = list.indexOfFirst { it.key == active?.key }
                if (list.isNotEmpty()) {
                  val next = list[(idx + 1) % list.size]
                  onSelectSession(next.key)
                }
              },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
          ) {
            Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
              Icon(Icons.Filled.ChevronRight, contentDescription = "Next session", modifier = Modifier.size(20.dp))
            }
          }

          // Subject/session dropdown
          Box(modifier = Modifier.weight(1f)) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = state.effectiveSessionsForSelectedDate.isNotEmpty()) {
                  showSessionMenu = true
                },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, ext.cardBorder),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Icon(Icons.Filled.Book, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = active?.let { "${it.subjectName} (${it.timeSlot})" } ?: "No Sessions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Select subject", modifier = Modifier.size(18.dp))
              }
            }
            SessionDropdownMenu(
              expanded = showSessionMenu,
              sessions = state.effectiveSessionsForSelectedDate,
              onDismiss = { showSessionMenu = false },
              onSelect = {
                showSessionMenu = false
                onSelectSession(it.key)
              },
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          DatePickerCard(
            selectedDate = state.selectedDate,
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
          )
          Box {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = state.effectiveSessionsForSelectedDate.isNotEmpty()) {
                  showSessionMenu = true
                },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, ext.cardBorder),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Icon(Icons.Filled.Book, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = active?.let { "${it.subjectName} • ${it.timeSlot}" } ?: "No Scheduled Sessions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Select session", modifier = Modifier.size(18.dp))
              }
            }
            SessionDropdownMenu(
              expanded = showSessionMenu,
              sessions = state.effectiveSessionsForSelectedDate,
              onDismiss = { showSessionMenu = false },
              onSelect = {
                showSessionMenu = false
                onSelectSession(it.key)
              },
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatSummaryCard(
          icon = Icons.Filled.Groups,
          iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
          count = state.students.size,
          label = "Total",
          compact = !isWide,
          modifier = Modifier.weight(1f),
        )
        StatSummaryCard(
          icon = Icons.Filled.CheckCircle,
          iconTint = ext.presentColor,
          count = state.registerPresentCount,
          label = "Present",
          compact = !isWide,
          modifier = Modifier.weight(1f),
        )
        StatSummaryCard(
          icon = Icons.Filled.Cancel,
          iconTint = ext.absentColor,
          count = state.registerAbsentCount,
          label = "Absent",
          compact = !isWide,
          modifier = Modifier.weight(1f),
        )
        if (isWide) {
          SaveAttendanceButton(
            enabled = active?.isConductable == true && state.students.isNotEmpty(),
            isSaved = state.isActiveSessionSaved,
            onClick = onSaveAttendance,
            modifier = Modifier.weight(1.2f),
          )
        }
      }
    }

    if (!isWide) {
      item {
        SaveAttendanceButton(
          enabled = active?.isConductable == true && state.students.isNotEmpty(),
          isSaved = state.isActiveSessionSaved,
          onClick = onSaveAttendance,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    if (active != null && !active.isConductable) {
      item {
        NonConductableBanner(note = active.statusNote ?: "Class cancelled / Holiday")
      }
    }

    if (active == null) {
      item {
        EmptyModuleCard(
          icon = Icons.Filled.EventBusy,
          title = "No Sessions Found",
          subtitle = "Select another date or add an extra class in Schedule Changes.",
        )
      }
    } else {
      item {
        RegisterTableHeader(isWide = isWide)
      }
      items(state.registerRows, key = { it.studentId }) { row ->
        RegisterStudentRow(
          row = row,
          isWide = isWide,
          enabled = active.isConductable,
          onSelectStatus = { status -> onToggleStudentStatus(row.studentId, status) },
          onRowClick = { onOpenStudentProfile(row.studentId) },
        )
      }
      item {
        Text(
          text = "Showing 1 – ${state.registerRows.size} of ${state.students.size} students • Tap any student to view profile",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
      }
    }
  }
}

@Composable
private fun DesktopSessionBanner(
  session: EffectiveSession?,
  allSessions: List<EffectiveSession>,
  isSaved: Boolean,
  onSelectSession: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val ext = LocalRguktColors.current
  var menuExpanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(16.dp))
        .clickable(enabled = allSessions.size > 1) { menuExpanded = true },
      shape = RoundedCornerShape(16.dp),
      color = ext.sessionBannerBg,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Surface(
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.AccessTime,
                contentDescription = "Session time",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = if (session?.isExtraClass == true) "Extra Session" else "Current Session",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = if (session != null) "${session.timeSlot}  •  ${session.subjectName}" else "No Class Scheduled",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        val pillBg =
          when {
            session == null || !session.isConductable -> MaterialTheme.colorScheme.outline
            isSaved -> ext.presentColor
            else -> MaterialTheme.colorScheme.primary
          }
        val pillText =
          when {
            session == null -> "No Class"
            !session.isConductable -> "Not Conducted"
            isSaved -> "• Saved"
            else -> "• Attendance Due"
          }
        Surface(shape = RoundedCornerShape(50), color = pillBg) {
          Text(
            text = pillText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }
    SessionDropdownMenu(
      expanded = menuExpanded,
      sessions = allSessions,
      onDismiss = { menuExpanded = false },
      onSelect = {
        menuExpanded = false
        onSelectSession(it.key)
      },
    )
  }
}

@Composable
private fun MobileMaroonSessionBanner(
  session: EffectiveSession?,
  allSessions: List<EffectiveSession>,
  isSaved: Boolean,
  onSelectSession: (String) -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  Box {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(16.dp))
        .clickable(enabled = allSessions.size > 1) { menuExpanded = true },
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.primary,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.16f),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.AccessTime,
                contentDescription = "Session",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Current Session",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f),
            )
            Text(
              text = session?.timeSlot ?: "No Class",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            if (session != null) {
              Text(
                text = session.subjectName,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
              )
            }
          }
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color.White.copy(alpha = 0.22f),
        ) {
          Text(
            text = when {
              session == null -> "None"
              !session.isConductable -> "Cancelled"
              isSaved -> "Saved"
              else -> "Due Now"
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }
    SessionDropdownMenu(
      expanded = menuExpanded,
      sessions = allSessions,
      onDismiss = { menuExpanded = false },
      onSelect = {
        menuExpanded = false
        onSelectSession(it.key)
      },
    )
  }
}

@Composable
private fun SessionDropdownMenu(
  expanded: Boolean,
  sessions: List<EffectiveSession>,
  onDismiss: () -> Unit,
  onSelect: (EffectiveSession) -> Unit,
) {
  DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
    sessions.forEach { session ->
      DropdownMenuItem(
        text = {
          Column {
            Text(
              text = session.subjectName + if (session.isExtraClass) " (Extra)" else "",
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = session.timeSlot + if (!session.isConductable) " • ${session.statusNote}" else "",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        onClick = { onSelect(session) },
      )
    }
  }
}

@Composable
private fun DatePickerCard(
  selectedDate: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  trailingChevronRight: Boolean = false,
) {
  RguktCard(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("date_picker_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.CalendarToday,
          contentDescription = "Select date",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = DateUtils.formatDisplayDate(selectedDate),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = DateUtils.dayName(selectedDate),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Icon(
        imageVector = if (trailingChevronRight) Icons.Filled.ChevronRight else Icons.Filled.KeyboardArrowDown,
        contentDescription = "Change date",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SaveAttendanceButton(
  enabled: Boolean,
  isSaved: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier
      .height(50.dp)
      .testTag("save_attendance_button"),
    shape = RoundedCornerShape(14.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = Color.White,
    ),
  ) {
    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(
      text = if (isSaved) "Update Attendance" else "Save Attendance",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun NonConductableBanner(note: String) {
  val ext = LocalRguktColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = ext.warningBg,
    border = BorderStroke(1.dp, ext.warningColor.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Filled.EventBusy, contentDescription = null, tint = ext.warningColor)
      Spacer(Modifier.width(10.dp))
      Text(
        text = "$note — Excluded from conducted classes.",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun RegisterTableHeader(isWide: Boolean) {
  val ext = LocalRguktColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
    color = ext.tableHeaderBg,
    border = BorderStroke(1.dp, ext.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = if (isWide) 18.dp else 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "#",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(if (isWide) 44.dp else 32.dp),
      )
      Text(
        text = "Roll No.",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(if (isWide) 92.dp else 64.dp),
      )
      Text(
        text = if (isWide) "Student Name" else "Name",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "Status",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun RegisterStudentRow(
  row: StudentRegisterRow,
  isWide: Boolean,
  enabled: Boolean,
  onSelectStatus: (AttendanceStatus) -> Unit,
  onRowClick: () -> Unit,
) {
  val ext = LocalRguktColors.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onRowClick)
      .testTag("register_row_${row.rollNo}"),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = if (isWide) 18.dp else 12.dp, vertical = if (isWide) 10.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = row.index.toString(),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.width(if (isWide) 44.dp else 32.dp),
        )
        Text(
          text = row.rollNo,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.width(if (isWide) 92.dp else 64.dp),
        )
        Text(
          text = row.name,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .padding(end = 8.dp),
        )
        if (isWide) {
          AttendanceStatusPill(
            status = row.status,
            enabled = enabled,
            showDropdownChevron = true,
            onSelectStatus = onSelectStatus,
          )
        } else {
          CompactStatusIconToggle(
            status = row.status,
            enabled = enabled,
            onToggle = {
              val next =
                if (row.status == AttendanceStatus.PRESENT) AttendanceStatus.ABSENT
                else AttendanceStatus.PRESENT
              onSelectStatus(next)
            },
          )
        }
      }
      HorizontalDivider(color = ext.cardBorder, thickness = 0.75.dp)
    }
  }
}
