package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleChangeEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetablePeriodEntity
import com.example.data.model.DateUtils
import com.example.data.model.ScheduleChangeType
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.RguktCard
import com.example.ui.theme.LocalRguktColors
import com.example.ui.viewmodel.AttendanceUiState

private val PRESET_TIME_SLOTS = listOf(
  "9:00 – 10:00 AM",
  "10:00 – 11:00 AM",
  "11:00 – 12:00 PM",
  "1:00 – 2:00 PM",
  "2:00 – 3:00 PM",
  "3:00 – 4:00 PM",
  "4:00 – 5:00 PM",
)

@Composable
fun TimetableScreen(
  state: AttendanceUiState,
  isWide: Boolean,
  onSelectDay: (Int) -> Unit,
  onAddPeriod: (Int, String, Long) -> Unit,
  onUpdatePeriod: (TimetablePeriodEntity) -> Unit,
  onDeletePeriod: (TimetablePeriodEntity) -> Unit,
) {
  var isEditingMode by remember { mutableStateOf(false) }
  var editingPeriod by remember { mutableStateOf<TimetablePeriodEntity?>(null) }
  var showAddDialog by remember { mutableStateOf(false) }
  val ext = LocalRguktColors.current
  val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }
  val dayPeriods = remember(state.timetable, state.selectedTimetableDay) {
    state.timetable.filter { it.dayOfWeek == state.selectedTimetableDay }.sortedBy { it.sortOrder }
  }

  if (showAddDialog) {
    TimetablePeriodDialog(
      title = "Add Timetable Period",
      initialTimeSlot = PRESET_TIME_SLOTS[1],
      initialSubjectId = state.subjects.firstOrNull()?.id ?: 1L,
      subjects = state.subjects,
      onDismiss = { showAddDialog = false },
      onConfirm = { slot, subjectId ->
        onAddPeriod(state.selectedTimetableDay, slot, subjectId)
        showAddDialog = false
      },
    )
  }

  editingPeriod?.let { target ->
    TimetablePeriodDialog(
      title = "Edit Period",
      initialTimeSlot = target.timeSlot,
      initialSubjectId = target.subjectId,
      subjects = state.subjects,
      onDismiss = { editingPeriod = null },
      onConfirm = { slot, subjectId ->
        onUpdatePeriod(target.copy(timeSlot = slot, subjectId = subjectId))
        editingPeriod = null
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Timetable",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Weekly class periods and subject schedule",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (isEditingMode && state.subjects.isNotEmpty()) {
          Button(
            onClick = { showAddDialog = true },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Period", color = Color.White)
          }
        }
      }
    }

    item {
      RguktCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          // Day tabs (Mon, Tue, Wed, Thu, Fri, Sat)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            (1..6).forEach { day ->
              val selected = state.selectedTimetableDay == day
              Surface(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onSelectDay(day) }
                  .testTag("timetable_day_$day"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = DateUtils.dayShortName(day),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          if (dayPeriods.isEmpty()) {
            Text(
              text = "No periods scheduled for ${DateUtils.dayShortName(state.selectedTimetableDay)}.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 12.dp),
            )
          } else {
            Column {
              dayPeriods.forEachIndexed { idx, period ->
                val subject = subjectMap[period.subjectId]
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = period.timeSlot,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.9f),
                  )
                  Column(modifier = Modifier.weight(1.1f)) {
                    Text(
                      text = subject?.name ?: "Unknown Subject",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (subject != null) {
                      Text(
                        text = "${subject.code} • ${subject.facultyName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  if (isEditingMode) {
                    Row {
                      IconButton(onClick = { editingPeriod = period }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit period")
                      }
                      IconButton(onClick = { onDeletePeriod(period) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete period", tint = ext.absentColor)
                      }
                    }
                  }
                }
                if (idx < dayPeriods.lastIndex) {
                  HorizontalDivider(color = ext.cardBorder, thickness = 0.75.dp)
                }
              }
            }
          }

          OutlinedButton(
            onClick = { isEditingMode = !isEditingMode },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("edit_timetable_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ext.cardBorder),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isEditingMode) "Done Editing" else "Edit Timetable")
          }
        }
      }
    }
  }
}

