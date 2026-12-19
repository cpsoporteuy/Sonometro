package com.example.audio

enum class WeightingMode(val shortLabel: String, val unit: String, val description: String) {
  A("dB(A)", "dB(A)", "Curva adaptada al oído humano (recomendada para ruido ambiental)"),
  Z("dB(Z)", "dB(Z)", "Respuesta plana sin ponderar (ideal para graves y acústica)")
}

enum class ResponseSpeed(val label: String, val timeConstantMs: Double, val description: String) {
  FAST("Rápida", 125.0, "125 ms — detecta picos y variaciones súbitas"),
  SLOW("Lenta", 1000.0, "1000 ms — lectura estable para ruido continuo")
}

enum class NoiseTier {
  QUIET,
  MODERATE,
  ELEVATED,
  LOUD,
  HAZARD
}

data class NoiseClassification(
  val title: String,
  val detail: String,
  val safeExposure: String,
  val tier: NoiseTier
)

data class ReferenceItem(
  val db: Int,
  val rangeLabel: String,
  val title: String,
  val example: String,
  val guidance: String,
  val tier: NoiseTier
)

data class SoundFrame(
  val currentDb: Float = 0f,
  val instantDb: Float = 0f,
  val minDb: Float = 0f,
  val avgDb: Float = 0f,
  val maxDb: Float = 0f,
  val peakHoldDb: Float = 0f,
  val spectrumBands: List<Float> = List(SPECTRUM_BAND_COUNT) { 0f },
  val waveformHistory: List<Float> = emptyList(),
  val elapsedMs: Long = 0L,
  val sampleCount: Int = 0,
  val isRecording: Boolean = false,
  val isPaused: Boolean = false,
  val alertActive: Boolean = false,
  val errorMessage: String? = null
) {
  val hasData: Boolean get() = sampleCount > 0

  companion object {
    const val SPECTRUM_BAND_COUNT = 24
    const val MAX_HISTORY_POINTS = 72
  }
}

object AcousticReference {
  val scaleItems: List<ReferenceItem> = listOf(
    ReferenceItem(
      db = 20,
      rangeLabel = "10 – 30 dB",
      title = "Silencio absoluto",
      example = "Hojas movidas por el viento, susurro suave",
      guidance = "Ideal para descanso profundo",
      tier = NoiseTier.QUIET
    ),
    ReferenceItem(
      db = 35,
      rangeLabel = "30 – 45 dB",
      title = "Biblioteca o dormitorio",
      example = "Habitación silenciosa de noche",
      guidance = "Límite OMS recomendado para dormir",
      tier = NoiseTier.QUIET
    ),
    ReferenceItem(
      db = 50,
      rangeLabel = "45 – 55 dB",
      title = "Ambiente tranquilo",
      example = "Oficina calmada, lluvia ligera",
      guidance = "Confortable para concentrarse",
      tier = NoiseTier.QUIET
    ),
    ReferenceItem(
      db = 65,
      rangeLabel = "55 – 70 dB",
      title = "Conversación normal",
      example = "Restaurante moderado, TV a volumen medio",
      guidance = "Seguro sin límite de exposición",
      tier = NoiseTier.MODERATE
    ),
    ReferenceItem(
      db = 75,
      rangeLabel = "70 – 85 dB",
      title = "Tráfico o electrodomésticos",
      example = "Avenida concurrida, aspiradora, oficina ruidosa",
      guidance = "Puede causar fatiga en periodos largos",
      tier = NoiseTier.ELEVATED
    ),
    ReferenceItem(
      db = 88,
      rangeLabel = "85 – 95 dB",
      title = "Riesgo auditivo",
      example = "Tráfico pesado, secador de pelo, licuadora",
      guidance = "Máximo 8 h a 85 dB · 2 h a 91 dB (NIOSH)",
      tier = NoiseTier.LOUD
    ),
    ReferenceItem(
      db = 100,
      rangeLabel = "95 – 105 dB",
      title = "Muy alto",
      example = "Moto, herramientas eléctricas, club nocturno",
      guidance = "Usa protección · Máx. ~15 min a 100 dB",
      tier = NoiseTier.HAZARD
    ),
    ReferenceItem(
      db = 115,
      rangeLabel = "105 – 125+ dB",
      title = "Nivel peligroso",
      example = "Concierto en primera fila, sirena cercana, avión",
      guidance = "Daño auditivo posible en segundos",
      tier = NoiseTier.HAZARD
    )
  )

  fun classify(db: Float): NoiseClassification {
    return when {
      db < 35f -> NoiseClassification(
        title = "Muy silencioso",
        detail = "Comparable a un susurro o dormitorio de noche",
        safeExposure = "Sin riesgo",
        tier = NoiseTier.QUIET
      )
      db < 55f -> NoiseClassification(
        title = "Ambiente tranquilo",
        detail = "Ideal para estudiar, leer o descansar",
        safeExposure = "Sin límite seguro",
        tier = NoiseTier.QUIET
      )
      db < 70f -> NoiseClassification(
        title = "Nivel moderado",
        detail = "Similar a una conversación o cafetería calma",
        safeExposure = "Exposición segura",
        tier = NoiseTier.MODERATE
      )
      db < 85f -> NoiseClassification(
        title = "Ruido elevado",
        detail = "Tráfico urbano o electrodomésticos en uso",
        safeExposure = "Conviene descansar el oído",
        tier = NoiseTier.ELEVATED
      )
      db < 100f -> NoiseClassification(
        title = "Alto · Precaución",
        detail = "Riesgo de fatiga y daño con exposición continua",
        safeExposure = safeExposureLabel(db),
        tier = NoiseTier.LOUD
      )
      else -> NoiseClassification(
        title = "Peligroso",
        detail = "Se recomienda protección auditiva inmediata",
        safeExposure = safeExposureLabel(db),
        tier = NoiseTier.HAZARD
      )
    }
  }

  /**
   * NIOSH 3 dB exchange rate recommendation starting from 8 hours at 85 dB.
   */
  private fun safeExposureLabel(db: Float): String {
    if (db < 85f) return "Sin límite seguro"
    val hours = 8.0 * Math.pow(0.5, (db - 85.0) / 3.0)
    return when {
      hours >= 1.0 -> "Máx. ~${String.format("%.1f", hours)} h"
      hours * 60.0 >= 1.0 -> "Máx. ~${(hours * 60.0).toInt()} min"
      else -> "Máx. ~${(hours * 3600.0).toInt().coerceAtLeast(1)} s"
    }
  }
}

val SPECTRUM_BAND_LABELS = listOf(
  "63", "", "", "125", "", "", "250", "", "", "500", "", "",
  "1k", "", "", "2k", "", "", "4k", "", "", "8k", "", "16k"
)
