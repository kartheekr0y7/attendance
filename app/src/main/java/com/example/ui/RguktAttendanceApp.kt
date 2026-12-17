package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppModule
import com.example.data.model.DateUtils
import com.example.ui.components.RguktLogoEmblem
import com.example.ui.components.StudentAvatar
import com.example.ui.components.ThemeSegmentedToggle
import com.example.ui.components.UpdateAttendanceConfirmDialog
import com.example.ui.screens.AttendanceRegisterScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ScheduleChangesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentProfileOverlay
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.theme.LocalRguktColors
import com.example.ui.theme.RguktAttendanceTheme
import com.example.ui.viewmodel.AttendanceUiState
import com.example.ui.viewmodel.AttendanceViewModel
import kotlinx.coroutines.launch

@Composable
fun RguktAttendanceApp(viewModel: AttendanceViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var showNotificationsDialog by remember { mutableStateOf(false) }

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  RguktAttendanceTheme(darkTheme = state.settings.isDarkTheme) {
    val ext = LocalRguktColors.current

    if (showNotificationsDialog) {
      NotificationsDialog(
        state = state,
        onDismiss = { showNotificationsDialog = false },
        onJumpToScheduleChanges = {
          showNotificationsDialog = false
          viewModel.selectModule(AppModule.SCHEDULE_CHANGES)
        },
      )
    }

    state.pendingEdit?.let { pending ->
      UpdateAttendanceConfirmDialog(
        studentName = pending.studentName,
        targetStatus = pending.targetStatus,
        isSessionSaveConfirmation = pending.isSessionSaveConfirmation,
        onDismiss = viewModel::dismissPendingEdit,
        onConfirm = viewModel::confirmPendingEdit,
      )
    }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    ) {
      val isWide = maxWidth >= 760.dp

      if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RguktLogoEmblem(size = 64.dp)
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        }
      } else if (isWide) {
        // Desktop / Tablet Layout: Left Maroon Sidebar + Header + Module Body
        Scaffold(
          snackbarHost = { SnackbarHost(snackbarHostState) },
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .statusBarsPadding()
              .navigationBarsPadding(),
          ) {
            MaroonSidebar(
              activeModule = state.activeModule,
              campusName = state.settings.campusName,
              leaderName = state.settings.leaderName,
              leaderRole = state.settings.leaderRole,
              onSelectModule = viewModel::selectModule,
              onOpenLeaderProfile = {
                state.students.firstOrNull { it.isLeader || it.rollNo == "254" }?.let {
                  viewModel.openStudentProfile(it.id)
                }
              },
            )
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
              DesktopTopHeader(
                state = state,
                onToggleDarkTheme = viewModel::toggleDarkTheme,
                onOpenNotifications = { showNotificationsDialog = true },
              )
              HorizontalDivider(color = ext.cardBorder, thickness = 0.75.dp)
              Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ModuleContentHost(
                  state = state,
                  viewModel = viewModel,
                  isWide = true,
                )
              }
            }
          }
        }
      } else {
        // Compact Phone Layout: ModalNavigationDrawer + Top Bar + Bottom Nav Bar
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        ModalNavigationDrawer(
          drawerState = drawerState,
          drawerContent = {
            ModalDrawerSheet(
              drawerContainerColor = ext.sidebarBg,
              modifier = Modifier.width(260.dp),
            ) {
              MaroonSidebar(
                activeModule = state.activeModule,
                campusName = state.settings.campusName,
                leaderName = state.settings.leaderName,
                leaderRole = state.settings.leaderRole,
                onSelectModule = { mod ->
                  viewModel.selectModule(mod)
                  scope.launch { drawerState.close() }
                },
                onOpenLeaderProfile = {
                  scope.launch { drawerState.close() }
                  state.students.firstOrNull { it.isLeader || it.rollNo == "254" }?.let {
                    viewModel.openStudentProfile(it.id)
                  }
                },
              )
            }
          },
        ) {
          Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
              MobileTopHeader(
                campusName = state.settings.campusName,
                dueCount = state.effectiveSessionsForSelectedDate.count { it.isConductable && it.savedSessionId == null },
                onOpenDrawer = { scope.launch { drawerState.open() } },
                onOpenNotifications = { showNotificationsDialog = true },
              )
            },
            bottomBar = {
              MobileBottomNav(
                activeModule = state.activeModule,
                onSelectModule = viewModel::selectModule,
              )
            },
          ) { innerPadding ->
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            ) {
              ModuleContentHost(
                state = state,
                viewModel = viewModel,
                isWide = false,
              )
            }
          }
        }
      }

      // Student Profile Modal (Wide) or Full-Screen (Mobile)
      val selectedStudent = state.students.firstOrNull { it.id == state.selectedStudentId }
      if (selectedStudent != null) {
        val overallStat = remember(state.records, selectedStudent.id) {
          viewModel.computeStudentOverallStat(selectedStudent.id)
        }
        val subjectStats = remember(state.records, state.sessions, state.subjects, selectedStudent.id) {
          viewModel.computeStudentSubjectStats(selectedStudent.id)
        }
        val historyEntries = remember(
          state.records,
          state.sessions,
          state.subjects,
          state.historyFilter,
          state.customRangeStart,
          state.customRangeEnd,
          selectedStudent.id,
        ) {
          viewModel.computeStudentHistory(selectedStudent.id)
        }
        val studentLogs = remember(state.auditLogs, selectedStudent.id) {
          state.auditLogs.filter { it.studentId == selectedStudent.id }
        }

        StudentProfileOverlay(
          student = selectedStudent,
          overallStat = overallStat,
          subjectStats = subjectStats,
          historyEntries = historyEntries,
          recentLogs = studentLogs,
          activeFilter = state.historyFilter,
          customStart = state.customRangeStart,
          customEnd = state.customRangeEnd,
          isWide = isWide,
          onSelectFilter = viewModel::selectHistoryFilter,
          onSetCustomRange = viewModel::setCustomRange,
          onRequestToggleRecord = { entry ->
            viewModel.requestToggleStudentHistoryRecord(
              studentId = selectedStudent.id,
              studentName = selectedStudent.name,
              recordId = entry.recordId,
              date = entry.date,
              subjectName = entry.subjectName,
              currentStatus = entry.status,
            )
          },
          onClose = viewModel::closeStudentProfile,
        )
      }
    }
  }
}

