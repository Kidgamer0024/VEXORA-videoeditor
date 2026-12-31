package com.kidgamer0022.VEXORA1.pro

import android.graphics.Bitmap
import com.kidgamer0022.VEXORA1.pro.engine.EffectCompositor
import com.kidgamer0022.VEXORA1.pro.engine.gpu.GpuTexturePool
import com.kidgamer0022.VEXORA1.pro.engine.gpu.HardwareRenderPipeline
import com.kidgamer0022.VEXORA1.pro.engine.gpu.PreviewRenderScale
import com.kidgamer0022.VEXORA1.pro.engine.gpu.SequentialVideoDecoder
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.EffectKernel
import com.kidgamer0022.VEXORA1.pro.model.EffectType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraEffectPreviewTest {

    @Test
    fun videoClipWithEffectKeepsGlBasePassFallbackAndResolvesHalfScalePlaybackFrame() {
        val pipeline = HardwareRenderPipeline()
        pipeline.markGlSurfaceState(true)

        val uri = "content://test/effect_preview_video_${System.nanoTime()}.mp4"
        val cleanClip = ClipItem(
            id = "clip_fx_test",
            trackId = "track_v1",
            title = "Video",
            type = ClipType.VIDEO_SAMPLE,
            mediaUri = uri,
            startTimeMs = 0L,
            durationMs = 4000L
        )
        val projectWithoutFx = Project(
            id = "proj_fx",
            title = "FX Preview",
            durationMs = 5000L,
            tracks = listOf(Track(id = "track_v1", name = "Main Video", type = TrackType.MAIN_VIDEO, clips = listOf(cleanClip)))
        )

        val planNoFx = pipeline.buildFramePlan(projectWithoutFx, currentTimeMs = 500L, selectedClipId = null)
        val layerNoFx = planNoFx.layers.single()
        assertTrue(layerNoFx.isRenderableByGlBasePass)
        assertFalse(layerNoFx.hasBitmapPixelEffects)

        val fxClip = cleanClip.copy(
            effects = listOf(VideoEffect(type = EffectType.GLOW, isEnabled = true, intensity = 0.7f))
        )
        val projectWithFx = projectWithoutFx.copy(
            tracks = listOf(Track(id = "track_v1", name = "Main Video", type = TrackType.MAIN_VIDEO, clips = listOf(fxClip)))
        )
        val planWithFx = pipeline.buildFramePlan(projectWithFx, currentTimeMs = 500L, selectedClipId = "clip_fx_test")
        val layerWithFx = planWithFx.layers.single()
        assertTrue("GL base pass must remain eligible for zero-copy GLES20 effects", layerWithFx.isRenderableByGlBasePass)
        assertFalse("GLOW now renders directly on GLES20 shader without CPU bitmap decode", layerWithFx.hasBitmapPixelEffects)

        // Simulate playback decode path storing frame at HALF scale while previewRenderScale is FULL
        val halfBmp = Bitmap.createBitmap(64, 36, Bitmap.Config.ARGB_8888)
        val poolField = GpuTexturePool::class.java.getDeclaredField("previewFrameCache").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val cache = poolField.get(GpuTexturePool) as android.util.LruCache<String, Bitmap>
        val halfKey = GpuTexturePool.cacheKey(uri, 0L, PreviewRenderScale.HALF.maxEdgePx)
        cache.put(halfKey, halfBmp)

        val resolved = pipeline.getFrameImageBitmapForClip(
            clip = fxClip,
            sourceTimeMs = 500L,
            useProxies = false,
            previewScale = PreviewRenderScale.FULL,
            resourceBitmaps = emptyMap()
        )
        assertNotNull("Expected FULL preview lookup to fall back to HALF-scale decoded playback frame", resolved)

        cache.remove(halfKey)
    }

    @Test
    fun pausedVideoPrefersGlOverStaleCachedFrameAndSwitchesWhenExactBucketExists() {
        val pipeline = HardwareRenderPipeline()
        pipeline.markGlSurfaceState(true)

        val uri = "content://test/paused_frame_${System.nanoTime()}.mp4"
        val clip = ClipItem(
            id = "clip_pause_test",
            trackId = "track_v1",
            title = "Video",
            type = ClipType.VIDEO_SAMPLE,
            mediaUri = uri,
            startTimeMs = 0L,
            durationMs = 5000L
        )
        pipeline.markOesActive(uri, true)

        val poolField = GpuTexturePool::class.java.getDeclaredField("previewFrameCache").apply { isAccessible = true }
        val latestField = GpuTexturePool::class.java.getDeclaredField("latestFrameByUriScale").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val cache = poolField.get(GpuTexturePool) as android.util.LruCache<String, Bitmap>
        @Suppress("UNCHECKED_CAST")
        val latestMap = latestField.get(GpuTexturePool) as java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Bitmap>>

        val staleBmp = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888)
        val staleKey = GpuTexturePool.cacheKey(uri, 0L, PreviewRenderScale.FULL.maxEdgePx)
        cache.put(staleKey, staleBmp)
        latestMap["$uri@${PreviewRenderScale.FULL.maxEdgePx}"] = 0L to staleBmp

        // Paused at 2400ms with only frame 0 cached: must keep GL OES alive instead of showing stale frame 0
        assertFalse(
            pipeline.hasExactCachedFrameForClip(
                clip = clip,
                sourceTimeMs = 2400L,
                useProxies = false,
                previewScale = PreviewRenderScale.FULL,
                resourceBitmaps = emptyMap()
            )
        )
        assertTrue(
            pipeline.shouldPreferGlBasePassWhenPaused(
                clip = clip,
                sourceTimeMs = 2400L,
                useProxies = false,
                previewScale = PreviewRenderScale.FULL,
                resourceBitmaps = emptyMap()
            )
        )

        // Once exact bucket for 2400ms is cached, Compose is allowed to render it
        val intervalMs = GpuTexturePool.getCachedClipFrameIntervalMs(uri).coerceAtLeast(8L)
        val exactBucket = (2400L / intervalMs) * intervalMs
        val exactKey = GpuTexturePool.cacheKey(uri, exactBucket, PreviewRenderScale.HALF.maxEdgePx)
        val exactBmp = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888)
        cache.put(exactKey, exactBmp)

        assertTrue(
            pipeline.hasExactCachedFrameForClip(
                clip = clip,
                sourceTimeMs = 2400L,
                useProxies = false,
                previewScale = PreviewRenderScale.FULL,
                resourceBitmaps = emptyMap()
            )
        )
        assertFalse(
            pipeline.shouldPreferGlBasePassWhenPaused(
                clip = clip,
                sourceTimeMs = 2400L,
                useProxies = false,
                previewScale = PreviewRenderScale.FULL,
                resourceBitmaps = emptyMap()
            )
        )

        cache.remove(staleKey)
        cache.remove(exactKey)
        latestMap.remove("$uri@${PreviewRenderScale.FULL.maxEdgePx}")
    }

    @Test
    fun oesReleaseBarrierWaitsUntilClearedAndReleased() {
        val pipeline = HardwareRenderPipeline()
        pipeline.markGlSurfaceState(true)
        pipeline.markOesReleasePending()
        pipeline.beginOesRelease()

        val completed = java.util.concurrent.atomic.AtomicBoolean(false)
        val waiter = Thread {
            pipeline.awaitOesReleases(timeoutMs = 1000L)
            completed.set(true)
        }
        waiter.start()
        Thread.sleep(40L)
        assertFalse("IO decode must wait while OES MediaPlayer release is pending", completed.get())

        pipeline.notifyOesPassCleared()
        Thread.sleep(20L)
        assertFalse("IO decode must wait until async mp.release() completes", completed.get())

        pipeline.endOesRelease()
        waiter.join(500L)
        assertTrue("IO decode must wake immediately once OES pass clears and release finishes", completed.get())
    }

    @Test
    fun overlayColorAndTransformEffectsStayPureGlWithoutBitmapPixelFlag() {
        val pipeline = HardwareRenderPipeline()
        pipeline.markGlSurfaceState(true)
        val uri = "content://test/non_pixel_fx_${System.nanoTime()}.mp4"

        val nonPixelKernels = listOf(
            EffectKernel.SCANLINES,
            EffectKernel.NIGHT_VISION,
            EffectKernel.DUOTONE_GRADE,
            EffectKernel.CAMERA_SHAKE,
            EffectKernel.VIGNETTE
        )
        for (kernel in nonPixelKernels) {
            val clip = ClipItem(
                id = "clip_${kernel.name}",
                trackId = "track_v1",
                title = "Video",
                type = ClipType.VIDEO_SAMPLE,
                mediaUri = uri,
                startTimeMs = 0L,
                durationMs = 4000L,
                effects = listOf(
                    VideoEffect(
                        type = kernel.toLegacyEffectType(),
                        kernel = kernel,
                        isEnabled = true,
                        intensity = 0.75f
                    )
                )
            )
            val project = Project(
                id = "proj_${kernel.name}",
                title = "FX Test",
                durationMs = 5000L,
                tracks = listOf(Track(id = "track_v1", name = "Main Video", type = TrackType.MAIN_VIDEO, clips = listOf(clip)))
            )
            val layer = pipeline.buildFramePlan(project, currentTimeMs = 500L, selectedClipId = null).layers.single()
            assertTrue("Expected GL base pass enabled for $kernel", layer.isRenderableByGlBasePass)
            assertFalse("Expected hasBitmapPixelEffects=false for $kernel", layer.hasBitmapPixelEffects)
        }
    }

    @Test
    fun realtimeVideoEffectsStayOnZeroCopyGpuShaderAndOnly3dOrCopyBgRequireCpuDecode() {
        val pipeline = HardwareRenderPipeline()
        pipeline.markGlSurfaceState(true)
        val uri = "content://test/pixel_fx_${System.nanoTime()}.mp4"

        val gpuShaderKernels = listOf(
            EffectKernel.GAUSSIAN_BLUR,
            EffectKernel.MOTION_BLUR,
            EffectKernel.RADIAL_BLUR,
            EffectKernel.GLOW,
            EffectKernel.WAVE_WARP,
            EffectKernel.PIXELATE,
            EffectKernel.NEON_EDGES,
            EffectKernel.CHROMATIC_ABERRATION,
            EffectKernel.GLITCH_BLOCK,
            EffectKernel.MIRROR_SPLIT
        )
        for (kernel in gpuShaderKernels) {
            val fx = VideoEffect(
                type = kernel.toLegacyEffectType(),
                kernel = kernel,
                isEnabled = true,
                intensity = 0.8f
            )
            val clip = ClipItem(
                id = "clip_${kernel.name}",
                trackId = "track_v1",
                title = "Video",
                type = ClipType.VIDEO_SAMPLE,
                mediaUri = uri,
                startTimeMs = 0L,
                durationMs = 4000L,
                effects = listOf(fx)
            )
            val project = Project(
                id = "proj_${kernel.name}",
                title = "FX Test",
                durationMs = 5000L,
                tracks = listOf(Track(id = "track_v1", name = "Main Video", type = TrackType.MAIN_VIDEO, clips = listOf(clip)))
            )
            val layer = pipeline.buildFramePlan(project, currentTimeMs = 500L, selectedClipId = null).layers.single()
            assertTrue("Expected GL base pass enabled for $kernel", layer.isRenderableByGlBasePass)
            assertFalse("Expected zero-copy GL shader (no CPU decode) for $kernel", layer.hasBitmapPixelEffects)

            val mod = EffectCompositor.evaluateClipModulation(
                effects = listOf(fx),
                clipLocalMs = 500L,
                globalTimeMs = 500L,
                canvasW = 1080f,
                canvasH = 1920f,
                scaleRef = 1f
            )
            val gpuParams = com.kidgamer0022.VEXORA1.pro.engine.gpu.GpuEffectParams.fromModulation(
                mod = mod,
                quadW = 540f,
                quadH = 960f,
                timeMs = 500L
            )
            assertTrue("Expected active GpuEffectParams for $kernel", gpuParams.isActive)
            assertTrue("blurRadiusUv finite for $kernel", gpuParams.blurRadiusUv.isFinite())
            assertTrue("rgbSplitUvX finite for $kernel", gpuParams.rgbSplitUvX.isFinite())
            assertTrue("pixelateCols finite for $kernel", gpuParams.pixelateCols.isFinite())
            assertTrue("waveAmp finite for $kernel", gpuParams.waveAmp.isFinite())
            assertTrue("edgeStrength finite for $kernel", gpuParams.edgeStrength.isFinite())
            assertTrue("motionDxUv finite for $kernel", gpuParams.motionDxUv.isFinite())
            assertTrue("radialZoomStrength finite for $kernel", gpuParams.radialZoomStrength.isFinite())
            assertTrue("glitchAmount finite for $kernel", gpuParams.glitchAmount.isFinite())
        }

        val cpuOnlyKernels = listOf(
            EffectKernel.DEPTH_3D_EXTRUDE,
            EffectKernel.COPY_BACKGROUND
        )
        for (kernel in cpuOnlyKernels) {
            val clip = ClipItem(
                id = "clip_${kernel.name}",
                trackId = "track_v1",
                title = "Video",
                type = ClipType.VIDEO_SAMPLE,
                mediaUri = uri,
                startTimeMs = 0L,
                durationMs = 4000L,
                effects = listOf(
                    VideoEffect(
                        type = kernel.toLegacyEffectType(),
                        kernel = kernel,
                        isEnabled = true,
                        intensity = 0.8f
                    )
                )
            )
            val project = Project(
                id = "proj_${kernel.name}",
                title = "FX Test",
                durationMs = 5000L,
                tracks = listOf(Track(id = "track_v1", name = "Main Video", type = TrackType.MAIN_VIDEO, clips = listOf(clip)))
            )
            val layer = pipeline.buildFramePlan(project, currentTimeMs = 500L, selectedClipId = null).layers.single()
            assertTrue("Expected GL base pass fallback enabled for $kernel", layer.isRenderableByGlBasePass)
            assertTrue("Expected hasBitmapPixelEffects=true for $kernel", layer.hasBitmapPixelEffects)
        }
    }

    @Test
    fun resolveDirectPathHandlesFileUrisAndBarePathsOnly() {
        assertEquals(
            "/storage/emulated/0/DCIM/sample.mp4",
            SequentialVideoDecoder.resolveDirectPath("file:///storage/emulated/0/DCIM/sample.mp4")
        )
        assertEquals(
            "/storage/emulated/0/Movies/raw.mp4",
            SequentialVideoDecoder.resolveDirectPath("/storage/emulated/0/Movies/raw.mp4")
        )
        assertNull(SequentialVideoDecoder.resolveDirectPath("content://media/external/video/media/42"))
        assertNull(SequentialVideoDecoder.resolveDirectPath(""))
    }

    @Test
    fun evaluateClipModulationProducesFiniteValuesForAllEffectKernels() {
        for (kernel in EffectKernel.entries) {
            val fx = VideoEffect(
                type = kernel.toLegacyEffectType(),
                kernel = kernel,
                isEnabled = true,
                intensity = 0.85f,
                speed = 1.2f,
                paramA = 0.7f,
                paramB = 0.4f,
                paramC = 0.6f
            )
            val mod = EffectCompositor.evaluateClipModulation(
                effects = listOf(fx),
                clipLocalMs = 650L,
                globalTimeMs = 1250L,
                canvasW = 1080f,
                canvasH = 1920f,
                scaleRef = 1f
            )
            assertTrue("offsetX not finite for $kernel", mod.offsetX.isFinite())
            assertTrue("offsetY not finite for $kernel", mod.offsetY.isFinite())
            assertTrue("scaleXMult not finite for $kernel", mod.scaleXMult.isFinite())
            assertTrue("scaleYMult not finite for $kernel", mod.scaleYMult.isFinite())
            assertTrue("rotationDeg not finite for $kernel", mod.rotationDeg.isFinite())
            assertTrue("skewXDeg not finite for $kernel", mod.skewXDeg.isFinite())
            assertTrue("blurPassRadiusPx not finite for $kernel", mod.blurPassRadiusPx.isFinite())
            assertTrue("bloomIntensity not finite for $kernel", mod.bloomIntensity.isFinite())
            assertTrue("motionBlurDistancePx not finite for $kernel", mod.motionBlurDistancePx.isFinite())
            assertTrue("radialBlurZoomStrength not finite for $kernel", mod.radialBlurZoomStrength.isFinite())
            assertTrue("rgbSplitPx not finite for $kernel", mod.rgbSplitPx.isFinite())
            assertTrue("pixelateBlockPx not finite for $kernel", mod.pixelateBlockPx.isFinite())
            mod.combinedColorMatrix?.forEachIndexed { idx, value ->
                assertTrue("colorMatrix[$idx] not finite for $kernel", value.isFinite())
            }
        }
    }
}
