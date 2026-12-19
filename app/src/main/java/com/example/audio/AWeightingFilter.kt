package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Lightweight cascaded biquad approximation of the IEC 61672 A-weighting curve at 44.1 kHz.
 * Attenuates sub-bass rumble (<250 Hz) and extreme ultrasonic highs (>10 kHz) while keeping
 * speech/presence sensitivity centered around 1 kHz – 4 kHz near unity gain.
 */
class AWeightingFilter(sampleRate: Double = 44100.0) {
  private val stages: List<Biquad> = listOf(
    Biquad.highPass(sampleRate = sampleRate, freq = 160.0, q = 0.65),
    Biquad.highPass(sampleRate = sampleRate, freq = 420.0, q = 0.55),
    Biquad.peaking(sampleRate = sampleRate, freq = 2600.0, q = 0.8, gainDb = 1.6),
    Biquad.lowPass(sampleRate = sampleRate, freq = 11500.0, q = 0.707)
  )

  // Calibrated compensation factor so a 1 kHz sine wave passes near 0 dB gain.
  private val gainNorm: Double = 1.18

  fun processSample(sample: Double): Double {
    var v = sample
    for (stage in stages) {
      v = stage.process(v)
    }
    return v * gainNorm
  }

  fun reset() {
    stages.forEach { it.reset() }
  }

  private class Biquad(
    private val b0: Double,
    private val b1: Double,
    private val b2: Double,
    private val a1: Double,
    private val a2: Double
  ) {
    private var z1 = 0.0
    private var z2 = 0.0

    fun process(x: Double): Double {
      val y = b0 * x + z1
      z1 = b1 * x - a1 * y + z2
      z2 = b2 * x - a2 * y
      return y
    }

    fun reset() {
      z1 = 0.0
      z2 = 0.0
    }

    companion object {
      fun highPass(sampleRate: Double, freq: Double, q: Double): Biquad {
        val w0 = 2.0 * PI * freq / sampleRate
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        return Biquad(
          b0 = ((1.0 + cosW) / 2.0) / a0,
          b1 = (-(1.0 + cosW)) / a0,
          b2 = ((1.0 + cosW) / 2.0) / a0,
          a1 = (-2.0 * cosW) / a0,
          a2 = (1.0 - alpha) / a0
        )
      }

      fun lowPass(sampleRate: Double, freq: Double, q: Double): Biquad {
        val w0 = 2.0 * PI * freq / sampleRate
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        return Biquad(
          b0 = ((1.0 - cosW) / 2.0) / a0,
          b1 = (1.0 - cosW) / a0,
          b2 = ((1.0 - cosW) / 2.0) / a0,
          a1 = (-2.0 * cosW) / a0,
          a2 = (1.0 - alpha) / a0
        )
      }

      fun peaking(sampleRate: Double, freq: Double, q: Double, gainDb: Double): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha / a
        return Biquad(
          b0 = (1.0 + alpha * a) / a0,
          b1 = (-2.0 * cosW) / a0,
          b2 = (1.0 - alpha * a) / a0,
          a1 = (-2.0 * cosW) / a0,
          a2 = (1.0 - alpha / a) / a0
        )
      }
    }
  }
}