@Composable
fun ScheduleChangesScreen(
  state: AttendanceUiState,
  isWide: Boolean,
  onAddScheduleChange: (String, ScheduleChangeType, String, Long?, String) -> Unit,
  onDeleteScheduleChange: (ScheduleChangeEntity) -> Unit,
) {
  var selectedType by remember { mutableStateOf(ScheduleChangeType.EXTRA_CLASS) }
  var selectedDate by remember { mutableStateOf(state.selectedDate) }
  var selectedSlot by remember { mutableStateOf("3:00 – 4:00 PM") }
  var selectedSubjectId by remember(state.subjects) {
    mutableStateOf(state.subjects.firstOrNull()?.id)
  }
  var note by remember { mutableStateOf("") }

  var showDatePicker by remember { mutableStateOf(false) }
  var showSlotMenu by remember { mutableStateOf(false) }
  var showSubjectMenu by remember { mutableStateOf(false) }

  val ext = LocalRguktColors.current
  val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }

  if (showDatePicker) {
    IsoDatePickerDialog(
      initialIsoDate = selectedDate,
      onDateSelected = { selectedDate = it },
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
      Column {
        Text(
          text = "Schedule Changes",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Extra classes, faculty leave, cancellations, and holidays",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      RguktCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          // 4 segmented pills matching Screenshot 1
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ScheduleChangeType.entries.forEach { type ->
              val active = selectedType == type
              Surface(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { selectedType = type },
                shape = RoundedCornerShape(10.dp),
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                border = if (active) null else BorderStroke(1.dp, ext.cardBorder),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = type.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          // Helper info banner
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = selectedType.helperText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          // Date row
          FormSelectorRow(
            label = "Date",
            icon = Icons.Filled.CalendarToday,
            value = DateUtils.formatDisplayDate(selectedDate),
            onClick = { showDatePicker = true },
          )

          // Time row (not needed for whole-day Holiday, kept visible for non-holiday)
          if (selectedType != ScheduleChangeType.HOLIDAY) {
            Box {
              FormSelectorRow(
                label = "Time",
                icon = Icons.Filled.AccessTime,
                value = selectedSlot,
                onClick = { showSlotMenu = true },
              )
              DropdownMenu(expanded = showSlotMenu, onDismissRequest = { showSlotMenu = false }) {
                PRESET_TIME_SLOTS.forEach { slot ->
                  DropdownMenuItem(
                    text = { Text(slot) },
                    onClick = {
                      selectedSlot = slot
                      showSlotMenu = false
                    },
                  )
                }
              }
            }

            // Subject row
            val activeSubject = state.subjects.firstOrNull { it.id == selectedSubjectId }
            Box {
              FormSelectorRow(
                label = "Subject",
                icon = Icons.Filled.Book,
                value = activeSubject?.name ?: "Select Subject",
                showChevron = true,
                onClick = { showSubjectMenu = true },
              )
              DropdownMenu(expanded = showSubjectMenu, onDismissRequest = { showSubjectMenu = false }) {
                state.subjects.forEach { subject ->
                  DropdownMenuItem(
                    text = { Text("${subject.name} (${subject.code})") },
                    onClick = {
                      selectedSubjectId = subject.id
                      showSubjectMenu = false
                    },
                  )
                }
              }
            }
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = {
              Text(
                if (selectedType == ScheduleChangeType.HOLIDAY) "Holiday Reason (e.g., Sankranti)"
                else "Note (optional)"
              )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
          )

          Button(
            onClick = {
              onAddScheduleChange(
                selectedDate,
                selectedType,
                if (selectedType == ScheduleChangeType.HOLIDAY) "All Day" else selectedSlot,
                if (selectedType == ScheduleChangeType.HOLIDAY) null else selectedSubjectId,
                note,
              )
              note = ""
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("add_schedule_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          ) {
            Text("Add Schedule", color = Color.White, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    item {
      Text(
        text = "Recorded Schedule Changes (${state.scheduleChanges.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    if (state.scheduleChanges.isEmpty()) {
      item {
        EmptyModuleCard(
          icon = Icons.Filled.Schedule,
          title = "No Schedule Changes",
          subtitle = "Add extra classes, faculty leaves, cancellations, or holidays above.",
        )
      }
    } else {
      items(state.scheduleChanges, key = { it.id }) { change ->
        val subjectName = change.subjectId?.let { subjectMap[it]?.name }
        RguktCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color =
                    if (change.type == ScheduleChangeType.EXTRA_CLASS) ext.presentBg
                    else ext.absentBg,
                ) {
                  Text(
                    text = change.type.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (change.type == ScheduleChangeType.EXTRA_CLASS) ext.presentText
                      else ext.absentText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                  text = DateUtils.formatDisplayDate(change.date),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Spacer(Modifier.height(4.dp))
              Text(
                text = listOfNotNull(subjectName, change.timeSlot, change.note.takeIf { it.isNotBlank() })
                  .joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onDeleteScheduleChange(change) }) {
              Icon(
                Icons.Filled.Delete,
                contentDescription = "Delete schedule change",
                tint = ext.absentColor,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FormSelectorRow(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  value: String,
  showChevron: Boolean = false,
  onClick: () -> Unit,
) {
  val ext = LocalRguktColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.width(105.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Surface(
      modifier = Modifier
        .weight(1f)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick),
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, ext.cardBorder),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = value,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (showChevron) {
          Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun TimetablePeriodDialog(
  title: String,
  initialTimeSlot: String,
  initialSubjectId: Long,
  subjects: List<SubjectEntity>,
  onDismiss: () -> Unit,
  onConfirm: (String, Long) -> Unit,
) {
  var timeSlot by remember { mutableStateOf(initialTimeSlot) }
  var selectedSubjectId by remember { mutableStateOf(initialSubjectId) }
  var showSlotMenu by remember { mutableStateOf(false) }
  var showSubjMenu by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box {
          OutlinedButton(
            onClick = { showSlotMenu = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text("Time: $timeSlot", modifier = Modifier.weight(1f))
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
          }
          DropdownMenu(expanded = showSlotMenu, onDismissRequest = { showSlotMenu = false }) {
            PRESET_TIME_SLOTS.forEach { slot ->
              DropdownMenuItem(
                text = { Text(slot) },
                onClick = {
                  timeSlot = slot
                  showSlotMenu = false
                },
              )
            }
          }
        }
        Box {
          val subjName = subjects.firstOrNull { it.id == selectedSubjectId }?.name ?: "Select Subject"
          OutlinedButton(
            onClick = { showSubjMenu = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text("Subject: $subjName", modifier = Modifier.weight(1f))
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
          }
          DropdownMenu(expanded = showSubjMenu, onDismissRequest = { showSubjMenu = false }) {
            subjects.forEach { subj ->
              DropdownMenuItem(
                text = { Text("${subj.name} (${subj.code})") },
                onClick = {
                  selectedSubjectId = subj.id
                  showSubjMenu = false
                },
              )
            }
          }
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    confirmButton = {
      Button(
        onClick = { onConfirm(timeSlot, selectedSubjectId) },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Text("Save", color = Color.White)
      }
    },
  )
}
