package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RguktAttendanceApp
import com.example.ui.viewmodel.AttendanceViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val attendanceViewModel: AttendanceViewModel = viewModel()
      RguktAttendanceApp(viewModel = attendanceViewModel)
    }
  }
}
