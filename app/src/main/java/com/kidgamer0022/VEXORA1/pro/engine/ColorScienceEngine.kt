package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.ColorGradingSettings
import com.kidgamer0022.VEXORA1.pro.model.LutPreset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

enum class InputColorSpace(
    val label: String,
    val shortLabel: String,
    val description: String,
    val correctiveContrast: Float,
    val correctiveSaturation: Float,
    val correctiveShadows: Float
) {
    REC_709("Rec.709", "709", "Standard SDR broadcast video", 1.0f, 1.0f, 0f),
    SRGB("sRGB", "sRGB", "Mobile / web display gamma", 1.02f, 1.0f, 0f),
    DISPLAY_P3("Display P3", "P3", "Wide-gamut OLED capture", 1.04f, 0.94f, 0f),
    SLOG3("Sony S-Log3", "S-Log3", "Flat cinema log — adds S-curve & chroma", 1.38f, 1.24f, -22f),
    VLOG("Panasonic V-Log", "V-Log", "High-DR log curve recovery to Rec.709", 1.34f, 1.20f, -18f),
    ACESCCT("ACEScct", "ACES", "Scene-referred grading log space", 1.28f, 1.16f, -14f)
}

data class LutValidationReport(
    val isValid: Boolean,
    val title: String?,
    val gridSize: Int,
    val expectedEntries: Int,
    val actualEntries: Int,
    val issues: List<String>
)

data class ColorMatchDelta(
    val exposureDeltaEv: Float,
    val contrastDelta: Float,
    val saturationDelta: Float,
    val temperatureDelta: Float,
    val tintDelta: Float,
    val summary: String
)

/**
 * Pure-Kotlin color science, log transfer curve interpretation, 3D LUT (.cube) generator/validator,
 * and clip-to-clip grading delta analyzer.
 */
object ColorScienceEngine {

    /**
     * Converts a normalized code value from [space] into scene-linear reflectance (0..1+ clamped).
     */
    fun toLinear(code: Float, space: InputColorSpace): Float {
        val x = code.coerceIn(0f, 1f)
        return when (space) {
            InputColorSpace.REC_709 -> {
                if (x < 0.081f) x / 4.5f else ((x + 0.099f) / 1.099f).pow(1f / 0.45f)
            }
            InputColorSpace.SRGB, InputColorSpace.DISPLAY_P3 -> {
                if (x <= 0.04045f) x / 12.92f else ((x + 0.055f) / 1.055f).pow(2.4f)
            }
            InputColorSpace.SLOG3 -> {
                if (x >= 171.2102946929f / 1023f) {
                    10f.pow(((x * 1023f - 420f) / 261.5f)) * (0.18f + 0.01f) - 0.01f
                } else {
                    (x * 1023f - 95f) * 0.01125f / (171.2102946929f - 95f)
                }.coerceAtLeast(0f)
            }
            InputColorSpace.VLOG -> {
                if (x < 0.181f) {
                    ((x - 0.125f) / 5.6f).coerceAtLeast(0f)
                } else {
                    10f.pow((x - 0.598206f) / 0.241514f) - 0.00873f
                }.coerceAtLeast(0f)
            }
            InputColorSpace.ACESCCT -> {
                if (x <= 0.155251141552511f) {
                    ((x - 0.0729055341958355f) / 10.5402377416545f).coerceAtLeast(0f)
                } else {
                    2f.pow(x * 17.52f - 9.72f)
                }
            }
        }
    }

    /**
     * Converts a scene-linear channel into Rec.709 display-encoded value (0..1).
     */
    fun linearToRec709(linear: Float): Float {
        val l = linear.coerceAtLeast(0f)
        val enc = if (l < 0.018f) 4.5f * l else 1.099f * l.pow(0.45f) - 0.099f
        return enc.coerceIn(0f, 1f)
    }

    /**
     * Applies a safe one-tap input color space normalization preset onto [settings].
     */
    fun applyLogNormalization(settings: ColorGradingSettings, inputSpace: InputColorSpace): ColorGradingSettings =
        settings.copy(
            contrast = inputSpace.correctiveContrast,
            saturation = inputSpace.correctiveSaturation,
            shadows = inputSpace.correctiveShadows
        )

