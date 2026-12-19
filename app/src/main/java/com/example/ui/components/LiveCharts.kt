package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.SoundFrame
import com.example.ui.theme.LocalAcousticColors
import java.util.Locale

@Composable
fun LiveTimelineChart(
  history: List<Float>,
  alertThresholdDb: Float,
  alertEnabled: Boolean,
  modifier: Modifier = Modifier,
  height: Dp = 128.dp
) {
  val acoustic = LocalAcousticColors.current
  val gridColor = acoustic.gridLine
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
  val latestDb = history.lastOrNull() ?: 0f
  val lineColor = if (history.isNotEmpty()) acoustic.colorForDb(latestDb) else MaterialTheme.colorScheme.primary

  Row(modifier = modifier.fillMaxWidth()) {
    // Left scale axis labels
    Column(
      modifier = Modifier
        .height(height)
        .padding(end = 6.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      listOf("120", "85", "50", "20").forEach { tick ->
        Text(
          text = tick,
          style = MaterialTheme.typography.labelSmall,
          color = labelColor.copy(alpha = 0.7f),
          textAlign = TextAlign.End
        )
      }
    }

    Canvas(
      modifier = Modifier
        .weight(1f)
        .height(height)
    ) {
      val minDb = 20f
      val maxDb = 120f
      val range = maxDb - minDb

      fun yForDb(db: Float): Float {
        val norm = ((db - minDb) / range).coerceIn(0f, 1f)
        return size.height - norm * size.height
      }

      // Horizontal grid lines
      listOf(20f, 50f, 85f, 120f).forEach { level ->
        val y = yForDb(level)
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.dp.toPx()
        )
      }

      // Configurable alert threshold dashed line
      if (alertEnabled) {
        val thresholdY = yForDb(alertThresholdDb)
        drawLine(
          color = acoustic.hazard.copy(alpha = 0.55f),
          start = Offset(0f, thresholdY),
          end = Offset(size.width, thresholdY),
          strokeWidth = 1.25.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )
      }

      if (history.size < 2) {
        val midY = yForDb(35f)
        drawLine(
          color = labelColor.copy(alpha = 0.2f),
          start = Offset(0f, midY),
          end = Offset(size.width, midY),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round
        )
        return@Canvas
      }

      val maxPoints = SoundFrame.MAX_HISTORY_POINTS.toFloat()
      val stepX = size.width / (maxPoints - 1f)
      val startOffset = (maxPoints - history.size) * stepX

      val linePath = Path()
      val fillPath = Path()

      history.forEachIndexed { idx, value ->
        val x = startOffset + idx * stepX
        val y = yForDb(value)
        if (idx == 0) {
          linePath.moveTo(x, y)
          fillPath.moveTo(x, size.height)
          fillPath.lineTo(x, y)
        } else {
          val prevX = startOffset + (idx - 1) * stepX
          val prevY = yForDb(history[idx - 1])
          val cx = (prevX + x) / 2f
          linePath.cubicTo(cx, prevY, cx, y, x, y)
          fillPath.cubicTo(cx, prevY, cx, y, x, y)
        }
      }

      val lastX = startOffset + (history.size - 1) * stepX
      val lastY = yForDb(history.last())
      fillPath.lineTo(lastX, size.height)
      fillPath.close()

      drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            lineColor.copy(alpha = 0.30f),
            lineColor.copy(alpha = 0.02f)
          )
        )
      )

      drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(
          width = 2.4.dp.toPx(),
          cap = StrokeCap.Round,
          join = StrokeJoin.Round
        )
      )

      // Live anchor point at rightmost tip
      drawCircle(
        color = lineColor.copy(alpha = 0.35f),
        radius = 7.dp.toPx(),
        center = Offset(lastX, lastY)
      )
      drawCircle(
        color = Color.White,
        radius = 3.dp.toPx(),
        center = Offset(lastX, lastY)
      )
    }
  }
}

@Composable
fun LiveSpectrumChart(
  bands: List<Float>,
  modifier: Modifier = Modifier,
  height: Dp = 128.dp
) {
  val acoustic = LocalAcousticColors.current
  val trackColor = acoustic.track
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(height - 18.dp)
    ) {
      val count = bands.size.coerceAtLeast(1)
      val gap = 3.5.dp.toPx()
      val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
      val radius = CornerRadius(barWidth * 0.35f, barWidth * 0.35f)

      for (i in 0 until count) {
        val level = bands[i].coerceIn(0f, 1f)
        val x = i * (barWidth + gap)

        // Subtle background slot bar
        drawRoundRect(
          color = trackColor.copy(alpha = 0.45f),
          topLeft = Offset(x, 0f),
          size = Size(barWidth, size.height),
          cornerRadius = radius
        )

        val barHeight = (level * size.height).coerceAtLeast(if (level > 0.01f) 4.dp.toPx() else 2.dp.toPx())
        val y = size.height - barHeight

        drawRoundRect(
          brush = Brush.verticalGradient(
            colors = listOf(
              if (level > 0.80f) acoustic.hazard else if (level > 0.58f) acoustic.elevated else acoustic.moderate,
              acoustic.quiet
            ),
            startY = y,
            endY = size.height
          ),
          topLeft = Offset(x, y),
          size = Size(barWidth, barHeight),
          cornerRadius = radius
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      listOf("63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k").forEach { freq ->
        Text(
          text = freq,
          style = MaterialTheme.typography.labelSmall,
          color = labelColor.copy(alpha = 0.72f)
        )
      }
    }
  }
}

@Composable
fun SessionSparkChart(
  samples: List<Float>,
  modifier: Modifier = Modifier,
  height: Dp = 56.dp,
  accentColor: Color = LocalAcousticColors.current.quiet
) {
  val gridColor = LocalAcousticColors.current.gridLine
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
  ) {
    drawLine(
      color = gridColor,
      start = Offset(0f, size.height * 0.5f),
      end = Offset(size.width, size.height * 0.5f),
      strokeWidth = 1.dp.toPx()
    )
    if (samples.size < 2) return@Canvas

    val minVal = (samples.minOrNull() ?: 20f).coerceAtMost(35f) - 4f
    val maxVal = (samples.maxOrNull() ?: 90f).coerceAtLeast(minVal + 20f) + 4f
    val range = (maxVal - minVal).coerceAtLeast(10f)
    val stepX = size.width / (samples.size - 1).coerceAtLeast(1)

    val linePath = Path()
    val fillPath = Path()
    samples.forEachIndexed { idx, v ->
      val x = idx * stepX
      val y = size.height - ((v - minVal) / range).coerceIn(0f, 1f) * size.height
      if (idx == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo(size.width, size.height)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
      )
    )
    drawPath(
      path = linePath,
      color = accentColor,
      style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
  }
}

fun formatDuration(elapsedMs: Long): String {
  val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
  val hours = totalSec / 3600L
  val minutes = (totalSec % 3600L) / 60L
  val seconds = totalSec % 60L
  return if (hours > 0) {
    String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%02d:%02d", minutes, seconds)
  }
}
