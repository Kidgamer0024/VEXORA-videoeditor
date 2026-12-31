package com.kidgamer0022.VEXORA1.pro.engine.gpu

import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.util.Log
import com.kidgamer0022.VEXORA1.pro.engine.EffectClipModulation
import com.kidgamer0022.VEXORA1.pro.model.EffectKernel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Packed GPU post-processing parameters mapped from [EffectClipModulation] for zero-copy
 * OpenGL ES 2.0 rendering directly on `GL_TEXTURE_EXTERNAL_OES` and `GL_TEXTURE_2D` frames.
 */
data class GpuEffectParams(
    val rgbSplitUvX: Float = 0f,
    val rgbSplitUvY: Float = 0f,
    val pixelateCols: Float = 0f,
    val pixelateRows: Float = 0f,
    val blurRadiusUv: Float = 0f,
    val bloomStrength: Float = 0f,
    val waveAmp: Float = 0f,
    val waveFreq: Float = 2f,
    val wavePhase: Float = 0f,
    val rippleAmp: Float = 0f,
    val lensStrength: Float = 0f,
    val vortexRad: Float = 0f,
    // 0 = none, 1 = mirror H, 2 = mirror V, 3 = quad, 4 = kaleidoscope
    val mirrorMode: Float = 0f,
    val glitchAmount: Float = 0f,
    val glitchSeed: Float = 0f,
    val edgeStrength: Float = 0f,
    val motionDxUv: Float = 0f,
    val motionDyUv: Float = 0f,
    val radialZoomStrength: Float = 0f,
    val verticalWave: Float = 0f,
    val tiltCenterFrac: Float = -1f,
    val tiltHalfBandFrac: Float = 0.2f,
    val frostedSheen: Float = 0f,
    val sketchMode: Float = 0f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val tintMix: Float = 0f,
    val rippleFreq: Float = 2f,
    val ripplePhase: Float = 0f,
    val kaleidoscopeFolds: Float = 6f,
    val mirrorRotRad: Float = 0f
) {
    val isActive: Boolean
        get() = rgbSplitUvX != 0f || rgbSplitUvY != 0f ||
            pixelateCols > 0f || blurRadiusUv > 0f || bloomStrength > 0f ||
            waveAmp != 0f || rippleAmp != 0f || lensStrength != 0f || vortexRad != 0f ||
            mirrorMode > 0.5f || glitchAmount > 0f || edgeStrength > 0f ||
            motionDxUv != 0f || motionDyUv != 0f || radialZoomStrength > 0f ||
            frostedSheen > 0f

    companion object {
        val NONE = GpuEffectParams()

        fun fromModulation(
            mod: EffectClipModulation?,
            quadW: Float,
            quadH: Float,
            timeMs: Long
        ): GpuEffectParams {
            if (mod == null) return NONE
            val w = (quadW * 2f).coerceAtLeast(16f)
            val h = (quadH * 2f).coerceAtLeast(16f)

            val rgbPx = mod.rgbSplitPx.takeIf { it.isFinite() && it > 0.5f } ?: 0f
            val rgbDx = if (rgbPx > 0f) (cos(mod.rgbSplitAngleRad) * rgbPx / w).coerceIn(-0.08f, 0.08f) else 0f
            val rgbDy = if (rgbPx > 0f) (sin(mod.rgbSplitAngleRad) * rgbPx * 0.45f / h).coerceIn(-0.08f, 0.08f) else 0f

            val blockPx = mod.pixelateBlockPx.takeIf { it.isFinite() && it >= 2.5f } ?: 0f
            val pixCols = if (blockPx > 0f) (w / blockPx).coerceIn(6f, 240f) else 0f
            val pixRows = if (blockPx > 0f) (h / blockPx).coerceIn(6f, 240f) else 0f

            val minDim = minOf(w, h)
            val blurUv = (mod.blurPassRadiusPx / minDim).takeIf { it.isFinite() && mod.blurPassRadiusPx > 0.6f }
                ?.coerceIn(0f, 0.06f) ?: 0f
            val bloomStr = mod.bloomIntensity.takeIf { it.isFinite() && it > 0.01f }?.coerceIn(0f, 1.2f) ?: 0f
            val effectiveBlurUv = if (blurUv > 0f) {
                blurUv
            } else if (bloomStr > 0f) {
                (mod.bloomRadiusPx / minDim).coerceIn(0.004f, 0.035f)
            } else {
                0f
            }

            val mesh = mod.meshWarp?.takeIf { it.isActive }
            val waveAmp = mesh?.waveAmpFrac?.takeIf { it.isFinite() }?.coerceIn(-0.15f, 0.15f) ?: 0f
            val waveFreq = mesh?.waveFreq?.takeIf { it.isFinite() }?.coerceIn(0.5f, 12f) ?: 2f
            val wavePhase = mesh?.wavePhase?.takeIf { it.isFinite() } ?: 0f
            val vertWave = if (mesh?.verticalWave == true) 1f else 0f
            val rippleAmp = mesh?.rippleAmpFrac?.takeIf { it.isFinite() }?.coerceIn(-0.15f, 0.15f) ?: 0f
            val rippleFreq = mesh?.rippleFreq?.takeIf { it.isFinite() }?.coerceIn(0.5f, 10f) ?: 2f
            val ripplePhase = mesh?.ripplePhase?.takeIf { it.isFinite() } ?: 0f
            val lensStr = mesh?.lensStrength?.takeIf { it.isFinite() }?.coerceIn(-0.85f, 0.85f) ?: 0f
            val vortexRad = mesh?.vortexTwistDeg?.takeIf { it.isFinite() }
                ?.let { Math.toRadians(it.toDouble()).toFloat().coerceIn(-3.14f, 3.14f) } ?: 0f

            val mirror = mod.mirrorSpec?.takeIf { it.intensity > 0.01f }
            val mirrorMode = when {
                mirror == null -> 0f
                mirror.isKaleidoscope -> 4f
                mirror.quadSplit -> 3f
                mirror.vertical -> 2f
                else -> 1f
            }
            val kFolds = mirror?.folds?.coerceIn(4, 12)?.toFloat() ?: 6f
            val mirrorRotRad = mirror?.rotationDeg?.takeIf { it.isFinite() }
                ?.let { Math.toRadians(it.toDouble()).toFloat() } ?: 0f

            val glitchMaxShift = mod.glitchSlices.maxOfOrNull { kotlin.math.abs(it.shiftPx) } ?: 0f
            val glitchAmt = if (mod.glitchSlices.isNotEmpty() && glitchMaxShift > 0.5f) {
                (glitchMaxShift / w).coerceIn(0.008f, 0.18f)
            } else {
                0f
            }
            val glitchSeed = ((timeMs / 80L) % 97L).toFloat() * 0.73f

            val edge = mod.edgeGlow?.takeIf { it.intensity > 0.01f }
            val edgeStr = edge?.intensity?.takeIf { it.isFinite() }?.coerceIn(0f, 1.5f) ?: 0f
            val sketchMode = if (edge != null && edge.mode != EffectKernel.NEON_EDGES) 1f else 0f

            val motionPass = mod.motionBlurPasses.firstOrNull()
            val mDist = motionPass?.distancePx ?: mod.motionBlurDistancePx
            val mAng = motionPass?.angleRad ?: mod.motionBlurAngleRad
            val mDx = if (mDist.isFinite() && mDist > 0.6f) (cos(mAng) * mDist / w).coerceIn(-0.06f, 0.06f) else 0f
            val mDy = if (mDist.isFinite() && mDist > 0.6f) (sin(mAng) * mDist / h).coerceIn(-0.06f, 0.06f) else 0f
            val radZoom = mod.radialBlurZoomStrength.takeIf { it.isFinite() && it > 0.005f }
                ?.coerceIn(0f, 0.25f) ?: 0f

            val tiltCenter = if (mod.blurKernelMode == EffectKernel.TILT_SHIFT) {
                mod.tiltShiftCenterFrac.coerceIn(0.15f, 0.85f)
            } else {
                -1f
            }
            val tiltHalf = mod.tiltShiftHalfBandFrac.coerceIn(0.06f, 0.35f)
            val frost = mod.frostedGlassSheen.takeIf { it.isFinite() }?.coerceIn(0f, 0.45f) ?: 0f

            val tintHex = when {
                edge != null -> edge.colorHex
                bloomStr > 0f -> mod.bloomColorHex
                else -> 0xFFFFFFFFL
            }
            val tR = ((tintHex shr 16) and 0xFFL) / 255f
            val tG = ((tintHex shr 8) and 0xFFL) / 255f
            val tB = (tintHex and 0xFFL) / 255f
            val tMix = if (bloomStr > 0f) mod.bloomTintMix.coerceIn(0f, 0.9f) else 0f

            return GpuEffectParams(
                rgbSplitUvX = rgbDx,
                rgbSplitUvY = rgbDy,
                pixelateCols = pixCols,
                pixelateRows = pixRows,
                blurRadiusUv = effectiveBlurUv,
                bloomStrength = bloomStr,
                waveAmp = waveAmp,
                waveFreq = waveFreq,
                wavePhase = wavePhase,
                rippleAmp = rippleAmp,
                lensStrength = lensStr,
                vortexRad = vortexRad,
                mirrorMode = mirrorMode,
                glitchAmount = glitchAmt,
                glitchSeed = glitchSeed,
                edgeStrength = edgeStr,
                motionDxUv = mDx,
                motionDyUv = mDy,
                radialZoomStrength = radZoom,
                verticalWave = vertWave,
                tiltCenterFrac = tiltCenter,
                tiltHalfBandFrac = tiltHalf,
                frostedSheen = frost,
                sketchMode = sketchMode,
                tintR = tR,
                tintG = tG,
                tintB = tB,
                tintMix = tMix,
                rippleFreq = rippleFreq,
                ripplePhase = ripplePhase,
                kaleidoscopeFolds = kFolds,
                mirrorRotRad = mirrorRotRad
            )
        }
    }
}

