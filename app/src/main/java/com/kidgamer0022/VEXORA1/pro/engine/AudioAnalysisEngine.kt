package com.kidgamer0022.VEXORA1.pro.engine

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class AudioLoudnessReport(
    val peakDbfs: Float,
    val rmsDbfs: Float,
    val crestFactorDb: Float,
    val approxLufs: Float,
    val headroomDb: Float,
    val clippingRisk: Boolean,
    val recommendedGainDb: Float
)

data class DialogueGatePreset(
    val id: String,
    val label: String,
    val thresholdDb: Float,
    val reduction: Float
)

data class SpectralBalanceEstimate(
    val lowEnergyRatio: Float,
    val midEnergyRatio: Float,
    val highEnergyRatio: Float,
    val balanceLabel: String
)

/**
 * Pure-Kotlin audio loudness metering, spectral tilt estimation, dialogue gate presets,
 * and deterministic BPM beat-grid marker generation.
 */
object AudioAnalysisEngine {

    private const val SILENCE_DB = -72f

    val dialogueGatePresets: List<DialogueGatePreset> = listOf(
        DialogueGatePreset("podcast", "Podcast", -38f, 0.78f),
        DialogueGatePreset("voice_crisp", "Dialogue", -32f, 0.65f),
        DialogueGatePreset("room_light", "Gentle", -46f, 0.45f),
        DialogueGatePreset("tight_cut", "Strict", -24f, 0.90f)
    )

    fun linearToDbfs(amp: Float): Float {
        val a = abs(amp).coerceAtLeast(1e-4f)
        return (20f * log10(a)).coerceIn(SILENCE_DB, 6f)
    }

    /**
     * Computes RMS, Peak, Crest Factor, approximate integrated loudness (LUFS proxy),
     * and recommended normalize gain targeting [targetLufs] (default -14 LUFS for streaming).
     */
    fun analyzeLoudness(samples: List<Float>, targetLufs: Float = -14f): AudioLoudnessReport {
        if (samples.isEmpty()) {
            return AudioLoudnessReport(
                peakDbfs = SILENCE_DB,
                rmsDbfs = SILENCE_DB,
                crestFactorDb = 0f,
                approxLufs = SILENCE_DB,
                headroomDb = 72f,
                clippingRisk = false,
                recommendedGainDb = 0f
            )
        }
        var peak = 0f
        var sumSq = 0.0
        for (s in samples) {
            val a = abs(s).coerceIn(0f, 2f)
            if (a > peak) peak = a
            sumSq += a * a
        }
        val rms = sqrt((sumSq / samples.size).coerceAtLeast(1e-8)).toFloat()
        val peakDb = linearToDbfs(peak)
        val rmsDb = linearToDbfs(rms)
        val crestDb = (peakDb - rmsDb).coerceAtLeast(0f)
        // K-weighting offset approximation against normalized waveform envelope
        val approxLufs = (rmsDb - 0.691f).coerceIn(SILENCE_DB, 0f)
        val headroom = (0f - peakDb).coerceAtLeast(-6f)
        val recommended = (targetLufs - approxLufs).coerceIn(-18f, 18f)
        return AudioLoudnessReport(
            peakDbfs = peakDb,
            rmsDbfs = rmsDb,
            crestFactorDb = crestDb,
            approxLufs = approxLufs,
            headroomDb = headroom,
            clippingRisk = peak >= 0.98f,
            recommendedGainDb = recommended
        )
    }

    /**
     * Estimates spectral balance across Low / Mid / High bands from EQ gain settings combined
     * with sample dynamics (useful for live pre-export tone warnings).
     */
    fun estimateSpectralBalance(lowDb: Float, midDb: Float, highDb: Float): SpectralBalanceEstimate {
        val low = 10f.pow(lowDb.coerceIn(-12f, 12f) / 20f)
        val mid = 10f.pow(midDb.coerceIn(-12f, 12f) / 20f)
        val high = 10f.pow(highDb.coerceIn(-12f, 12f) / 20f)
        val total = (low + mid + high).coerceAtLeast(1e-4f)
        val lr = low / total
        val mr = mid / total
        val hr = high / total
        val label = when {
            lr > 0.46f -> "Bass-Heavy"
            hr > 0.46f -> "Bright / Sibilant"
            mr > 0.46f -> "Vocal-Forward"
            else -> "Balanced"
        }
        return SpectralBalanceEstimate(lr, mr, hr, label)
    }

    /**
     * Generates deterministic beat-grid marker timestamps in milliseconds.
     */
    fun generateBeatGridMs(
        durationMs: Long,
        bpm: Float,
        offsetMs: Long = 0L,
        subdivisions: Int = 1
    ): List<Long> {
        if (durationMs <= 0L) return emptyList()
        val safeBpm = bpm.coerceIn(30f, 300f)
        val sub = subdivisions.coerceIn(1, 4)
        val stepMs = 60_000.0 / (safeBpm.toDouble() * sub.toDouble())
        val markers = mutableListOf<Long>()
        var t = offsetMs.coerceAtLeast(0L).toDouble()
        while (t <= durationMs.toDouble()) {
            markers += t.roundToLong()
            t += stepMs
            if (markers.size >= 4096) break
        }
        return markers
    }

    /**
     * Detects rhythmic onset peaks from normalized waveform samples using positive energy deltas.
     */
    fun detectEnergyOnsetsMs(
        samples: List<Float>,
        durationMs: Long,
        sensitivity: Float = 0.35f
    ): List<Long> {
        if (samples.size < 3 || durationMs <= 0L) return emptyList()
        val threshold = (0.55f - sensitivity.coerceIn(0f, 1f) * 0.42f).coerceIn(0.08f, 0.55f)
        val onsets = mutableListOf<Long>()
        var prev = max(0f, abs(samples[0]))
        for (i in 1 until samples.size) {
            val cur = max(0f, abs(samples[i]))
            val delta = cur - prev
            if (delta >= threshold) {
                val timeMs = ((i.toFloat() / (samples.size - 1).coerceAtLeast(1)) * durationMs).roundToLong()
                if (onsets.isEmpty() || timeMs - onsets.last() >= 180L) {
                    onsets += timeMs
                }
            }
            prev = cur
        }
        return onsets
    }

    private fun Float.pow(exp: Float): Float =
        Math.pow(this.toDouble(), exp.toDouble()).toFloat()
}
