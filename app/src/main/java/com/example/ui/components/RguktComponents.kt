package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AttendanceStatus
import com.example.data.model.DateUtils
import com.example.ui.theme.LocalRguktColors
import com.example.ui.theme.RguktMaroon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun RguktLogoEmblem(size: Dp = 44.dp, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = Color.White,
    border = BorderStroke(2.dp, RguktMaroon.copy(alpha = 0.15f)),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Filled.School,
        contentDescription = "RGUKT Crest",
        tint = RguktMaroon,
        modifier = Modifier.size(size * 0.56f),
      )
    }
  }
}

@Composable
fun StudentAvatar(
  name: String,
  isLeader: Boolean,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  if (isLeader || name.equals("Mahesh Janni", ignoreCase = true)) {
    Image(
      painter = painterResource(id = R.drawable.img_student_avatar_1797506721661),
      contentDescription = "$name avatar",
      contentScale = ContentScale.Crop,
      modifier = modifier
        .size(size)
        .clip(CircleShape)
        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
  } else {
    val initials =
      name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") {
        it.first().uppercaseChar().toString()
      }.ifBlank { "ST" }
    Surface(
      modifier = modifier.size(size),
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = initials,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun RguktCard(
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  content: @Composable () -> Unit,
) {
  val ext = LocalRguktColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    border = BorderStroke(1.dp, ext.cardBorder),
    shadowElevation = if (ext.isDark) 0.dp else 1.dp,
  ) {
    content()
  }
}

@Composable
fun StatSummaryCard(
  icon: ImageVector,
  iconTint: Color,
  count: Int,
  label: String,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  RguktCard(modifier = modifier) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 10.dp else 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = iconTint,
        modifier = Modifier.size(if (compact) 20.dp else 26.dp),
      )
      Spacer(modifier = Modifier.width(if (compact) 8.dp else 12.dp))
      Column {
        Text(
          text = count.toString(),
          style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun AttendanceStatusPill(
  status: AttendanceStatus,
  enabled: Boolean,
  showDropdownChevron: Boolean,
  onSelectStatus: (AttendanceStatus) -> Unit,
  modifier: Modifier = Modifier,
) {
  val ext = LocalRguktColors.current
  val isPresent = status == AttendanceStatus.PRESENT
  val bg = if (isPresent) ext.presentBg else ext.absentBg
  val fg = if (isPresent) ext.presentText else ext.absentText
  val iconTint = if (isPresent) ext.presentColor else ext.absentColor
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    Surface(
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(50))
        .clickable(enabled = enabled) {
          if (showDropdownChevron) {
            expanded = true
          } else {
            onSelectStatus(if (isPresent) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT)
          }
        },
      shape = RoundedCornerShape(50),
      color = bg,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (isPresent) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
          contentDescription = if (isPresent) "Present" else "Absent",
          tint = iconTint,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isPresent) "Present" else "Absent",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = fg,
        )
        if (showDropdownChevron) {
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Change status",
            tint = fg,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      DropdownMenuItem(
        text = { Text("Present", color = ext.presentText, fontWeight = FontWeight.SemiBold) },
        leadingIcon = {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.presentColor)
        },
        onClick = {
          expanded = false
          onSelectStatus(AttendanceStatus.PRESENT)
        },
      )
      DropdownMenuItem(
        text = { Text("Absent", color = ext.absentText, fontWeight = FontWeight.SemiBold) },
        leadingIcon = {
          Icon(Icons.Filled.Cancel, contentDescription = null, tint = ext.absentColor)
        },
        onClick = {
          expanded = false
          onSelectStatus(AttendanceStatus.ABSENT)
        },
      )
    }
  }
}

@Composable
fun CompactStatusIconToggle(
  status: AttendanceStatus,
  enabled: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ext = LocalRguktColors.current
  val isPresent = status == AttendanceStatus.PRESENT
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(48.dp)
      .clip(CircleShape)
      .clickable(enabled = enabled, onClick = onToggle),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = if (isPresent) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
      contentDescription = if (isPresent) "Present, tap to mark absent" else "Absent, tap to mark present",
      tint = if (isPresent) ext.presentColor else ext.absentColor,
      modifier = Modifier.size(24.dp),
    )
  }
}

@Composable
fun ThemeSegmentedToggle(
  isDarkTheme: Boolean,
  onToggleDark: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  showLabels: Boolean = false,
) {
  val ext = LocalRguktColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, ext.cardBorder),
  ) {
    Row(
      modifier = Modifier.padding(4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Surface(
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(50))
          .clickable { onToggleDark(false) }
          .testTag("theme_light_button"),
        shape = RoundedCornerShape(50),
        color = if (!isDarkTheme) MaterialTheme.colorScheme.primary else Color.Transparent,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = if (showLabels) 14.dp else 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.LightMode,
            contentDescription = "Light theme",
            tint = if (!isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          if (showLabels) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Light",
              style = MaterialTheme.typography.labelMedium,
              color = if (!isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      Surface(
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(50))
          .clickable { onToggleDark(true) }
          .testTag("theme_dark_button"),
        shape = RoundedCornerShape(50),
        color = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color.Transparent,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = if (showLabels) 14.dp else 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.DarkMode,
            contentDescription = "Dark theme",
            tint = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          if (showLabels) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Dark",
              style = MaterialTheme.typography.labelMedium,
              color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun AttendanceDonutRing(
  percentage: Int,
  ringColor: Color,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  size: Dp = 92.dp,
  strokeWidth: Dp = 10.dp,
  modifier: Modifier = Modifier,
) {
  val clamped = percentage.coerceIn(0, 100)
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.size(size)) {
      val strokePx = strokeWidth.toPx()
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      drawArc(
        color = ringColor,
        startAngle = -90f,
        sweepAngle = (clamped / 100f) * 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    Text(
      text = "$clamped%",
      style = MaterialTheme.typography.titleLarge.copy(fontSize = (size.value * 0.23f).sp),
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun UpdateAttendanceConfirmDialog(
  studentName: String,
  targetStatus: AttendanceStatus,
  isSessionSaveConfirmation: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val ext = LocalRguktColors.current
  val isPresent = targetStatus == AttendanceStatus.PRESENT
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Text("!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = "Update Attendance?",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    text = {
      if (isSessionSaveConfirmation) {
        Text(
          text = "Are you sure you want to update the saved attendance register for $studentName?",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Text(
          text = buildAnnotatedString {
            append("Are you sure you want to mark this record as ")
            withStyle(
              SpanStyle(
                color = if (isPresent) ext.presentColor else ext.absentColor,
                fontWeight = FontWeight.Bold,
              )
            ) {
              append(if (isPresent) "Present" else "Absent")
            }
            append(" for $studentName?")
          },
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("confirm_dialog_cancel"),
        shape = RoundedCornerShape(10.dp),
      ) {
        Text("Cancel")
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = Modifier.testTag("confirm_dialog_confirm"),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Text("Confirm", color = Color.White)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IsoDatePickerDialog(
  initialIsoDate: String,
  onDateSelected: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialMillis = remember(initialIsoDate) {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    sdf.parse(initialIsoDate)?.time ?: System.currentTimeMillis()
  }
  val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          val millis = datePickerState.selectedDateMillis
          if (millis != null) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
              timeZone = TimeZone.getTimeZone("UTC")
            }
            onDateSelected(sdf.format(Date(millis)))
          }
          onDismiss()
        }
      ) {
        Text("Select")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  ) {
    DatePicker(state = datePickerState)
  }
}

@Composable
fun EmptyModuleCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  RguktCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
        modifier = Modifier.size(44.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