/**
 * OpenGL ES 2.0 Shader Program for hardware-accelerated timeline compositing:
 * - GPU vertex matrix transform (pivot-anchored rotation, scale, translation, camera rig)
 * - GPU fragment color grading (full 4x5 Android ColorMatrix)
 * - GPU fragment procedural Light synthesis (Point, Spotlight, Sunbeam, Light Leak, Ambient)
 * - GPU fragment real-time VFX (RGB split, blur, bloom, pixelate, wave/ripple/lens/vortex warp,
 *   mirror/kaleidoscope, glitch tear, Sobel neon/sketch edges, directional & radial motion blur)
 * - Supports both GL_TEXTURE_2D (cached bitmaps/proxies) and GL_TEXTURE_EXTERNAL_OES (MediaCodec SurfaceTexture)
 */
class GpuShaderProgram(
    private val useExternalOes: Boolean = false
) {
    var programId: Int = 0
        private set

    private var aPositionLoc = -1
    private var aTexCoordLoc = -1
    private var uMvpMatrixLoc = -1
    private var uTexMatrixLoc = -1
    private var uTextureLoc = -1
    private var uSolidColorLoc = -1
    private var uUseTextureLoc = -1
    private var uOpacityLoc = -1
    private var uWipeProgressLoc = -1
    private var uColorMatrixLoc = -1
    private var uColorOffsetLoc = -1
    private var uIsLightLoc = -1
    private var uLightTypeLoc = -1
    private var uLightParamsLoc = -1
    private var uFx0Loc = -1
    private var uFx1Loc = -1
    private var uFx2Loc = -1
    private var uFx3Loc = -1
    private var uFx4Loc = -1
    private var uFx5Loc = -1
    private var uFx6Loc = -1
    private var uFxColorLoc = -1
    private val glColorMatrixBuf = FloatArray(16)

    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_VERTICES.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_VERTICES)
            position(0)
        }

    fun compile(): Boolean {
        if (programId != 0) return true
        val fragSrc = if (useExternalOes) FRAGMENT_SHADER_OES else FRAGMENT_SHADER_2D
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        if (vs == 0) return false
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        if (fs == 0) {
            GLES20.glDeleteShader(vs)
            return false
        }

        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link failed (oes=$useExternalOes): ${GLES20.glGetProgramInfoLog(prog)}")
            GLES20.glDeleteProgram(prog)
            return false
        }

        programId = prog
        aPositionLoc = GLES20.glGetAttribLocation(prog, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(prog, "aTexCoord")
        uMvpMatrixLoc = GLES20.glGetUniformLocation(prog, "uMvpMatrix")
        uTexMatrixLoc = GLES20.glGetUniformLocation(prog, "uTexMatrix")
        uTextureLoc = GLES20.glGetUniformLocation(prog, "uTexture")
        uSolidColorLoc = GLES20.glGetUniformLocation(prog, "uSolidColor")
        uUseTextureLoc = GLES20.glGetUniformLocation(prog, "uUseTexture")
        uOpacityLoc = GLES20.glGetUniformLocation(prog, "uOpacity")
        uWipeProgressLoc = GLES20.glGetUniformLocation(prog, "uWipeProgress")
        uColorMatrixLoc = GLES20.glGetUniformLocation(prog, "uColorMatrix")
        uColorOffsetLoc = GLES20.glGetUniformLocation(prog, "uColorOffset")
        uIsLightLoc = GLES20.glGetUniformLocation(prog, "uIsLight")
        uLightTypeLoc = GLES20.glGetUniformLocation(prog, "uLightType")
        uLightParamsLoc = GLES20.glGetUniformLocation(prog, "uLightParams")
        uFx0Loc = GLES20.glGetUniformLocation(prog, "uFx0")
        uFx1Loc = GLES20.glGetUniformLocation(prog, "uFx1")
        uFx2Loc = GLES20.glGetUniformLocation(prog, "uFx2")
        uFx3Loc = GLES20.glGetUniformLocation(prog, "uFx3")
        uFx4Loc = GLES20.glGetUniformLocation(prog, "uFx4")
        uFx5Loc = GLES20.glGetUniformLocation(prog, "uFx5")
        uFx6Loc = GLES20.glGetUniformLocation(prog, "uFx6")
        uFxColorLoc = GLES20.glGetUniformLocation(prog, "uFxColor")
        return true
    }

    fun drawQuad(
        mvpMatrix: FloatArray,
        textureId: Int,
        solidColorRgba: FloatArray,
        useTexture: Boolean,
        opacity: Float,
        wipeProgress: Float,
        colorMatrixValues: FloatArray,
        saturation: Float,
        texMatrix: FloatArray = IDENTITY_MATRIX,
        isLight: Boolean = false,
        lightTypeIndex: Int = 0,
        lightIntensity: Float = 1f,
        lightFeather: Float = 0.65f,
        lightAngleRad: Float = 0f,
        lightConeHalfRad: Float = 0.5f,
        effectParams: GpuEffectParams = GpuEffectParams.NONE
    ) {
        if (programId == 0 && !compile()) return
        GLES20.glUseProgram(programId)

        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

        vertexBuffer.position(2)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

        GLES20.glUniformMatrix4fv(uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        if (uTexMatrixLoc >= 0) {
            GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, texMatrix, 0)
        }
        GLES20.glUniform4fv(uSolidColorLoc, 1, solidColorRgba, 0)
        GLES20.glUniform1f(uUseTextureLoc, if (useTexture && textureId != 0) 1f else 0f)
        GLES20.glUniform1f(uOpacityLoc, opacity.coerceIn(0f, 1f))
        GLES20.glUniform1f(uWipeProgressLoc, wipeProgress.coerceIn(0.01f, 1f))

        // Transpose row-major 4x5 Android ColorMatrix into column-major GLSL mat4 + normalized offset vec4.
        // ColorGradingCompositor already bakes saturation into colorMatrixValues, avoiding double-saturation.
        @Suppress("UNUSED_VARIABLE")
        val unusedSat = saturation
        if (colorMatrixValues.size >= 20) {
            for (row in 0 until 4) {
                val rOff = row * 5
                for (col in 0 until 4) {
                    val v = colorMatrixValues[rOff + col]
                    glColorMatrixBuf[col * 4 + row] = if (v.isFinite()) v else if (row == col) 1f else 0f
                }
            }
            val rOff = colorMatrixValues[4].let { if (it.isFinite()) it / 255f else 0f }
            val gOff = colorMatrixValues[9].let { if (it.isFinite()) it / 255f else 0f }
            val bOff = colorMatrixValues[14].let { if (it.isFinite()) it / 255f else 0f }
            val aOff = colorMatrixValues[19].let { if (it.isFinite()) it / 255f else 0f }
            GLES20.glUniformMatrix4fv(uColorMatrixLoc, 1, false, glColorMatrixBuf, 0)
            GLES20.glUniform4f(uColorOffsetLoc, rOff, gOff, bOff, aOff)
        } else {
            GLES20.glUniformMatrix4fv(uColorMatrixLoc, 1, false, IDENTITY_MATRIX, 0)
            GLES20.glUniform4f(uColorOffsetLoc, 0f, 0f, 0f, 0f)
        }

        GLES20.glUniform1f(uIsLightLoc, if (isLight) 1f else 0f)
        GLES20.glUniform1i(uLightTypeLoc, lightTypeIndex)
        GLES20.glUniform4f(uLightParamsLoc, lightIntensity, lightFeather, lightAngleRad, lightConeHalfRad)

        val fx = effectParams
        if (uFx0Loc >= 0) GLES20.glUniform4f(uFx0Loc, fx.rgbSplitUvX, fx.rgbSplitUvY, fx.pixelateCols, fx.pixelateRows)
        if (uFx1Loc >= 0) GLES20.glUniform4f(uFx1Loc, fx.blurRadiusUv, fx.bloomStrength, fx.waveAmp, fx.waveFreq)
        if (uFx2Loc >= 0) GLES20.glUniform4f(uFx2Loc, fx.wavePhase, fx.rippleAmp, fx.lensStrength, fx.vortexRad)
        if (uFx3Loc >= 0) GLES20.glUniform4f(uFx3Loc, fx.mirrorMode, fx.glitchAmount, fx.glitchSeed, fx.edgeStrength)
        if (uFx4Loc >= 0) GLES20.glUniform4f(uFx4Loc, fx.motionDxUv, fx.motionDyUv, fx.radialZoomStrength, fx.verticalWave)
        if (uFx5Loc >= 0) GLES20.glUniform4f(uFx5Loc, fx.tiltCenterFrac, fx.tiltHalfBandFrac, fx.frostedSheen, fx.sketchMode)
        if (uFx6Loc >= 0) GLES20.glUniform4f(uFx6Loc, fx.rippleFreq, fx.ripplePhase, fx.kaleidoscopeFolds, fx.mirrorRotRad)
        if (uFxColorLoc >= 0) GLES20.glUniform4f(uFxColorLoc, fx.tintR, fx.tintG, fx.tintB, fx.tintMix)

        if (useTexture && textureId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            val target = if (useExternalOes) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D
            GLES20.glBindTexture(target, textureId)
            GLES20.glUniform1i(uTextureLoc, 0)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPositionLoc)
        GLES20.glDisableVertexAttribArray(aTexCoordLoc)
    }

    fun release() {
        if (programId != 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
        }
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e(TAG, "Shader compile failed (oes=$useExternalOes, type=$type): ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val TAG = "GpuShaderProgram"

        val IDENTITY_MATRIX = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f
        )

        // x, y, u, v
        private val QUAD_VERTICES = floatArrayOf(
            -1f, -1f, 0f, 0f,
             1f, -1f, 1f, 0f,
            -1f,  1f, 0f, 1f,
             1f,  1f, 1f, 1f
        )

        private val VERTEX_SHADER = """
            attribute vec2 aPosition;
            attribute vec2 aTexCoord;
            uniform mat4 uMvpMatrix;
            varying vec2 vRawUv;
            void main() {
                vRawUv = aTexCoord;
                gl_Position = uMvpMatrix * vec4(aPosition, 0.0, 1.0);
            }
        """.trimIndent()

        private fun buildFragmentShader(extensionHeader: String, samplerType: String): String {
            val body = """
                precision mediump float;
                varying vec2 vRawUv;
                uniform mat4 uTexMatrix;
                uniform $samplerType uTexture;
                uniform vec4 uSolidColor;
                uniform float uUseTexture;
                uniform float uOpacity;
                uniform float uWipeProgress;
                uniform mat4 uColorMatrix;
                uniform vec4 uColorOffset;
                uniform float uIsLight;
                uniform int uLightType;
                uniform vec4 uLightParams;
                uniform vec4 uFx0;
                uniform vec4 uFx1;
                uniform vec4 uFx2;
                uniform vec4 uFx3;
                uniform vec4 uFx4;
                uniform vec4 uFx5;
                uniform vec4 uFx6;
                uniform vec4 uFxColor;

                vec4 sampleUpright(vec2 rawUv) {
                    vec2 clamped = clamp(rawUv, vec2(0.001), vec2(0.999));
                    vec2 mapped = (uTexMatrix * vec4(clamped, 0.0, 1.0)).xy;
                    return texture2D(uTexture, mapped);
                }

                float luma(vec3 c) {
                    return dot(c, vec3(0.299, 0.587, 0.114));
                }

                void main() {
                    if (vRawUv.x > uWipeProgress) {
                        discard;
                    }

                    if (uIsLight > 0.5) {
                        vec2 p = vRawUv * 2.0 - 1.0;
                        float intensity = uLightParams.x;
                        float feather = clamp(uLightParams.y, 0.1, 0.95);
                        float angle = uLightParams.z;
                        float coneHalf = max(uLightParams.w, 0.12);
                        float falloff = 0.0;

                        if (uLightType == 0) {
                            float d = length(p);
                            falloff = smoothstep(1.0, 1.0 - feather, d);
                        } else if (uLightType == 1) {
                            float c = cos(angle);
                            float s = sin(angle);
                            vec2 rp = vec2(p.x * c + p.y * s, -p.x * s + p.y * c);
                            float dist = length(rp);
                            float angDiff = abs(atan(rp.y, max(rp.x, 0.001)));
                            float coneMask = smoothstep(coneHalf, coneHalf * (1.0 - feather * 0.65), angDiff);
                            float radialMask = smoothstep(1.1, 0.05, dist) * step(-0.02, rp.x);
                            falloff = coneMask * radialMask;
                        } else if (uLightType == 2) {
                            float c = cos(angle);
                            float s = sin(angle);
                            vec2 rp = vec2(p.x * c + p.y * s, -p.x * s + p.y * c);
                            float bands = 0.5 + 0.5 * cos(rp.y * 14.0);
                            float sweep = smoothstep(1.0, -0.4, rp.x) * smoothstep(1.0, 0.2, abs(rp.y));
                            falloff = bands * sweep * 0.85;
                        } else if (uLightType == 3) {
                            float d1 = length(p - vec2(-0.38, -0.30));
                            falloff = smoothstep(1.05, 0.0, d1);
                        } else {
                            float d2 = length(p);
                            falloff = smoothstep(1.25, 0.0, d2) * 0.55;
                        }

                        float a = clamp(falloff * intensity * uOpacity, 0.0, 1.0);
                        vec3 glowRgb = mix(uSolidColor.rgb, vec3(1.0), falloff * 0.45);
                        gl_FragColor = vec4(glowRgb * a, a);
                        return;
                    }

                    vec4 base = uSolidColor;
                    if (uUseTexture > 0.5) {
                        vec2 uv = vRawUv;

                        // 1. Mirror Split / Kaleidoscope
                        float mirrorMode = uFx3.x;
                        if (mirrorMode > 3.5) {
                            vec2 p = uv - 0.5;
                            float ang = ((abs(p.x) + abs(p.y)) > 0.0001 ? atan(p.y, p.x) : 0.0) + uFx6.w;
                            float r = length(p);
                            float sector = 6.2831853 / max(uFx6.z, 4.0);
                            float a = mod(ang, sector);
                            if (a < 0.0) a += sector;
                            a = abs(a - sector * 0.5);
                            uv = vec2(cos(a), sin(a)) * r + 0.5;
                        } else if (mirrorMode > 2.5) {
                            uv = abs(uv * 2.0 - 1.0);
                        } else if (mirrorMode > 1.5) {
                            if (uv.y > 0.5) uv.y = 1.0 - uv.y;
                        } else if (mirrorMode > 0.5) {
                            if (uv.x > 0.5) uv.x = 1.0 - uv.x;
                        }

                        // 2. Geometric Warps (Wave, Water Ripple, Lens Distortion, Vortex Swirl)
                        float waveAmp = uFx1.z;
                        if (abs(waveAmp) > 0.0005) {
                            if (uFx4.w > 0.5) {
                                uv.x += sin(uv.y * uFx1.w * 3.14159 + uFx2.x) * waveAmp;
                            } else {
                                uv.y += sin(uv.x * uFx1.w * 3.14159 + uFx2.x) * waveAmp;
                            }
                        }
                        float rippleAmp = uFx2.y;
                        if (abs(rippleAmp) > 0.0005) {
                            vec2 d = uv - 0.5;
                            float r = max(length(d), 0.001);
                            float disp = sin(r * uFx6.x * 11.0 - uFx6.y * 4.2) * rippleAmp * exp(-r * 1.4);
                            uv += (d / r) * disp;
                        }
                        float lensK = uFx2.z;
                        if (abs(lensK) > 0.001) {
                            vec2 p = (uv - 0.5) * 2.0;
                            float r2 = dot(p, p) * 0.5;
                            float factor = clamp(1.0 + lensK * (0.38 - r2 * 0.34), 0.65, 1.38);
                            uv = p * 0.5 * factor + 0.5;
                        }
                        float vortex = uFx2.w;
                        if (abs(vortex) > 0.002) {
                            vec2 d = uv - 0.5;
                            float r = length(d);
                            if (r < 0.72) {
                                float falloff = (0.72 - r) / 0.72;
                                float t = vortex * falloff * falloff;
                                float c = cos(t);
                                float s = sin(t);
                                uv = vec2(d.x * c - d.y * s, d.x * s + d.y * c) + 0.5;
                            }
                        }

                        // 3. Glitch Horizontal Band Tear
                        float glitchAmt = uFx3.y;
                        float glitchFringe = 0.0;
                        if (glitchAmt > 0.001) {
                            float band = floor(uv.y * 16.0);
                            float h = fract(sin(mod(band * 12.9898 + uFx3.z * 7.233, 62.8318)) * 437.5453);
                            if (h > 0.72) {
                                float dir = (h > 0.86) ? 1.0 : -1.0;
                                float shift = dir * glitchAmt * ((h - 0.70) * 3.2);
                                uv.x += shift;
                                glitchFringe = abs(shift) * 0.35;
                            }
                        }

                        // 4. Pixelate / Mosaic UV Quantization
                        if (uFx0.z >= 4.0 && uFx0.w >= 4.0) {
                            uv = (floor(uv * vec2(uFx0.z, uFx0.w)) + 0.5) / vec2(uFx0.z, uFx0.w);
                        }

                        base = sampleUpright(uv);

                        // 5. Chromatic Aberration / RGB Split (plus glitch fringe)
                        vec2 split = uFx0.xy + vec2(glitchFringe, 0.0);
                        if (abs(split.x) > 0.0005 || abs(split.y) > 0.0005) {
                            float rC = sampleUpright(uv - split).r;
                            float bC = sampleUpright(uv + split).b;
                            base.rgb = vec3(rC, base.g, bC);
                        }

                        // 6. Blur / Tilt-Shift / Optical Bloom
                        float blurR = uFx1.x;
                        float bloomStr = uFx1.y;
                        if (blurR > 0.0005) {
                            vec3 acc = base.rgb * 0.20;
                            acc += sampleUpright(uv + vec2( blurR, 0.0)).rgb * 0.10;
                            acc += sampleUpright(uv + vec2(-blurR, 0.0)).rgb * 0.10;
                            acc += sampleUpright(uv + vec2(0.0,  blurR)).rgb * 0.10;
                            acc += sampleUpright(uv + vec2(0.0, -blurR)).rgb * 0.10;
                            acc += sampleUpright(uv + vec2( blurR,  blurR) * 0.707).rgb * 0.10;
                            acc += sampleUpright(uv + vec2(-blurR,  blurR) * 0.707).rgb * 0.10;
                            acc += sampleUpright(uv + vec2( blurR, -blurR) * 0.707).rgb * 0.10;
                            acc += sampleUpright(uv + vec2(-blurR, -blurR) * 0.707).rgb * 0.10;

                            if (bloomStr > 0.01) {
                                vec3 tinted = mix(acc, acc * uFxColor.rgb * 1.45, uFxColor.a);
                                base.rgb = clamp(base.rgb + tinted * bloomStr * 0.65, 0.0, 1.0);
                            } else {
                                float blurMix = 1.0;
                                if (uFx5.x >= 0.0) {
                                    float dist = abs(vRawUv.y - uFx5.x);
                                    blurMix = smoothstep(uFx5.y, uFx5.y + 0.12, dist);
                                }
                                base.rgb = mix(base.rgb, acc, blurMix);
                            }
                            if (uFx5.z > 0.01) {
                                base.rgb = mix(base.rgb, vec3(0.90, 0.96, 1.0), uFx5.z * 0.45);
                            }
                        }

                        // 7. Directional Motion Blur & Radial Zoom Blur
                        vec2 mVec = uFx4.xy;
                        if (abs(mVec.x) > 0.0005 || abs(mVec.y) > 0.0005) {
                            vec3 mAcc = base.rgb * 0.28;
                            mAcc += sampleUpright(uv - mVec).rgb * 0.18;
                            mAcc += sampleUpright(uv - mVec * 0.5).rgb * 0.18;
                            mAcc += sampleUpright(uv + mVec * 0.5).rgb * 0.18;
                            mAcc += sampleUpright(uv + mVec).rgb * 0.18;
                            base.rgb = mAcc;
                        }
                        float radZoom = uFx4.z;
                        if (radZoom > 0.005) {
                            vec2 dir = uv - 0.5;
                            vec3 zAcc = base.rgb * 0.32;
                            zAcc += sampleUpright(uv - dir * radZoom * 0.35).rgb * 0.24;
                            zAcc += sampleUpright(uv - dir * radZoom * 0.70).rgb * 0.22;
                            zAcc += sampleUpright(uv - dir * radZoom * 1.05).rgb * 0.22;
                            base.rgb = zAcc;
                        }

                        // 8. Sobel Edge Detection (Neon Edges / Sketch Contour)
                        float edgeStr = uFx3.w;
                        if (edgeStr > 0.01) {
                            float px = 0.0035;
                            float lL = luma(sampleUpright(uv + vec2(-px, 0.0)).rgb);
                            float lR = luma(sampleUpright(uv + vec2( px, 0.0)).rgb);
                            float lU = luma(sampleUpright(uv + vec2(0.0, -px)).rgb);
                            float lD = luma(sampleUpright(uv + vec2(0.0,  px)).rgb);
                            float g = clamp((abs(lR - lL) + abs(lD - lU)) * 3.8 * edgeStr, 0.0, 1.0);
                            if (uFx5.w > 0.5) {
                                float paper = 0.94 - g * 0.88;
                                base.rgb = vec3(paper * 0.98, paper * 0.96, paper * 0.90);
                            } else {
                                base.rgb = clamp(base.rgb * 0.38 + uFxColor.rgb * g * 1.35, 0.0, 1.0);
                            }
                        }
                    }

                    vec3 rgb = (uUseTexture > 0.5 && base.a > 0.001) ? (base.rgb / base.a) : base.rgb;
                    vec4 transformed = uColorMatrix * vec4(rgb, base.a) + uColorOffset;
                    vec3 outRgb = clamp(transformed.rgb, 0.0, 1.0);
                    float outAlpha = clamp(transformed.a * uOpacity, 0.0, 1.0);
                    gl_FragColor = vec4(outRgb * outAlpha, outAlpha);
                }
            """.trimIndent()
            return if (extensionHeader.isNotEmpty()) "$extensionHeader\n$body" else body
        }

        private val FRAGMENT_SHADER_2D = buildFragmentShader("", "sampler2D")
        private val FRAGMENT_SHADER_OES = buildFragmentShader(
            "#extension GL_OES_EGL_image_external : require",
            "samplerExternalOES"
        )
    }
}
