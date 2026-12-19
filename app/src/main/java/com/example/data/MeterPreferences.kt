package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.ResponseSpeed
import com.example.audio.WeightingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.meterDataStore: DataStore<Preferences> by preferencesDataStore(name = "meter_prefs")

enum class ThemePreference(val label: String) {
  DARK("Oscuro"),
  LIGHT("Claro"),
  SYSTEM("Sistema")
}

data class MeterSettings(
  val calibrationOffsetDb: Float = 0f,
  val weightingMode: WeightingMode = WeightingMode.A,
  val responseSpeed: ResponseSpeed = ResponseSpeed.FAST,
  val alertEnabled: Boolean = true,
  val alertThresholdDb: Float = 85f,
  val keepScreenOn: Boolean = true,
  val themePreference: ThemePreference = ThemePreference.DARK
)

class MeterPreferences(private val context: Context) {
  private object Keys {
    val CALIBRATION_OFFSET = floatPreferencesKey("calibration_offset_db")
    val WEIGHTING_MODE = stringPreferencesKey("weighting_mode")
    val RESPONSE_SPEED = stringPreferencesKey("response_speed")
    val ALERT_ENABLED = booleanPreferencesKey("alert_enabled")
    val ALERT_THRESHOLD = floatPreferencesKey("alert_threshold_db")
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val THEME_PREF = stringPreferencesKey("theme_pref")
  }

  val settings: Flow<MeterSettings> = context.meterDataStore.data.map { prefs ->
    MeterSettings(
      calibrationOffsetDb = (prefs[Keys.CALIBRATION_OFFSET] ?: 0f).coerceIn(-20f, 20f),
      weightingMode = prefs[Keys.WEIGHTING_MODE]
        ?.let { runCatching { WeightingMode.valueOf(it) }.getOrNull() }
        ?: WeightingMode.A,
      responseSpeed = prefs[Keys.RESPONSE_SPEED]
        ?.let { runCatching { ResponseSpeed.valueOf(it) }.getOrNull() }
        ?: ResponseSpeed.FAST,
      alertEnabled = prefs[Keys.ALERT_ENABLED] ?: true,
      alertThresholdDb = (prefs[Keys.ALERT_THRESHOLD] ?: 85f).coerceIn(65f, 115f),
      keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
      themePreference = prefs[Keys.THEME_PREF]
        ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
        ?: ThemePreference.DARK
    )
  }

  suspend fun setCalibrationOffset(offsetDb: Float) {
    context.meterDataStore.edit { it[Keys.CALIBRATION_OFFSET] = offsetDb.coerceIn(-20f, 20f) }
  }

  suspend fun setWeightingMode(mode: WeightingMode) {
    context.meterDataStore.edit { it[Keys.WEIGHTING_MODE] = mode.name }
  }

  suspend fun setResponseSpeed(speed: ResponseSpeed) {
    context.meterDataStore.edit { it[Keys.RESPONSE_SPEED] = speed.name }
  }

  suspend fun setAlertEnabled(enabled: Boolean) {
    context.meterDataStore.edit { it[Keys.ALERT_ENABLED] = enabled }
  }

  suspend fun setAlertThreshold(thresholdDb: Float) {
    context.meterDataStore.edit { it[Keys.ALERT_THRESHOLD] = thresholdDb.coerceIn(65f, 115f) }
  }

  suspend fun setKeepScreenOn(enabled: Boolean) {
    context.meterDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
  }

  suspend fun setThemePreference(theme: ThemePreference) {
    context.meterDataStore.edit { it[Keys.THEME_PREF] = theme.name }
  }
}