@Composable
private fun ModuleContentHost(
  state: AttendanceUiState,
  viewModel: AttendanceViewModel,
  isWide: Boolean,
) {
  when (state.activeModule) {
    AppModule.OVERVIEW -> OverviewScreen(
      state = state,
      isWide = isWide,
      onSelectDate = viewModel::selectDate,
      onSelectSession = viewModel::selectSession,
      onToggleStudentStatus = viewModel::toggleStudentDraftStatus,
      onSaveAttendance = viewModel::requestSaveActiveSession,
      onOpenStudentProfile = viewModel::openStudentProfile,
    )
    AppModule.ATTENDANCE -> AttendanceRegisterScreen(
      state = state,
      isWide = isWide,
      onSelectDate = viewModel::selectDate,
      onSelectSession = viewModel::selectSession,
      onToggleStudentStatus = viewModel::toggleStudentDraftStatus,
      onMarkAll = viewModel::markAllRegister,
      onSaveAttendance = viewModel::requestSaveActiveSession,
      onOpenStudentProfile = viewModel::openStudentProfile,
    )
    AppModule.TIMETABLE -> TimetableScreen(
      state = state,
      isWide = isWide,
      onSelectDay = viewModel::selectTimetableDay,
      onAddPeriod = viewModel::addTimetablePeriod,
      onUpdatePeriod = viewModel::updateTimetablePeriod,
      onDeletePeriod = viewModel::deleteTimetablePeriod,
    )
    AppModule.STUDENTS -> StudentsScreen(
      state = state,
      isWide = isWide,
      onSearchChange = viewModel::updateStudentSearch,
      onAddStudent = viewModel::addStudent,
      onUpdateStudent = viewModel::updateStudent,
      onDeleteStudent = viewModel::deleteStudent,
      onOpenStudentProfile = viewModel::openStudentProfile,
    )
    AppModule.SUBJECTS -> {
      val subjectStats = remember(state.records, state.sessions, state.subjects) {
        viewModel.computeSubjectReports()
      }
      SubjectsScreen(
        state = state,
        subjectStats = subjectStats,
        isWide = isWide,
        onAddSubject = viewModel::addSubject,
        onUpdateSubject = viewModel::updateSubject,
        onDeleteSubject = viewModel::deleteSubject,
      )
    }
    AppModule.REPORTS -> {
      val dailyReports = remember(state.sessions, state.records, state.subjects, state.selectedDate) {
        viewModel.computeDailyReports(state.selectedDate)
      }
      val subjectReports = remember(state.sessions, state.records, state.subjects) {
        viewModel.computeSubjectReports()
      }
      val monthlyReports = remember(state.sessions, state.records, state.students, state.selectedReportMonth) {
        viewModel.computeMonthlyReports(state.selectedReportMonth)
      }
      ReportsScreen(
        state = state,
        dailyReports = dailyReports,
        subjectReports = subjectReports,
        monthlyReports = monthlyReports,
        isWide = isWide,
        onSelectTab = viewModel::selectReportTab,
        onSelectDate = viewModel::selectDate,
        onSelectMonth = viewModel::selectReportMonth,
        onBuildCsv = viewModel::buildReportCsv,
        onNotify = viewModel::showMessage,
        onOpenStudentProfile = viewModel::openStudentProfile,
      )
    }
    AppModule.SCHEDULE_CHANGES -> ScheduleChangesScreen(
      state = state,
      isWide = isWide,
      onAddScheduleChange = viewModel::addScheduleChange,
      onDeleteScheduleChange = viewModel::deleteScheduleChange,
    )
    AppModule.SETTINGS -> SettingsScreen(
      state = state,
      isWide = isWide,
      onToggleDarkTheme = viewModel::toggleDarkTheme,
      onUpdateSettings = viewModel::updateSettings,
      onExportJsonBackup = viewModel::buildJsonBackup,
      onRestoreJsonBackup = viewModel::restoreJsonBackup,
      onResetSampleData = viewModel::resetToSampleData,
      onNotify = viewModel::showMessage,
    )
  }
}

