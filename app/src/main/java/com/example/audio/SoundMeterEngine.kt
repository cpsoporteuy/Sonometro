package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Hardware microphone DSP engine built on Android's native [AudioRecord].
 * Captures 16-bit PCM frames at 44.1 kHz entirely on-device without storing audio.
 */
class SoundMeterEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var captureJob: Job? = null

  private val _state = MutableStateFlow(SoundFrame())
  val state: StateFlow<SoundFrame> = _state.asStateFlow()

  @Volatile private var weightingMode: WeightingMode = WeightingMode.A
  @Volatile private var responseSpeed: ResponseSpeed = ResponseSpeed.FAST
  @Volatile private var calibrationOffsetDb: Float = 0f
  @Volatile private var alertThresholdDb: Float = 85f
  @Volatile private var alertEnabled: Boolean = true
  @Volatile private var paused: Boolean = false

  private val aFilter = AWeightingFilter(SAMPLE_RATE.toDouble())
  private val fftProcessor = FftProcessor(fftSize = FFT_SIZE, sampleRate = SAMPLE_RATE)

  private var sessionMinDb = Float.MAX_VALUE
  private var sessionMaxDb = 0f
  private var peakHoldDb = 0f
  private var peakHoldTimestampMs = 0L
  private var energySum = 0.0
  private var sampleCount = 0
  private var smoothedDb = 0f
  private var hasFirstSample = false
  private var accumulatedElapsedMs = 0L
  private var historyBuffer = ArrayDeque<Float>(SoundFrame.MAX_HISTORY_POINTS)

  fun updateConfig(
    weighting: WeightingMode,
    speed: ResponseSpeed,
    calibrationOffset: Float,
    alertThreshold: Float,
    alertOn: Boolean
  ) {
    weightingMode = weighting
    responseSpeed = speed
    calibrationOffsetDb = calibrationOffset
    alertThresholdDb = alertThreshold
    alertEnabled = alertOn
  }

  @SuppressLint("MissingPermission")
  fun start() {
    if (captureJob?.isActive == true) {
      paused = false
      _state.value = _state.value.copy(isRecording = true, isPaused = false, errorMessage = null)
      return
    }

    paused = false
    resetInternalStats()

    captureJob = scope.launch {
      val minBufferSize = AudioRecord.getMinBufferSize(
        SAMPLE_RATE,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
      )
      if (minBufferSize <= 0) {
        _state.value = SoundFrame(
          isRecording = false,
          errorMessage = "No se pudo inicializar el formato de audio en este dispositivo."
        )
        return@launch
      }

      val readChunkSize = maxOf(minBufferSize / 2, FFT_SIZE)
      val bufferBytes = maxOf(minBufferSize * 2, readChunkSize * 4)
      var audioRecord: AudioRecord? = null

      try {
        audioRecord = AudioRecord(
          MediaRecorder.AudioSource.MIC,
          SAMPLE_RATE,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          bufferBytes
        )

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
          _state.value = SoundFrame(
            isRecording = false,
            errorMessage = "El micrófono no está disponible o está siendo usado por otra app."
          )
          return@launch
        }

        audioRecord.startRecording()
        val pcmBuffer = ShortArray(readChunkSize)
        val normalizedSamples = DoubleArray(FFT_SIZE)
        var lastTickMs = System.currentTimeMillis()
        var lastHistoryEmitMs = 0L

        _state.value = _state.value.copy(
          isRecording = true,
          isPaused = false,
          errorMessage = null
        )

        while (isActive) {
          val readCount = audioRecord.read(pcmBuffer, 0, readChunkSize)
          val nowMs = System.currentTimeMillis()
          val dtMs = (nowMs - lastTickMs).coerceIn(1L, 500L)
          lastTickMs = nowMs

          if (readCount <= 0) {
            if (readCount == AudioRecord.ERROR_INVALID_OPERATION || readCount == AudioRecord.ERROR_BAD_VALUE) {
              _state.value = _state.value.copy(
                isRecording = false,
                errorMessage = "Error de lectura del micrófono."
              )
              break
            }
            continue
          }

          if (paused) {
            continue
          }

          accumulatedElapsedMs += dtMs

          val useAWeighting = weightingMode == WeightingMode.A
          var sumSquares = 0.0
          val fftCopyCount = readCount.coerceAtMost(FFT_SIZE)

          for (i in 0 until readCount) {
            val raw = pcmBuffer[i].toDouble() / Short.MAX_VALUE.toDouble()
            val weighted = if (useAWeighting) aFilter.processSample(raw) else raw
            sumSquares += weighted * weighted
            if (i < fftCopyCount) {
              normalizedSamples[i] = weighted
            }
          }

          val rms = sqrt(sumSquares / readCount.toDouble())
          val rawDbfs = if (rms > 1e-6) 20.0 * log10(rms) else -96.0
          // Map standard digital microphone scale to approximate SPL (dBFS + 94 dB reference)
          val instantSpl = (rawDbfs + SPL_REFERENCE_OFFSET + calibrationOffsetDb)
            .toFloat()
            .coerceIn(0f, 130f)

          val tauMs = responseSpeed.timeConstantMs
          val alpha = (1.0 - exp(-dtMs.toDouble() / tauMs)).toFloat().coerceIn(0.05f, 1f)
          if (!hasFirstSample) {
            smoothedDb = instantSpl
            hasFirstSample = true
          } else {
            smoothedDb += alpha * (instantSpl - smoothedDb)
          }

          // Energetic (Leq-style) session average
          val energy = 10.0.pow(instantSpl / 10.0)
          energySum += energy
          sampleCount += 1
          val avgDb = (10.0 * log10(energySum / sampleCount)).toFloat().coerceIn(0f, 130f)

          if (smoothedDb < sessionMinDb) sessionMinDb = smoothedDb
          if (smoothedDb > sessionMaxDb) sessionMaxDb = smoothedDb

          // Peak hold stays for 1.8 s then smoothly decays
          if (instantSpl >= peakHoldDb) {
            peakHoldDb = instantSpl
            peakHoldTimestampMs = nowMs
          } else if (nowMs - peakHoldTimestampMs > PEAK_HOLD_MS) {
            peakHoldDb = (peakHoldDb - (dtMs * 0.015f)).coerceAtLeast(smoothedDb)
          }

          // Record timeline history every ~120 ms for clean scrolling strip (~8.5 s window)
          if (nowMs - lastHistoryEmitMs >= HISTORY_INTERVAL_MS) {
            lastHistoryEmitMs = nowMs
            if (historyBuffer.size >= SoundFrame.MAX_HISTORY_POINTS) {
              historyBuffer.removeFirst()
            }
            historyBuffer.addLast(smoothedDb)
          }

          val spectrum = fftProcessor.computeSpectrum(normalizedSamples, fftCopyCount)
          val isAlert = alertEnabled && smoothedDb >= alertThresholdDb

          _state.value = SoundFrame(
            currentDb = smoothedDb,
            instantDb = instantSpl,
            minDb = if (sessionMinDb == Float.MAX_VALUE) smoothedDb else sessionMinDb,
            avgDb = avgDb,
            maxDb = sessionMaxDb,
            peakHoldDb = peakHoldDb,
            spectrumBands = spectrum,
            waveformHistory = historyBuffer.toList(),
            elapsedMs = accumulatedElapsedMs,
            sampleCount = sampleCount,
            isRecording = true,
            isPaused = false,
            alertActive = isAlert,
            errorMessage = null
          )
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: SecurityException) {
        _state.value = SoundFrame(
          isRecording = false,
          errorMessage = "Permiso de micrófono requerido para medir."
        )
      } catch (t: Throwable) {
        _state.value = SoundFrame(
          isRecording = false,
          errorMessage = t.localizedMessage ?: "No se pudo acceder al micrófono."
        )
      } finally {
        try {
          if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            audioRecord.stop()
          }
        } catch (_: IllegalStateException) {
        }
        try {
          audioRecord?.release()
        } catch (_: Throwable) {
        }
      }
    }
  }

  fun pause() {
    paused = true
    _state.value = _state.value.copy(isPaused = true, alertActive = false)
  }

  fun resume() {
    if (captureJob?.isActive != true) {
      start()
    } else {
      paused = false
      _state.value = _state.value.copy(isPaused = false, isRecording = true)
    }
  }

  fun stop() {
    paused = false
    captureJob?.cancel()
    captureJob = null
    _state.value = _state.value.copy(isRecording = false, isPaused = false, alertActive = false)
  }

  fun resetStats() {
    resetInternalStats()
    val current = _state.value
    _state.value = SoundFrame(
      isRecording = current.isRecording,
      isPaused = current.isPaused,
      errorMessage = current.errorMessage
    )
  }

  private fun resetInternalStats() {
    aFilter.reset()
    fftProcessor.reset()
    sessionMinDb = Float.MAX_VALUE
    sessionMaxDb = 0f
    peakHoldDb = 0f
    peakHoldTimestampMs = 0L
    energySum = 0.0
    sampleCount = 0
    smoothedDb = 0f
    hasFirstSample = false
    accumulatedElapsedMs = 0L
    historyBuffer = ArrayDeque(SoundFrame.MAX_HISTORY_POINTS)
  }

  companion object {
    const val SAMPLE_RATE = 44100
    const val FFT_SIZE = 1024
    private const val SPL_REFERENCE_OFFSET = 94.0
    private const val PEAK_HOLD_MS = 1800L
    private const val HISTORY_INTERVAL_MS = 120L
  }
}