    /**
     * Computes numeric grading deltas between [current] and [reference] so editors can match shots.
     */
    fun computeMatchDelta(current: ColorGradingSettings, reference: ColorGradingSettings): ColorMatchDelta {
        val exp = reference.exposure - current.exposure
        val con = reference.contrast - current.contrast
        val sat = reference.saturation - current.saturation
        val temp = reference.temperature - current.temperature
        val tint = reference.tint - current.tint
        val summary = buildString {
            append(String.format(Locale.US, "%+.2f EV", exp))
            if (abs(con) >= 0.02f) append(String.format(Locale.US, " • Con %+.2f", con))
            if (abs(temp) >= 1f) append(String.format(Locale.US, " • WB %+.0f", temp))
        }
        return ColorMatchDelta(exp, con, sat, temp, tint, summary)
    }

    /**
     * Applies a color-transform preview to a single normalized RGB triplet using [settings].
     */
    fun transformRgb(r: Float, g: Float, b: Float, settings: ColorGradingSettings): FloatArray {
        val expGain = 2f.pow(settings.exposure.coerceIn(-4f, 4f))
        val temp = settings.temperature / 100f
        val tint = settings.tint / 100f
        val contrast = settings.contrast.coerceIn(0.2f, 3.0f)
        val sat = settings.saturation.coerceIn(0f, 3.0f)
        val shadowShift = settings.shadows * 0.002f
        val lutBoost = when (settings.lutPreset) {
            LutPreset.NONE -> Triple(1f, 1f, 1f)
            LutPreset.TEAL_AND_ORANGE -> Triple(1.10f, 1.01f, 0.90f)
            LutPreset.CYBER_NEON -> Triple(1.12f, 0.94f, 1.16f)
            LutPreset.BLEACH_BYPASS -> Triple(1.08f, 1.08f, 1.08f)
            LutPreset.KODACHROME -> Triple(1.12f, 1.04f, 0.92f)
            LutPreset.FUJI_ETERNA -> Triple(0.98f, 1.03f, 1.03f)
            LutPreset.GOLDEN_HOUR -> Triple(1.16f, 1.07f, 0.88f)
            LutPreset.BLACK_AND_GOLD -> Triple(1.10f, 1.05f, 0.84f)
        }
        val lutAmt = settings.lutIntensity.coerceIn(0f, 1f)
        val lr = 1f + (lutBoost.first - 1f) * lutAmt
        val lg = 1f + (lutBoost.second - 1f) * lutAmt
        val lb = 1f + (lutBoost.third - 1f) * lutAmt

        var cr = r * expGain * (1f + temp * 0.25f + tint * 0.08f) * lr
        var cg = g * expGain * (1f - tint * 0.14f) * lg
        var cb = b * expGain * (1f - temp * 0.25f + tint * 0.08f) * lb

        cr = (cr - 0.5f) * contrast + 0.5f + shadowShift
        cg = (cg - 0.5f) * contrast + 0.5f + shadowShift
        cb = (cb - 0.5f) * contrast + 0.5f + shadowShift

        val luma = 0.2126f * cr + 0.7152f * cg + 0.0722f * cb
        cr = luma + (cr - luma) * sat
        cg = luma + (cg - luma) * sat
        cb = luma + (cb - luma) * sat

        val op = settings.opacity.coerceIn(0f, 1f)
        val outR = (r + (cr - r) * op).coerceIn(0f, 1f)
        val outG = (g + (cg - g) * op).coerceIn(0f, 1f)
        val outB = (b + (cb - b) * op).coerceIn(0f, 1f)
        return floatArrayOf(outR, outG, outB)
    }

