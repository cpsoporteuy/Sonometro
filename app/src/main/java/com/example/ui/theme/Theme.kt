package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.audio.NoiseTier

@Immutable
data class AcousticColors(
  val quiet: Color,
  val moderate: Color,
  val elevated: Color,
  val loud: Color,
  val hazard: Color,
  val track: Color,
  val gridLine: Color,
  val isDark: Boolean
) {
  fun colorFor(tier: NoiseTier): Color = when (tier) {
    NoiseTier.QUIET -> quiet
    NoiseTier.MODERATE -> moderate
    NoiseTier.ELEVATED -> elevated
    NoiseTier.LOUD -> loud
    NoiseTier.HAZARD -> hazard
  }

  fun colorForDb(db: Float): Color = when {
    db < 55f -> quiet
    db < 70f -> moderate
    db < 85f -> elevated
    db < 100f -> loud
    else -> hazard
  }
}

private val DarkAcousticColors = AcousticColors(
  quiet = SignalEmeraldDark,
  moderate = SignalCyanDark,
  elevated = SignalAmberDark,
  loud = SignalOrangeDark,
  hazard = SignalCrimsonDark,
  track = ObsidianSurfaceHigh,
  gridLine = ObsidianOutlineSubtle,
  isDark = true
)

private val LightAcousticColors = AcousticColors(
  quiet = SignalEmeraldLight,
  moderate = SignalCyanLight,
  elevated = SignalAmberLight,
  loud = SignalOrangeLight,
  hazard = SignalCrimsonLight,
  track = LabSurfaceHigh,
  gridLine = LabOutlineSubtle,
  isDark = false
)

val LocalAcousticColors = staticCompositionLocalOf { DarkAcousticColors }

private val DarkColorScheme = darkColorScheme(
  primary = SignalEmeraldDark,
  onPrimary = Color(0xFF041D12),
  primaryContainer = Color(0xFF0E3B2B),
  onPrimaryContainer = Color(0xFF8FF5C8),
  secondary = SignalCyanDark,
  onSecondary = Color(0xFF04222A),
  secondaryContainer = Color(0xFF0E3540),
  onSecondaryContainer = Color(0xFF9EEAF7),
  tertiary = SignalAmberDark,
  onTertiary = Color(0xFF281A00),
  error = SignalCrimsonDark,
  onError = Color(0xFF2E040C),
  background = ObsidianBackground,
  onBackground = ObsidianOnSurface,
  surface = ObsidianSurface,
  onSurface = ObsidianOnSurface,
  surfaceVariant = ObsidianSurfaceVariant,
  onSurfaceVariant = ObsidianOnSurfaceMuted,
  surfaceContainerLowest = ObsidianBackground,
  surfaceContainerLow = ObsidianSurface,
  surfaceContainer = ObsidianSurfaceVariant,
  surfaceContainerHigh = ObsidianSurfaceHigh,
  outline = ObsidianOutline,
  outlineVariant = ObsidianOutlineSubtle
)

private val LightColorScheme = lightColorScheme(
  primary = SignalEmeraldLight,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFD0F5E4),
  onPrimaryContainer = Color(0xFF002E1B),
  secondary = SignalCyanLight,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFCDEFF8),
  onSecondaryContainer = Color(0xFF002530),
  tertiary = SignalAmberLight,
  onTertiary = Color.White,
  error = SignalCrimsonLight,
  onError = Color.White,
  background = LabBackground,
  onBackground = LabOnSurface,
  surface = LabSurface,
  onSurface = LabOnSurface,
  surfaceVariant = LabSurfaceVariant,
  onSurfaceVariant = LabOnSurfaceMuted,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = LabSurface,
  surfaceContainer = LabSurfaceVariant,
  surfaceContainerHigh = LabSurfaceHigh,
  outline = LabOutline,
  outlineVariant = LabOutlineSubtle
)

private val StudioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonometroTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val acousticColors = if (darkTheme) DarkAcousticColors else LightAcousticColors

  CompositionLocalProvider(LocalAcousticColors provides acousticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = StudioShapes,
      content = content
    )
  }
}