@Composable
private fun MaroonSidebar(
  activeModule: AppModule,
  campusName: String,
  leaderName: String,
  leaderRole: String,
  onSelectModule: (AppModule) -> Unit,
  onOpenLeaderProfile: () -> Unit,
) {
  val ext = LocalRguktColors.current
  Column(
    modifier = Modifier
      .width(222.dp)
      .fillMaxHeight()
      .background(ext.sidebarBg)
      .padding(vertical = 18.dp, horizontal = 12.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState()),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        RguktLogoEmblem(size = 54.dp)
        Spacer(Modifier.height(8.dp))
        Text(
          text = "RGUKT",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = campusName,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.78f),
        )
      }

      AppModule.entries.forEach { module ->
        val selected = activeModule == module
        val icon = moduleIcon(module, selected)
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectModule(module) }
            .testTag("sidebar_${module.name.lowercase()}"),
          shape = RoundedCornerShape(10.dp),
          color = if (selected) ext.sidebarActivePill else Color.Transparent,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = module.label,
              tint = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
              text = module.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Column {
      HorizontalDivider(color = Color.White.copy(alpha = 0.16f), modifier = Modifier.padding(vertical = 10.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(12.dp))
          .clickable(onClick = onOpenLeaderProfile)
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StudentAvatar(name = leaderName, isLeader = true, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = leaderName,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = leaderRole,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
          )
        }
        Icon(
          Icons.Filled.KeyboardArrowDown,
          contentDescription = "View leader profile",
          tint = Color.White.copy(alpha = 0.75f),
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun DesktopTopHeader(
  state: AttendanceUiState,
  onToggleDarkTheme: (Boolean) -> Unit,
  onOpenNotifications: () -> Unit,
) {
  val dueCount = state.effectiveSessionsForSelectedDate.count { it.isConductable && it.savedSessionId == null }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .padding(horizontal = 24.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Attendance Tracker",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "${state.settings.universityName}, ${state.settings.campusName} • ${state.settings.sectionName}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      ThemeSegmentedToggle(
        isDarkTheme = state.settings.isDarkTheme,
        onToggleDark = onToggleDarkTheme,
      )
      IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("notifications_button")) {
        BadgedBox(
          badge = {
            if (dueCount > 0) {
              Badge(containerColor = MaterialTheme.colorScheme.primary) {
                Text(dueCount.toString(), color = Color.White)
              }
            }
          }
        ) {
          Icon(
            imageVector = Icons.Filled.Notifications,
            contentDescription = "Notifications",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun MobileTopHeader(
  campusName: String,
  dueCount: Int,
  onOpenDrawer: () -> Unit,
  onOpenNotifications: () -> Unit,
) {
  val ext = LocalRguktColors.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding(),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, ext.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("mobile_drawer_button")) {
          Icon(Icons.Filled.Menu, contentDescription = "Open menu")
        }
        RguktLogoEmblem(size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column {
          Text(
            text = "RGUKT",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = campusName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("mobile_notifications_button")) {
        BadgedBox(
          badge = {
            if (dueCount > 0) {
              Badge(containerColor = MaterialTheme.colorScheme.primary) {
                Text(dueCount.toString(), color = Color.White)
              }
            }
          }
        ) {
          Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
        }
      }
    }
  }
}

@Composable
private fun MobileBottomNav(
  activeModule: AppModule,
  onSelectModule: (AppModule) -> Unit,
) {
  val items = listOf(
    AppModule.OVERVIEW to "Overview",
    AppModule.ATTENDANCE to "Attendance",
    AppModule.TIMETABLE to "Timetable",
    AppModule.REPORTS to "Reports",
    AppModule.STUDENTS to "Students",
  )
  NavigationBar(
    containerColor = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    items.forEach { (module, shortLabel) ->
      val selected = activeModule == module
      NavigationBarItem(
        selected = selected,
        onClick = { onSelectModule(module) },
        icon = {
          Icon(
            imageVector = moduleIcon(module, selected),
            contentDescription = module.label,
          )
        },
        label = {
          Text(
            text = shortLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
          )
        },
        colors = NavigationBarItemDefaults.colors(
          selectedIconColor = MaterialTheme.colorScheme.primary,
          selectedTextColor = MaterialTheme.colorScheme.primary,
          indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        ),
      )
    }
  }
}

@Composable
private fun NotificationsDialog(
  state: AttendanceUiState,
  onDismiss: () -> Unit,
  onJumpToScheduleChanges: () -> Unit,
) {
  val dueSessions = state.effectiveSessionsForSelectedDate.filter { it.isConductable && it.savedSessionId == null }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Class Alerts", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Date: ${DateUtils.formatDisplayDate(state.selectedDate)}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        if (dueSessions.isEmpty()) {
          Text("All scheduled sessions for this date are up to date.")
        } else {
          Text("${dueSessions.size} session(s) pending attendance:")
          dueSessions.forEach { s ->
            Text("• ${s.timeSlot} — ${s.subjectName}", style = MaterialTheme.typography.bodyMedium)
          }
        }
        val dateChanges = state.scheduleChanges.filter { it.date == state.selectedDate }
        if (dateChanges.isNotEmpty()) {
          HorizontalDivider()
          Text("Schedule Changes:", style = MaterialTheme.typography.labelLarge)
          dateChanges.forEach { c ->
            Text("• ${c.type.label}: ${c.timeSlot} ${c.note}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onJumpToScheduleChanges) { Text("Schedule Changes") }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

private fun moduleIcon(module: AppModule, selected: Boolean): ImageVector =
  when (module) {
    AppModule.OVERVIEW -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppModule.ATTENDANCE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppModule.TIMETABLE -> Icons.Filled.AccessTime
    AppModule.STUDENTS -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
    AppModule.SUBJECTS -> if (selected) Icons.Filled.Book else Icons.Outlined.Book
    AppModule.REPORTS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
    AppModule.SCHEDULE_CHANGES -> if (selected) Icons.Filled.EventRepeat else Icons.Outlined.EventRepeat
    AppModule.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
  }