    /**
     * Generates a standards-compliant Adobe/DaVinci `.cube` 3D LUT text payload.
     */
    fun generateCubeLut(
        title: String,
        settings: ColorGradingSettings,
        gridSize: Int = 9
    ): String {
        val size = gridSize.coerceIn(2, 33)
        val safeTitle = title.trim().replace(Regex("[^a-zA-Z0-9 _-]"), "").ifEmpty { "VEXORA_Grade" }
        val sb = StringBuilder(size * size * size * 28 + 128)
        sb.appendLine("# Generated by VEXORA Color Science Engine")
        sb.appendLine("TITLE \"$safeTitle\"")
        sb.appendLine("LUT_3D_SIZE $size")
        sb.appendLine("DOMAIN_MIN 0.0 0.0 0.0")
        sb.appendLine("DOMAIN_MAX 1.0 1.0 1.0")
        val denom = (size - 1).toFloat()
        for (bi in 0 until size) {
            val b = bi / denom
            for (gi in 0 until size) {
                val g = gi / denom
                for (ri in 0 until size) {
                    val r = ri / denom
                    val out = transformRgb(r, g, b, settings)
                    sb.appendLine(String.format(Locale.US, "%.6f %.6f %.6f", out[0], out[1], out[2]))
                }
            }
        }
        return sb.toString()
    }

    /**
     * Validates a `.cube` 3D LUT text file for header correctness, entry count, and numeric integrity.
     */
    fun validateCubeLut(cubeContent: String): LutValidationReport {
        val issues = mutableListOf<String>()
        var title: String? = null
        var gridSize = 0
        var entries = 0
        var outOfRangeCount = 0

        for ((index, rawLine) in cubeContent.lineSequence().withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            when {
                line.startsWith("TITLE", ignoreCase = true) -> {
                    title = line.substringAfter(' ').trim().trim('"')
                }
                line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                    gridSize = line.substringAfter(' ').trim().toIntOrNull() ?: 0
                    if (gridSize !in 2..65) {
                        issues += "Line ${index + 1}: Invalid LUT_3D_SIZE ($gridSize)"
                    }
                }
                line.startsWith("DOMAIN_MIN", ignoreCase = true) ||
                    line.startsWith("DOMAIN_MAX", ignoreCase = true) -> {
                    // Accepted header directive
                }
                else -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size != 3) {
                        issues += "Line ${index + 1}: Expected 3 RGB values"
                        if (issues.size >= 8) break
                    } else {
                        val vals = parts.map { it.toFloatOrNull() }
                        if (vals.any { it == null || !it.isFinite() }) {
                            issues += "Line ${index + 1}: Non-finite or invalid float"
                            if (issues.size >= 8) break
                        } else {
                            entries++
                            if (vals.any { (it ?: 0f) < -0.5f || (it ?: 0f) > 1.5f }) {
                                outOfRangeCount++
                            }
                        }
                    }
                }
            }
        }

        val expected = if (gridSize in 2..65) gridSize * gridSize * gridSize else 0
        if (gridSize == 0) {
            issues += "Missing LUT_3D_SIZE header"
        } else if (entries != expected) {
            issues += "Entry count mismatch: found $entries, expected $expected"
        }
        if (outOfRangeCount > 0) {
            issues += "$outOfRangeCount sample(s) lie outside safe [-0.5, 1.5] domain"
        }

        return LutValidationReport(
            isValid = gridSize in 2..65 && entries == expected && issues.none { !it.contains("safe") },
            title = title,
            gridSize = gridSize,
            expectedEntries = expected,
            actualEntries = entries,
            issues = issues
        )
    }

    /**
     * Quick perceptual contrast estimate in stops between black (0.05) and white (0.95) after grading.
     */
    fun estimateDynamicRangeStops(settings: ColorGradingSettings): Float {
        val lo = transformRgb(0.05f, 0.05f, 0.05f, settings)
        val hi = transformRgb(0.95f, 0.95f, 0.95f, settings)
        val lumaLo = (0.2126f * lo[0] + 0.7152f * lo[1] + 0.0722f * lo[2]).coerceAtLeast(0.001f)
        val lumaHi = (0.2126f * hi[0] + 0.7152f * hi[1] + 0.0722f * hi[2]).coerceAtLeast(lumaLo + 0.001f)
        return (log10(lumaHi / lumaLo) / log10(2f)).coerceIn(0.5f, 16f)
    }
}
