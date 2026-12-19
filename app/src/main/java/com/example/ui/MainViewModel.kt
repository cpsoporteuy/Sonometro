package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ResponseSpeed
import com.example.audio.SoundFrame
import com.example.audio.SoundMeterEngine
import com.example.audio.WeightingMode
import com.example.data.AppDatabase
import com.example.data.MeasurementRepository
import com.example.data.MeasurementSession
import com.example.data.MeterPreferences
import com.example.data.MeterSettings
import com.example.data.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String, val label: String) {
  METER("meter", "Medidor"),
  HISTORY("history", "Historial"),
  REFERENCE("reference", "Referencia"),
  SETTINGS("settings", "Ajustes")
}

enum class ChartMode {
  TIMELINE,
  SPECTRUM
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val engine = SoundMeterEngine()
  private val preferences = MeterPreferences(application)
  private val repository = MeasurementRepository(AppDatabase.getInstance(application).measurementDao())

  val soundFrame: StateFlow<SoundFrame> = engine.state

  val settings: StateFlow<MeterSettings> = preferences.settings.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = MeterSettings()
  )

  val sessions: StateFlow<List<MeasurementSession>> = repository.sessions.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList()
  )

  private val _currentTab = MutableStateFlow(AppTab.METER)
  val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

  private val _chartMode = MutableStateFlow(ChartMode.TIMELINE)
  val chartMode: StateFlow<ChartMode> = _chartMode.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private var lastDeletedSession: MeasurementSession? = null
  private var lastAlertVibrationMs: Long = 0L

  init {
    viewModelScope.launch {
      settings.collectLatest { cfg ->
        engine.updateConfig(
          weighting = cfg.weightingMode,
          speed = cfg.responseSpeed,
          calibrationOffset = cfg.calibrationOffsetDb,
          alertThreshold = cfg.alertThresholdDb,
          alertOn = cfg.alertEnabled
        )
      }
    }

    viewModelScope.launch {
      soundFrame.collectLatest { frame ->
        if (frame.alertActive && frame.isRecording && !frame.isPaused) {
          val now = System.currentTimeMillis()
          if (now - lastAlertVibrationMs >= 2500L) {
            lastAlertVibrationMs = now
            triggerAlertHaptic()
          }
        }
      }
    }
  }

  fun selectTab(tab: AppTab) {
    _currentTab.value = tab
  }

  fun selectChartMode(mode: ChartMode) {
    _chartMode.value = mode
  }

  fun startOrResume() {
    val frame = soundFrame.value
    if (frame.isRecording && !frame.isPaused) {
      engine.pause()
    } else if (frame.isPaused) {
      engine.resume()
    } else {
      engine.start()
    }
  }

  fun startMeasuringIfIdle() {
    val frame = soundFrame.value
    if (!frame.isRecording) {
      engine.start()
    } else if (frame.isPaused) {
      engine.resume()
    }
  }

  fun pauseMeasuring() {
    if (soundFrame.value.isRecording && !soundFrame.value.isPaused) {
      engine.pause()
    }
  }

  fun resetStats() {
    engine.resetStats()
  }

  fun toggleWeighting() {
    val next = if (settings.value.weightingMode == WeightingMode.A) WeightingMode.Z else WeightingMode.A
    setWeighting(next)
  }

  fun setWeighting(mode: WeightingMode) {
    viewModelScope.launch { preferences.setWeightingMode(mode) }
  }

  fun toggleSpeed() {
    val next = if (settings.value.responseSpeed == ResponseSpeed.FAST) ResponseSpeed.SLOW else ResponseSpeed.FAST
    setResponseSpeed(next)
  }

  fun setResponseSpeed(speed: ResponseSpeed) {
    viewModelScope.launch { preferences.setResponseSpeed(speed) }
  }

  fun setCalibrationOffset(offsetDb: Float) {
    val rounded = (Math.round(offsetDb * 2f) / 2f).coerceIn(-20f, 20f)
    viewModelScope.launch { preferences.setCalibrationOffset(rounded) }
  }

  fun setAlertEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setAlertEnabled(enabled) }
  }

  fun setAlertThreshold(thresholdDb: Float) {
    val rounded = (Math.round(thresholdDb)).toFloat().coerceIn(65f, 115f)
    viewModelScope.launch { preferences.setAlertThreshold(rounded) }
  }

  fun setKeepScreenOn(enabled: Boolean) {
    viewModelScope.launch { preferences.setKeepScreenOn(enabled) }
  }

  fun setThemePreference(theme: ThemePreference) {
    viewModelScope.launch { preferences.setThemePreference(theme) }
  }

  fun saveCurrentMeasurement(rawLabel: String, rawNote: String) {
    val frame = soundFrame.value
    if (!frame.hasData) return
    val cfg = settings.value
    val label = rawLabel.trim().ifBlank { "Medición ${cfg.weightingMode.shortLabel}" }
    val session = MeasurementSession(
      label = label,
      note = rawNote.trim(),
      timestampMs = System.currentTimeMillis(),
      durationMs = frame.elapsedMs,
      minDb = frame.minDb,
      avgDb = frame.avgDb,
      maxDb = frame.maxDb,
      peakDb = frame.peakHoldDb,
      weighting = cfg.weightingMode.shortLabel,
      calibrationOffsetDb = cfg.calibrationOffsetDb,
      samplesCsv = MeasurementSession.encodeSamples(frame.waveformHistory)
    )
    viewModelScope.launch {
      repository.saveSession(session)
      _snackbarMessage.value = "Medición guardada en el historial"
    }
  }

  fun deleteSession(session: MeasurementSession) {
    lastDeletedSession = session
    viewModelScope.launch {
      repository.deleteSession(session)
    }
  }

  fun undoDelete(): Boolean {
    val session = lastDeletedSession ?: return false
    lastDeletedSession = null
    viewModelScope.launch {
      repository.restoreSession(session)
    }
    return true
  }

  fun clearAllSessions() {
    viewModelScope.launch {
      repository.clearAll()
      _snackbarMessage.value = "Historial vaciado"
    }
  }

  fun clearSnackbarMessage() {
    _snackbarMessage.value = null
  }

  private fun triggerAlertHaptic() {
    try {
      val app = getApplication<Application>()
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
      if (vibrator?.hasVibrator() == true) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          @Suppress("DEPRECATION")
          vibrator.vibrate(90L)
        }
      }
    } catch (_: Throwable) {
      // Ignore vibrator errors on devices without hardware vibrator
    }
  }

  override fun onCleared() {
    super.onCleared()
    engine.stop()
  }
}
