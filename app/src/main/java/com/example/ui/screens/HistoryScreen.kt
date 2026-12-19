package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AcousticReference
import com.example.data.MeasurementSession
import com.example.ui.components.SessionSparkChart
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalAcousticColors
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  sessions: List<MeasurementSession>,
  onDeleteSession: (MeasurementSession) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val acoustic = LocalAcousticColors.current
  var selectedSession by remember { mutableStateOf<MeasurementSession?>(null) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .padding(horizontal = 16.dp)
    ) {
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.history_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = if (sessions.isEmpty()) {
          "Almacenadas únicamente en este dispositivo"
        } else {
          "${sessions.size} ${if (sessions.size == 1) "registro guardado" else "registros guardados"} en el dispositivo"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Spacer(modifier = Modifier.height(14.dp))

      if (sessions.isEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Box(
            modifier = Modifier
              .size(72.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(34.dp)
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.history_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          items(items = sessions, key = { it.id }) { session ->
            val accent = acoustic.colorFor(session.tier)
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { selectedSession = session }
                .testTag("history_item_${session.id}")
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = session.label,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "${formatTimestamp(session.timestampMs)} · ${formatDuration(session.durationMs)} · ${session.weighting}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Text(
                      text = "${String.format(Locale.US, "%.1f", session.avgDb)} dB",
                      fontFamily = MonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      style = MaterialTheme.typography.labelLarge,
                      color = accent,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                  }
                }

                if (session.samples.size >= 2) {
                  Spacer(modifier = Modifier.height(10.dp))
                  SessionSparkChart(
                    samples = session.samples,
                    height = 44.dp,
                    accentColor = accent
                  )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MiniStat("MÍN", session.minDb)
                    MiniStat("MÁX", session.maxDb)
                    MiniStat("PICO", session.peakDb)
                  }
                  Row {
                    IconButton(
                      onClick = { shareSessionReport(context, session) },
                      modifier = Modifier.testTag("share_session_${session.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.cd_share_session),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                    IconButton(
                      onClick = { onDeleteSession(session) },
                      modifier = Modifier.testTag("delete_session_${session.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_session),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  selectedSession?.let { session ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = acoustic.colorFor(session.tier)
    val classification = AcousticReference.classify(session.avgDb)

    ModalBottomSheet(
      onDismissRequest = { selectedSession = null },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = session.label,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "${formatTimestamp(session.timestampMs)} · ${formatDuration(session.durationMs)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          IconButton(onClick = { selectedSession = null }) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close_sheet)
            )
          }
        }

        Surface(
          color = accent.copy(alpha = 0.14f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "${String.format(Locale.US, "%.1f", session.avgDb)} ${session.weighting} · ${classification.title}",
              fontFamily = MonoFontFamily,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.titleMedium,
              color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${classification.detail} · ${classification.safeExposure}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }

        if (session.samples.size >= 2) {
          SessionSparkChart(
            samples = session.samples,
            height = 92.dp,
            accentColor = accent
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          DetailMetric("MÍN", session.minDb, session.weighting)
          DetailMetric("PROM", session.avgDb, session.weighting)
          DetailMetric("MÁX", session.maxDb, session.weighting)
          DetailMetric("PICO", session.peakDb, session.weighting)
        }

        if (session.note.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = session.note,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(12.dp)
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = {
              selectedSession = null
              onDeleteSession(session)
            },
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_delete))
          }
          Button(
            onClick = { shareSessionReport(context, session) },
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_share))
          }
        }
      }
    }
  }
}

@Composable
private fun MiniStat(label: String, value: Float) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = String.format(Locale.US, "%.1f", value),
      fontFamily = MonoFontFamily,
      fontWeight = FontWeight.SemiBold,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun DetailMetric(label: String, value: Float, unit: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = String.format(Locale.US, "%.1f", value),
      fontFamily = MonoFontFamily,
      fontWeight = FontWeight.Bold,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface
    )
    Text(
      text = unit,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

private fun formatTimestamp(ms: Long): String {
  val fmt = SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es"))
  return fmt.format(Date(ms))
}

private fun shareSessionReport(context: Context, session: MeasurementSession) {
  val text = buildString {
    appendLine("Reporte Sonómetro — ${session.label}")
    appendLine("Fecha: ${formatTimestamp(session.timestampMs)}")
    appendLine("Duración: ${formatDuration(session.durationMs)}")
    appendLine("Ponderación: ${session.weighting}")
    appendLine("Promedio (Leq): ${String.format(Locale.US, "%.1f", session.avgDb)} dB")
    appendLine("Mínimo: ${String.format(Locale.US, "%.1f", session.minDb)} dB")
    appendLine("Máximo: ${String.format(Locale.US, "%.1f", session.maxDb)} dB")
    appendLine("Pico: ${String.format(Locale.US, "%.1f", session.peakDb)} dB")
    if (session.calibrationOffsetDb != 0f) {
      val sign = if (session.calibrationOffsetDb > 0f) "+" else ""
      appendLine("Calibración: $sign${String.format(Locale.US, "%.1f", session.calibrationOffsetDb)} dB")
    }
    if (session.note.isNotBlank()) {
      appendLine("Nota: ${session.note}")
    }
  }
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, "Medición Sonómetro: ${session.label}")
    putExtra(Intent.EXTRA_TEXT, text)
  }
  context.startActivity(Intent.createChooser(intent, "Compartir medición"))
}
