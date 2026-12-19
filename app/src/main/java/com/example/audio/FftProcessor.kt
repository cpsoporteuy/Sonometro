package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin in-place radix-2 Cooley-Tukey FFT processor with Hann windowing
 * and logarithmic band aggregation (63 Hz to 16 kHz) for real-time spectrum visualization.
 */
class FftProcessor(
  private val fftSize: Int = 1024,
  private val sampleRate: Int = 44100,
  private val bandCount: Int = SoundFrame.SPECTRUM_BAND_COUNT
) {
  private val real = DoubleArray(fftSize)
  private val imag = DoubleArray(fftSize)
  private val window = DoubleArray(fftSize) { i ->
    0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))
  }
  private val smoothBands = FloatArray(bandCount)
  private val bandEdges = computeBandEdges()

  private fun computeBandEdges(): IntArray {
    val minFreq = 50.0
    val maxFreq = 16500.0
    val edges = IntArray(bandCount + 1)
    val maxBin = fftSize / 2 - 1
    for (i in 0..bandCount) {
      val ratio = i.toDouble() / bandCount.toDouble()
      val freq = minFreq * (maxFreq / minFreq).pow(ratio)
      val bin = (freq * fftSize / sampleRate).toInt().coerceIn(1, maxBin)
      edges[i] = bin
    }
    // Guarantee strictly non-empty bins where possible.
    for (i in 1..bandCount) {
      if (edges[i] <= edges[i - 1]) {
        edges[i] = (edges[i - 1] + 1).coerceAtMost(maxBin)
      }
    }
    return edges
  }

  fun computeSpectrum(samples: DoubleArray, count: Int): List<Float> {
    val n = fftSize
    for (i in 0 until n) {
      val s = if (i < count) samples[i] else 0.0
      real[i] = s * window[i]
      imag[i] = 0.0
    }

    fftInPlace(real, imag)

    val half = n / 2
    val normFactor = n * 0.25
    val result = ArrayList<Float>(bandCount)

    for (b in 0 until bandCount) {
      val start = bandEdges[b].coerceIn(1, half - 1)
      val end = bandEdges[b + 1].coerceIn(start + 1, half)
      var maxMag = 0.0
      for (k in start until end) {
        val re = real[k]
        val im = imag[k]
        val mag = sqrt(re * re + im * im) / normFactor
        if (mag > maxMag) maxMag = mag
      }
      val db = if (maxMag > 1e-7) 20.0 * log10(maxMag) else -90.0
      // Map [-75 dB .. -12 dB] into [0f .. 1f]
      val target = ((db + 75.0) / 63.0).toFloat().coerceIn(0f, 1f)
      val prev = smoothBands[b]
      val smoothed = if (target > prev) {
        prev + (target - prev) * 0.65f
      } else {
        prev + (target - prev) * 0.22f
      }
      smoothBands[b] = smoothed
      result.add(smoothed)
    }
    return result
  }

  fun reset() {
    smoothBands.fill(0f)
  }

  private fun fftInPlace(re: DoubleArray, im: DoubleArray) {
    val n = re.size
    var j = 0
    for (i in 1 until n) {
      var bit = n shr 1
      while (j and bit != 0) {
        j = j xor bit
        bit = bit shr 1
      }
      j = j xor bit
      if (i < j) {
        val tr = re[i]; re[i] = re[j]; re[j] = tr
        val ti = im[i]; im[i] = im[j]; im[j] = ti
      }
    }

    var len = 2
    while (len <= n) {
      val halfLen = len shr 1
      val angle = -2.0 * PI / len
      val wLenRe = cos(angle)
      val wLenIm = sin(angle)
      var i = 0
      while (i < n) {
        var wRe = 1.0
        var wIm = 0.0
        for (k in 0 until halfLen) {
          val uRe = re[i + k]
          val uIm = im[i + k]
          val vRe = re[i + k + halfLen] * wRe - im[i + k + halfLen] * wIm
          val vIm = re[i + k + halfLen] * wIm + im[i + k + halfLen] * wRe
          re[i + k] = uRe + vRe
          im[i + k] = uIm + vIm
          re[i + k + halfLen] = uRe - vRe
          im[i + k + halfLen] = uIm - vIm
          val nextWRe = wRe * wLenRe - wIm * wLenIm
          wIm = wRe * wLenIm + wIm * wLenRe
          wRe = nextWRe
        }
        i += len
      }
      len = len shl 1
    }
  }
}
