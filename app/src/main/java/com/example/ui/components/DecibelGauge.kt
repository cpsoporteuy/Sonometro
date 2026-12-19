package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AcousticReference
import com.example.audio.WeightingMode
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalAcousticColors
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MAX_SCALE_DB = 130f
private const val START_ANGLE = 145f
private const val SWEEP_ANGLE = 250f

@Composable
fun DecibelGauge(
  currentDb: Float,
  peakHoldDb: Float,
  hasData: Boolean,
  isRecording: Boolean,
  isPaused: Boolean,
  alertActive: Boolean,
  weightingMode: WeightingMode,
  elapsedText: String,
  modifier: Modifier = Modifier
) {
  val acoustic = LocalAcousticColors.current
  val displayDb = if (hasData) currentDb else 0f
  val classification = AcousticReference.classify(displayDb)

  val animatedDb by animateFloatAsState(
    targetValue = displayDb.coerceIn(0f, MAX_SCALE_DB),
    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
    label = "gauge_db"
  )
  val animatedPeak by animateFloatAsState(
    targetValue = if (hasData) peakHoldDb.coerceIn(0f, MAX_SCALE_DB) else 0f,
    animationSpec = tween(durationMillis = 140),
    label = "gauge_peak"
  )
  val targetColor = when {
    !hasData -> MaterialTheme.colorScheme.onSurfaceVariant
    alertActive -> acoustic.hazard
    else -> acoustic.colorFor(classification.tier)
  }
  val accentColor by animateColorAsState(
    targetValue = targetColor,
    animationSpec = tween(durationMillis = 220),
    label = "gauge_color"
  )

  val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
  val pulseAlpha by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_alpha"
  )

  val trackColor = acoustic.track
  val subtleTick = MaterialTheme.colorScheme.outline
  val majorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
  val glowBase = if (hasData) accentColor else MaterialTheme.colorScheme.primary

  Box(
    modifier = modifier
      .widthIn(max = 320.dp)
      .aspectRatio(1f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val diameter = minOf(size.width, size.height)
      val strokePx = diameter * 0.056f
      val inset = diameter * 0.11f
      val arcSize = Size(diameter - inset * 2f, diameter - inset * 2f)
      val topLeft = Offset((size.width - arcSize.width) / 2f, (size.height - arcSize.height) / 2f)
      val center = Offset(size.width / 2f, size.height / 2f)
      val tickOuter = arcSize.width / 2f + strokePx * 0.92f
      val tickInnerMinor = tickOuter - diameter * 0.022f
      val tickInnerMajor = tickOuter - diameter * 0.044f

      // Subtle atmospheric radial backlight behind gauge
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glowBase.copy(alpha = if (hasData && isRecording && !isPaused) 0.18f else 0.07f),
            Color.Transparent
          ),
          center = center,
          radius = diameter * 0.48f
        ),
        radius = diameter * 0.48f,
        center = center
      )

      // Graduated instrument tick marks (0 to 130 dB)
      val totalTicks = 52
      for (i in 0..totalTicks) {
        val ratio = i.toFloat() / totalTicks.toFloat()
        val angleDeg = START_ANGLE + ratio * SWEEP_ANGLE
        val rad = angleDeg * PI / 180.0
        val isMajor = i % 4 == 0
        val tickDb = ratio * MAX_SCALE_DB
        val isLit = hasData && tickDb <= animatedDb
        val innerR = if (isMajor) tickInnerMajor else tickInnerMinor
        val start = Offset(
          center.x + (cos(rad) * innerR).toFloat(),
          center.y + (sin(rad) * innerR).toFloat()
        )
        val end = Offset(
          center.x + (cos(rad) * tickOuter).toFloat(),
          center.y + (sin(rad) * tickOuter).toFloat()
        )
        drawLine(
          color = when {
            isLit -> acoustic.colorForDb(tickDb)
            isMajor -> majorTickColor
            else -> subtleTick.copy(alpha = 0.55f)
          },
          start = start,
          end = end,
          strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.25.dp.toPx(),
          cap = StrokeCap.Round
        )
      }

      // Base arc track
      drawArc(
        color = trackColor,
        startAngle = START_ANGLE,
        sweepAngle = SWEEP_ANGLE,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
      )

      // Active swept arc with multi-stop acoustic gradient
      if (animatedDb > 0.5f) {
        val activeSweep = (animatedDb / MAX_SCALE_DB).coerceIn(0f, 1f) * SWEEP_ANGLE
        drawArc(
          brush = Brush.sweepGradient(
            0.0f to acoustic.quiet,
            0.35f to acoustic.moderate,
            0.55f to acoustic.elevated,
            0.78f to acoustic.loud,
            1.0f to acoustic.hazard,
            center = center
          ),
          startAngle = START_ANGLE,
          sweepAngle = activeSweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
      }

      // Peak hold indicator dot
      if (hasData && animatedPeak > 2f) {
        val peakRatio = (animatedPeak / MAX_SCALE_DB).coerceIn(0f, 1f)
        val peakAngleRad = (START_ANGLE + peakRatio * SWEEP_ANGLE) * PI / 180.0
        val arcRadius = arcSize.width / 2f
        val peakPos = Offset(
          center.x + (cos(peakAngleRad) * arcRadius).toFloat(),
          center.y + (sin(peakAngleRad) * arcRadius).toFloat()
        )
        drawCircle(
          color = acoustic.colorForDb(animatedPeak).copy(alpha = 0.35f),
          radius = strokePx * 0.72f,
          center = peakPos
        )
        drawCircle(
          color = Color.White,
          radius = strokePx * 0.32f,
          center = peakPos
        )
      }
    }

    // Center telemetry readout
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 32.dp)
    ) {
      // Live status indicator
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        val dotColor = when {
          isRecording && !isPaused -> if (alertActive) acoustic.hazard else acoustic.quiet
          isPaused -> acoustic.elevated
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(
          modifier = Modifier
            .size(7.dp)
            .alpha(if (isRecording && !isPaused) pulseAlpha else 1f)
            .clip(CircleShape)
            .background(dotColor)
        )
        Text(
          text = when {
            isRecording && !isPaused -> "EN VIVO · $elapsedText"
            isPaused -> "PAUSA · $elapsedText"
            else -> "LISTO"
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Primary numeric readout (JetBrains Mono tabular)
      val formattedValue = if (hasData) String.format(Locale.US, "%.1f", animatedDb) else "--.-"
      Text(
        text = formattedValue,
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 58.sp,
        lineHeight = 62.sp,
        letterSpacing = (-2).sp,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
      )

      Text(
        text = weightingMode.unit,
        style = MaterialTheme.typography.labelMedium,
        color = accentColor,
        letterSpacing = 1.2.sp
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Acoustic classification badge
      Surface(
        color = accentColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp)
      ) {
        Text(
          text = if (hasData) classification.title else "Toca Iniciar",
          fontFamily = DisplayFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          color = if (hasData) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          maxLines = 1
        )
      }
    }

    // Bottom scale anchors (0 / 130)
    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 14.dp, start = 48.dp, end = 48.dp),
      horizontalArrangement = Arrangement.spacedBy(96.dp)
    ) {
      Text(
        text = "0",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
      )
      Text(
        text = "130",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
      )
    }
  }
}
