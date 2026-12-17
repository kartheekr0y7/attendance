package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class RguktExtendedColors(
  val isDark: Boolean,
  val sidebarBg: Color,
  val sidebarActivePill: Color,
  val sessionBannerBg: Color,
  val cardBorder: Color,
  val tableHeaderBg: Color,
  val presentColor: Color,
  val presentBg: Color,
  val presentText: Color,
  val absentColor: Color,
  val absentBg: Color,
  val absentText: Color,
  val warningColor: Color,
  val warningBg: Color,
)

val LocalRguktColors = staticCompositionLocalOf {
  RguktExtendedColors(
    isDark = false,
    sidebarBg = RguktMaroonSidebar,
    sidebarActivePill = RguktMaroonActivePill,
    sessionBannerBg = RguktMaroonLightTint,
    cardBorder = WarmBorder,
    tableHeaderBg = WarmSurfaceSubtle,
    presentColor = PresentGreen,
    presentBg = PresentGreenBgLight,
    presentText = PresentGreenText,
    absentColor = AbsentRed,
    absentBg = AbsentRedBgLight,
    absentText = AbsentRedText,
    warningColor = WarningAmber,
    warningBg = WarningAmberBgLight,
  )
}

private val LightColorScheme =
  lightColorScheme(
    primary = RguktMaroon,
    onPrimary = Color.White,
    primaryContainer = RguktMaroonLightTint,
    onPrimaryContainer = RguktMaroonDark,
    secondary = RguktMaroonMuted,
    onSecondary = Color.White,
    background = WarmBackground,
    onBackground = WarmTextPrimary,
    surface = WarmSurface,
    onSurface = WarmTextPrimary,
    surfaceVariant = WarmSurfaceSubtle,
    onSurfaceVariant = WarmTextSecondary,
    outline = WarmBorder,
    error = AbsentRed,
    onError = Color.White,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFFB72B3A),
    onPrimary = Color.White,
    primaryContainer = DarkMaroonBanner,
    onPrimaryContainer = Color(0xFFFFD9DC),
    secondary = Color(0xFFD16B75),
    onSecondary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = Color(0xFFEF5350),
    onError = Color.White,
  )

private val RguktShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun RguktAttendanceTheme(
  darkTheme: Boolean,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors =
    if (darkTheme) {
      RguktExtendedColors(
        isDark = true,
        sidebarBg = RguktMaroonDark,
        sidebarActivePill = RguktMaroon,
        sessionBannerBg = DarkMaroonBanner,
        cardBorder = DarkBorder,
        tableHeaderBg = DarkSurfaceSubtle,
        presentColor = Color(0xFF4ADE80),
        presentBg = PresentGreenBgDark,
        presentText = Color(0xFF86EFAC),
        absentColor = Color(0xFFF87171),
        absentBg = AbsentRedBgDark,
        absentText = Color(0xFFFCA5A5),
        warningColor = Color(0xFFFBBF24),
        warningBg = WarningAmberBgDark,
      )
    } else {
      RguktExtendedColors(
        isDark = false,
        sidebarBg = RguktMaroonSidebar,
        sidebarActivePill = RguktMaroonActivePill,
        sessionBannerBg = RguktMaroonLightTint,
        cardBorder = WarmBorder,
        tableHeaderBg = WarmSurfaceSubtle,
        presentColor = PresentGreen,
        presentBg = PresentGreenBgLight,
        presentText = PresentGreenText,
        absentColor = AbsentRed,
        absentBg = AbsentRedBgLight,
        absentText = AbsentRedText,
        warningColor = WarningAmber,
        warningBg = WarningAmberBgLight,
      )
    }

  CompositionLocalProvider(LocalRguktColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = RguktShapes,
      content = content,
    )
  }
}
