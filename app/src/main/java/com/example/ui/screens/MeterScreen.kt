package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AcousticReference
import com.example.audio.SoundFrame
import com.example.data.MeterSettings
import com.example.ui.ChartMode
import com.example.ui.components.DecibelGauge
import com.example.ui.components.LiveSpectrumChart
import com.example.ui.components.LiveTimelineChart
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalAcousticColors
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun MeterScreen(
  frame: SoundFrame,
  settings: MeterSettings,
  chartMode: ChartMode,
  hasMicPermission: Boolean,
  permissionPermanentlyDenied: Boolean,
  onRequestPermission: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onToggleStartPause: () -> Unit,
  onReset: () -> Unit,
  onSaveSession: (String, String) -> Unit,
  onToggleWeighting: () -> Unit,
  onToggleSpeed: () -> Unit,
  onSelectChartMode: (ChartMode) -> Unit,
  onOpenCalibration: () -> Unit,
  modifier: Modifier = Modifier
) {
  val acoustic = LocalAcousticColors.current
  var showSaveDialog by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Studio Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
          val offsetLabel = if (settings.calibrationOffsetDb == 0f) {
            "Sin compensación"
          } else {
            val sign = if (settings.calibrationOffsetDb > 0f) "+" else ""
            "Calibrado $sign${String.format(Locale.US, "%.1f", settings.calibrationOffsetDb)} dB"
          }
          Text(
            text = "${settings.weightingMode.shortLabel} · ${settings.responseSpeed.label} · $offsetLabel",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(
          onClick = onOpenCalibration,
          modifier = Modifier.testTag("calibration_shortcut_button")
        ) {
          Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = stringResource(R.string.cd_calibration_shortcut),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Quick DSP Parameter Chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ParameterChip(
          label = "Ponderación",
          value = settings.weightingMode.shortLabel,
          onClick = onToggleWeighting,
          modifier = Modifier
            .weight(1f)
            .testTag("weighting_toggle_chip")
        )
        ParameterChip(
          label = "Respuesta",
          value = "${settings.responseSpeed.label} (${settings.responseSpeed.timeConstantMs.toInt()} ms)",
          onClick = onToggleSpeed,
          modifier = Modifier
            .weight(1f)
            .testTag("speed_toggle_chip")
        )
      }

      // Error or Permission Banner
      AnimatedVisibility(visible = !hasMicPermission) {
        PermissionCard(
          permanentlyDenied = permissionPermanentlyDenied,
          onRequestPermission = onRequestPermission,
          onOpenSettings = onOpenAppSettings,
          modifier = Modifier.padding(top = 12.dp)
        )
      }

      AnimatedVisibility(visible = hasMicPermission && frame.errorMessage != null) {
        Surface(
          color = acoustic.hazard.copy(alpha = 0.14f),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, acoustic.hazard.copy(alpha = 0.4f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = acoustic.hazard
            )
            Text(
              text = frame.errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }

      // Threshold alert indicator
      AnimatedVisibility(visible = frame.alertActive && frame.isRecording && !frame.isPaused) {
        Surface(
          color = acoustic.hazard.copy(alpha = 0.16f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = acoustic.hazard,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = stringResource(R.string.alert_triggered, settings.alertThresholdDb.toInt()),
              style = MaterialTheme.typography.labelLarge,
              color = acoustic.hazard
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Primary Hero Precision Gauge
      DecibelGauge(
        currentDb = frame.currentDb,
        peakHoldDb = frame.peakHoldDb,
        hasData = frame.hasData,
        isRecording = frame.isRecording,
        isPaused = frame.isPaused,
        alertActive = frame.alertActive,
        weightingMode = settings.weightingMode,
        elapsedText = formatDuration(frame.elapsedMs),
        modifier = Modifier.testTag("decibel_gauge")
      )

      // Exposure hint line under gauge
      val classification = AcousticReference.classify(frame.currentDb)
      Text(
        text = if (frame.hasData) {
          "${classification.detail} · ${classification.safeExposure}"
        } else {
          stringResource(R.string.meter_disclaimer)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp)
      )

      Spacer(modifier = Modifier.height(14.dp))

      // MÍN / PROM / MÁX / PICO telemetry strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        StatTile(
          label = stringResource(R.string.stat_min),
          value = if (frame.hasData) String.format(Locale.US, "%.1f", frame.minDb) else "--",
          accent = acoustic.quiet,
          modifier = Modifier.weight(1f)
        )
        StatTile(
          label = stringResource(R.string.stat_avg),
          value = if (frame.hasData) String.format(Locale.US, "%.1f", frame.avgDb) else "--",
          accent = acoustic.moderate,
          modifier = Modifier.weight(1f)
        )
        StatTile(
          label = stringResource(R.string.stat_max),
          value = if (frame.hasData) String.format(Locale.US, "%.1f", frame.maxDb) else "--",
          accent = acoustic.elevated,
          modifier = Modifier.weight(1f)
        )
        StatTile(
          label = stringResource(R.string.stat_peak),
          value = if (frame.hasData) String.format(Locale.US, "%.1f", frame.peakHoldDb) else "--",
          accent = acoustic.hazard,
          modifier = Modifier.weight(1f)
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Live Chart / Spectrum FFT Card
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = if (chartMode == ChartMode.TIMELINE) {
                "Evolución (dB)"
              } else {
                "Analizador de espectro (Hz)"
              },
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface
            )

            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              ChartModeButton(
                selected = chartMode == ChartMode.TIMELINE,
                icon = Icons.Outlined.ShowChart,
                contentDescription = stringResource(R.string.chart_mode_timeline),
                onClick = { onSelectChartMode(ChartMode.TIMELINE) },
                modifier = Modifier.testTag("chart_mode_timeline")
              )
              ChartModeButton(
                selected = chartMode == ChartMode.SPECTRUM,
                icon = Icons.Outlined.GraphicEq,
                contentDescription = stringResource(R.string.chart_mode_spectrum),
                onClick = { onSelectChartMode(ChartMode.SPECTRUM) },
                modifier = Modifier.testTag("chart_mode_spectrum")
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          AnimatedContent(
            targetState = chartMode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "chart_mode_anim"
          ) { mode ->
            when (mode) {
              ChartMode.TIMELINE -> LiveTimelineChart(
                history = frame.waveformHistory,
                alertThresholdDb = settings.alertThresholdDb,
                alertEnabled = settings.alertEnabled
              )
              ChartMode.SPECTRUM -> LiveSpectrumChart(
                bands = frame.spectrumBands
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Primary Instrument Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        FilledTonalIconButton(
          onClick = onReset,
          enabled = frame.hasData,
          modifier = Modifier
            .size(56.dp)
            .testTag("reset_button")
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = stringResource(R.string.action_reset)
          )
        }

        val isActive = frame.isRecording && !frame.isPaused
        Button(
          onClick = {
            if (!hasMicPermission) {
              onRequestPermission()
            } else {
              onToggleStartPause()
            }
          },
          shape = RoundedCornerShape(18.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) acoustic.elevated else MaterialTheme.colorScheme.primary,
            contentColor = if (isActive) Color(0xFF1A1200) else MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .testTag("start_pause_button")
        ) {
          Icon(
            imageVector = if (isActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = when {
              !hasMicPermission -> stringResource(R.string.action_grant_mic)
              isActive -> stringResource(R.string.action_pause)
              frame.isPaused -> stringResource(R.string.action_resume)
              else -> stringResource(R.string.action_start)
            },
            style = MaterialTheme.typography.titleMedium
          )
        }

        FilledTonalIconButton(
          onClick = { showSaveDialog = true },
          enabled = frame.hasData,
          modifier = Modifier
            .size(56.dp)
            .testTag("save_session_button")
        ) {
          Icon(
            imageVector = Icons.Outlined.BookmarkAdd,
            contentDescription = stringResource(R.string.action_save)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }

  if (showSaveDialog) {
    SaveMeasurementDialog(
      defaultAvg = frame.avgDb,
      weightingLabel = settings.weightingMode.shortLabel,
      onDismiss = { showSaveDialog = false },
      onConfirm = { label, note ->
        showSaveDialog = false
        onSaveSession(label, note)
      }
    )
  }
}

@Composable
private fun ParameterChip(
  label: String,
  value: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.height(54.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.Center
    ) {
      Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(accent)
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Text(
        text = value,
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun ChartModeButton(
  selected: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(9.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
    modifier = modifier
  ) {
    Box(
      modifier = Modifier.size(width = 48.dp, height = 48.dp),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (selected) {
          MaterialTheme.colorScheme.onPrimaryContainer
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

@Composable
private fun PermissionCard(
  permanentlyDenied: Boolean,
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Mic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
        Text(
          text = stringResource(R.string.permission_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
      Text(
        text = stringResource(
          if (permanentlyDenied) R.string.permission_denied_body else R.string.permission_body
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      FilledTonalButton(
        onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
        modifier = Modifier
          .align(Alignment.End)
          .testTag("permission_action_button")
      ) {
        Icon(
          imageVector = if (permanentlyDenied) Icons.Outlined.Settings else Icons.Outlined.Mic,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(
            if (permanentlyDenied) R.string.action_open_settings else R.string.action_grant_mic
          )
        )
      }
    }
  }
}

@Composable
private fun SaveMeasurementDialog(
  defaultAvg: Float,
  weightingLabel: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit
) {
  var label by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.save_dialog_title),
        style = MaterialTheme.typography.headlineSmall
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Promedio actual: ${String.format(Locale.US, "%.1f", defaultAvg)} $weightingLabel",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text(stringResource(R.string.save_dialog_name_label)) },
          placeholder = { Text(stringResource(R.string.save_dialog_name_hint)) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("save_label_input")
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(stringResource(R.string.save_dialog_note_label)) },
          placeholder = { Text(stringResource(R.string.save_dialog_note_hint)) },
          maxLines = 3,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("save_note_input")
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(label, note) },
        modifier = Modifier.testTag("confirm_save_button")
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    }
  )
}
