package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.SubjectAttendanceStat
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.RguktCard
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.LocalRguktColors
import com.example.ui.viewmodel.AttendanceUiState

@Composable
fun StudentsScreen(
  state: AttendanceUiState,
  isWide: Boolean,
  onSearchChange: (String) -> Unit,
  onAddStudent: (String, String, String) -> Unit,
  onUpdateStudent: (StudentEntity) -> Unit,
  onDeleteStudent: (StudentEntity) -> Unit,
  onOpenStudentProfile: (Long) -> Unit,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
  var deletingStudent by remember { mutableStateOf<StudentEntity?>(null) }
  val ext = LocalRguktColors.current

  val filteredStudents = remember(state.students, state.studentSearchQuery) {
    val q = state.studentSearchQuery.trim()
    if (q.isEmpty()) state.students
    else state.students.filter {
      it.name.contains(q, ignoreCase = true) || it.rollNo.contains(q, ignoreCase = true)
    }
  }

  val studentPctMap = remember(state.students, state.records) {
    val grouped = state.records.groupBy { it.studentId }
    state.students.associate { s ->
      val recs = grouped[s.id].orEmpty()
      val pct = if (recs.isEmpty()) 100 else ((recs.count { it.status == AttendanceStatus.PRESENT } * 100.0) / recs.size).toInt()
      s.id to pct
    }
  }

  if (showAddDialog) {
    StudentFormDialog(
      title = "Add Student",
      initialRollNo = "",
      initialName = "",
      initialSection = state.settings.sectionName,
      onDismiss = { showAddDialog = false },
      onConfirm = { roll, name, sec ->
        onAddStudent(roll, name, sec)
        showAddDialog = false
      },
    )
  }

  editingStudent?.let { target ->
    StudentFormDialog(
      title = "Edit Student",
      initialRollNo = target.rollNo,
      initialName = target.name,
      initialSection = target.section,
      onDismiss = { editingStudent = null },
      onConfirm = { roll, name, sec ->
        onUpdateStudent(target.copy(rollNo = roll, name = name, section = sec))
        editingStudent = null
      },
    )
  }

  deletingStudent?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingStudent = null },
      title = { Text("Delete Student?", fontWeight = FontWeight.Bold) },
      text = { Text("Remove ${target.name} (Roll No. ${target.rollNo}) and their attendance records?") },
      dismissButton = { TextButton(onClick = { deletingStudent = null }) { Text("Cancel") } },
      confirmButton = {
        Button(
          onClick = {
            onDeleteStudent(target)
            deletingStudent = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = ext.absentColor),
        ) {
          Text("Delete", color = Color.White)
        }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = if (isWide) 24.dp else 16.dp,
      vertical = if (isWide) 18.dp else 12.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Students (${state.students.size})",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Tap a student to view attendance history and profile",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { showAddDialog = true },
          modifier = Modifier.testTag("add_student_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add Student", color = Color.White)
        }
      }
    }

    item {
      OutlinedTextField(
        value = state.studentSearchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search by Roll No. or Name...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("student_search_input"),
        shape = RoundedCornerShape(14.dp),
      )
    }

    if (filteredStudents.isEmpty()) {
      item {
        EmptyModuleCard(
          icon = Icons.Filled.Groups,
          title = "No Matching Students",
          subtitle = "Try another roll number or name, or add a new student.",
        )
      }
    } else {
      items(filteredStudents, key = { it.id }) { student ->
        val pct = studentPctMap[student.id] ?: 100
        RguktCard(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenStudentProfile(student.id) }
            .testTag("student_card_${student.rollNo}"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StudentAvatar(name = student.name, isLeader = student.isLeader, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text(
              text = student.rollNo,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.width(56.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = student.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${student.section} • $pct% Attendance",
                style = MaterialTheme.typography.bodySmall,
                color = if (pct >= 75) ext.presentText else ext.absentText,
              )
            }
            IconButton(
              onClick = { editingStudent = student },
              modifier = Modifier.testTag("edit_student_${student.rollNo}"),
            ) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit ${student.name}")
            }
            IconButton(
              onClick = { deletingStudent = student },
              modifier = Modifier.testTag("delete_student_${student.rollNo}"),
            ) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete ${student.name}", tint = ext.absentColor)
            }
          }
        }
      }
    }
  }
}

