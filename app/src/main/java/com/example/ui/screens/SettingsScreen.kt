package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.ResponseSpeed
import com.example.audio.WeightingMode
import com.example.data.MeterSettings
import com.example.data.ThemePreference
import com.example.ui.theme.LocalAcousticColors
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun SettingsScreen(
  settings: MeterSettings,
  sessionCount: Int,
  onCalibrationChange: (Float) -> Unit,
  onWeightingChange: (WeightingMode) -> Unit,
  onSpeedChange: (ResponseSpeed) -> Unit,
  onAlertEnabledChange: (Boolean) -> Unit,
  onAlertThresholdChange: (Float) -> Unit,
  onKeepScreenOnChange: (Boolean) -> Unit,
  onThemeChange: (ThemePreference) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier
) {
  val acoustic = LocalAcousticColors.current
  var showClearDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Column {
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = "Calibración acústica, ponderación y comportamiento del instrumento",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      // Calibration Card
      SettingsCard(title = "Calibración del micrófono") {
        val sign = if (settings.calibrationOffsetDb > 0f) "+" else ""
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "$sign${String.format(Locale.US, "%.1f", settings.calibrationOffsetDb)} dB",
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
          )
          TextButton(
            onClick = { onCalibrationChange(0f) },
            enabled = settings.calibrationOffsetDb != 0f,
            modifier = Modifier.testTag("calibration_reset_button")
          ) {
            Text("Restablecer")
          }
        }
        Text(
          text = "Ajusta la compensación si comparas las lecturas con un sonómetro de referencia.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilledTonalIconButton(
            onClick = { onCalibrationChange(settings.calibrationOffsetDb - 0.5f) },
            modifier = Modifier.testTag("calibration_minus_button")
          ) {
            Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.cd_step_down))
          }
          Slider(
            value = settings.calibrationOffsetDb,
            onValueChange = onCalibrationChange,
            valueRange = -20f..20f,
            modifier = Modifier
              .weight(1f)
              .testTag("calibration_slider")
          )
          FilledTonalIconButton(
            onClick = { onCalibrationChange(settings.calibrationOffsetDb + 0.5f) },
            modifier = Modifier.testTag("calibration_plus_button")
          ) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_step_up))
          }
        }
      }

      // Acoustic Processing Card
      SettingsCard(title = "Procesamiento acústico") {
        Text(
          text = "Ponderación de frecuencia",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          WeightingMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
              selected = settings.weightingMode == mode,
              onClick = { onWeightingChange(mode) },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = WeightingMode.entries.size),
              modifier = Modifier.testTag("settings_weighting_${mode.name.lowercase()}")
            ) {
              Text(mode.shortLabel)
            }
          }
        }
        Text(
          text = settings.weightingMode.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Velocidad de respuesta",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ResponseSpeed.entries.forEachIndexed { idx, speed ->
            SegmentedButton(
              selected = settings.responseSpeed == speed,
              onClick = { onSpeedChange(speed) },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = ResponseSpeed.entries.size),
              modifier = Modifier.testTag("settings_speed_${speed.name.lowercase()}")
            ) {
              Text(speed.label)
            }
          }
        }
        Text(
          text = settings.responseSpeed.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      // Alerts Card
      SettingsCard(title = "Alerta de ruido alto") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Aviso háptico y visual",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Vibra levemente al superar el umbral",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = settings.alertEnabled,
            onCheckedChange = onAlertEnabledChange,
            modifier = Modifier.testTag("alert_toggle_switch")
          )
        }

        if (settings.alertEnabled) {
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Umbral de alerta",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "${settings.alertThresholdDb.toInt()} dB",
              fontFamily = MonoFontFamily,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.titleMedium,
              color = acoustic.hazard
            )
          }
          Slider(
            value = settings.alertThresholdDb,
            onValueChange = onAlertThresholdChange,
            valueRange = 65f..115f,
            modifier = Modifier.testTag("alert_threshold_slider")
          )
        }
      }

      // Display & Theme Card
      SettingsCard(title = "Pantalla y apariencia") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Mantener pantalla encendida",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Evita que se bloquee mientras mides",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = settings.keepScreenOn,
            onCheckedChange = onKeepScreenOnChange,
            modifier = Modifier.testTag("keep_screen_on_switch")
          )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Tema",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ThemePreference.entries.forEachIndexed { idx, pref ->
            SegmentedButton(
              selected = settings.themePreference == pref,
              onClick = { onThemeChange(pref) },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemePreference.entries.size),
              modifier = Modifier.testTag("theme_${pref.name.lowercase()}")
            ) {
              Text(pref.label)
            }
          }
        }
      }

      // Local Data Card
      if (sessionCount > 0) {
        SettingsCard(title = "Datos locales") {
          TextButton(
            onClick = { showClearDialog = true },
            colors = ButtonDefaults.textButtonColors(contentColor = acoustic.hazard),
            modifier = Modifier.testTag("clear_history_button")
          ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
            Text("  Vaciar historial ($sessionCount)")
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text("Vaciar historial") },
      text = { Text("Se eliminarán permanentemente los $sessionCount registros guardados en este dispositivo.") },
      confirmButton = {
        Button(
          onClick = {
            showClearDialog = false
            onClearHistory()
          },
          colors = ButtonDefaults.buttonColors(containerColor = acoustic.hazard)
        ) {
          Text("Eliminar todo")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      }
    )
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      content()
    }
  }
}
