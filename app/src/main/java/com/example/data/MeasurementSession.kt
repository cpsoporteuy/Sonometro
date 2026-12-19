package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.audio.NoiseTier
import java.util.Locale

@Entity(tableName = "measurement_sessions")
data class MeasurementSession(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val label: String,
  val note: String = "",
  val timestampMs: Long = System.currentTimeMillis(),
  val durationMs: Long,
  val minDb: Float,
  val avgDb: Float,
  val maxDb: Float,
  val peakDb: Float,
  val weighting: String,
  val calibrationOffsetDb: Float,
  val samplesCsv: String = ""
) {
  val samples: List<Float>
    get() = if (samplesCsv.isBlank()) {
      emptyList()
    } else {
      samplesCsv.split(",").mapNotNull { it.toFloatOrNull() }
    }

  val tier: NoiseTier
    get() = when {
      avgDb < 55f -> NoiseTier.QUIET
      avgDb < 70f -> NoiseTier.MODERATE
      avgDb < 85f -> NoiseTier.ELEVATED
      avgDb < 100f -> NoiseTier.LOUD
      else -> NoiseTier.HAZARD
    }

  companion object {
    fun encodeSamples(samples: List<Float>): String {
      if (samples.isEmpty()) return ""
      val capped = if (samples.size <= 72) samples else samples.takeLast(72)
      return capped.joinToString(",") { String.format(Locale.US, "%.1f", it) }
    }
  }
}
