package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class HyperAccentColors(
  val azure: Color,
  val cyan: Color,
  val violet: Color,
  val emerald: Color,
  val amber: Color,
  val coral: Color,
)

val LocalHyperAccents = staticCompositionLocalOf {
  HyperAccentColors(
    azure = HyperBlue,
    cyan = HyperCyan,
    violet = HyperViolet,
    emerald = HyperEmerald,
    amber = HyperAmber,
    coral = HyperCoral,
  )
}

private val DarkColorScheme =
  darkColorScheme(
    primary = HyperBlueDark,
    onPrimary = Color(0xFF001C3B),
    primaryContainer = Color(0xFF0E3A6B),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = HyperViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2E1E5C),
    onSecondaryContainer = Color(0xFFE9DDFF),
    tertiary = HyperCyan,
    onTertiary = Color(0xFF002026),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2A3C),
    error = HyperCoral,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = HyperBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF00326B),
    secondary = HyperViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE7FF),
    onSecondaryContainer = Color(0xFF391486),
    tertiary = HyperCyan,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = HyperCoral,
  )

private val HyperShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun HyperTaskTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val accents =
    HyperAccentColors(
      azure = if (darkTheme) HyperBlueDark else HyperBlue,
      cyan = HyperCyan,
      violet = if (darkTheme) Color(0xFF9F7AEA) else HyperViolet,
      emerald = if (darkTheme) Color(0xFF34D399) else HyperEmerald,
      amber = if (darkTheme) Color(0xFFFBBF24) else HyperAmber,
      coral = if (darkTheme) Color(0xFFF87171) else HyperCoral,
    )

  CompositionLocalProvider(LocalHyperAccents provides accents) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = HyperTypography,
      shapes = HyperShapes,
      content = content,
    )
  }
}