@Composable
fun SubjectsScreen(
  state: AttendanceUiState,
  subjectStats: List<SubjectAttendanceStat>,
  isWide: Boolean,
  onAddSubject: (String, String, String) -> Unit,
  onUpdateSubject: (SubjectEntity) -> Unit,
  onDeleteSubject: (SubjectEntity) -> Unit,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
  var deletingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
  val ext = LocalRguktColors.current
  val statsBySubjectId = remember(subjectStats) { subjectStats.associateBy { it.subjectId } }

  if (showAddDialog) {
    SubjectFormDialog(
      title = "Add Subject",
      initialCode = "",
      initialName = "",
      initialFaculty = "",
      onDismiss = { showAddDialog = false },
      onConfirm = { code, name, faculty ->
        onAddSubject(code, name, faculty)
        showAddDialog = false
      },
    )
  }

  editingSubject?.let { target ->
    SubjectFormDialog(
      title = "Edit Subject",
      initialCode = target.code,
      initialName = target.name,
      initialFaculty = target.facultyName,
      onDismiss = { editingSubject = null },
      onConfirm = { code, name, faculty ->
        onUpdateSubject(target.copy(code = code.uppercase(), name = name, facultyName = faculty))
        editingSubject = null
      },
    )
  }

  deletingSubject?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingSubject = null },
      title = { Text("Delete Subject?", fontWeight = FontWeight.Bold) },
      text = { Text("Delete ${target.name} (${target.code})? Past attendance sessions will remain in backup.") },
      dismissButton = { TextButton(onClick = { deletingSubject = null }) { Text("Cancel") } },
      confirmButton = {
        Button(
          onClick = {
            onDeleteSubject(target)
            deletingSubject = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = ext.absentColor),
        ) {
          Text("Delete", color = Color.White)
        }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = if (isWide) 24.dp else 16.dp,
      vertical = if (isWide) 18.dp else 12.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Subjects (${state.subjects.size})",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Manage course subjects and assigned faculty",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { showAddDialog = true },
          modifier = Modifier.testTag("add_subject_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add Subject", color = Color.White)
        }
      }
    }

    if (state.subjects.isEmpty()) {
      item {
        EmptyModuleCard(
          icon = Icons.Filled.Book,
          title = "No Subjects",
          subtitle = "Add your class subjects to configure the timetable and attendance register.",
        )
      }
    } else {
      items(state.subjects, key = { it.id }) { subject ->
        val stat = statsBySubjectId[subject.id]
        val conductedSessionsCount = state.sessions.count { it.subjectId == subject.id }
        RguktCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            ) {
              Text(
                text = subject.code,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = subject.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Filled.Person,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = subject.facultyName.ifBlank { "Faculty TBA" },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(4.dp))
              Text(
                text = "$conductedSessionsCount classes conducted • ${stat?.percentage ?: 0}% avg attendance",
                style = MaterialTheme.typography.labelMedium,
                color = ext.presentText,
              )
            }
            IconButton(onClick = { editingSubject = subject }) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit ${subject.name}")
            }
            IconButton(onClick = { deletingSubject = subject }) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete ${subject.name}", tint = ext.absentColor)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudentFormDialog(
  title: String,
  initialRollNo: String,
  initialName: String,
  initialSection: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String, String) -> Unit,
) {
  var rollNo by remember { mutableStateOf(initialRollNo) }
  var name by remember { mutableStateOf(initialName) }
  var section by remember { mutableStateOf(initialSection) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = rollNo,
          onValueChange = { rollNo = it },
          label = { Text("Roll No.") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Student Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = section,
          onValueChange = { section = it },
          label = { Text("Section") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    confirmButton = {
      Button(
        onClick = { onConfirm(rollNo, name, section) },
        enabled = rollNo.isNotBlank() && name.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Text("Save", color = Color.White)
      }
    },
  )
}

@Composable
private fun SubjectFormDialog(
  title: String,
  initialCode: String,
  initialName: String,
  initialFaculty: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String, String) -> Unit,
) {
  var code by remember { mutableStateOf(initialCode) }
  var name by remember { mutableStateOf(initialName) }
  var faculty by remember { mutableStateOf(initialFaculty) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("Subject Code (e.g., CS2101)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Subject Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = faculty,
          onValueChange = { faculty = it },
          label = { Text("Faculty Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    confirmButton = {
      Button(
        onClick = { onConfirm(code, name, faculty) },
        enabled = code.isNotBlank() && name.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Text("Save", color = Color.White)
      }
    },
  )
}
