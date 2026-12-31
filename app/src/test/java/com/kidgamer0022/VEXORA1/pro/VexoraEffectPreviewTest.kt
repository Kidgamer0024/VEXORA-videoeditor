package com.kidgamer0022.VEXORA1.pro

import android.graphics.Bitmap
import com.kidgamer0022.VEXORA1.pro.engine.gpu.GpuTexturePool
import com.kidgamer0022.VEXORA1.pro.engine.gpu.HardwareRenderPipeline
import com.kidgamer0022.VEXORA1.pro.engine.gpu.PreviewRenderScale
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.EffectType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraEffectPreviewTest {

    @Test
    fun videoClipWithEffectSwitchesOffGlBasePassAndResolvesHalfScalePlaybackFrame() {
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
        assertTrue(planNoFx.layers.single().isRenderableByGlBasePass)

        val fxClip = cleanClip.copy(
            effects = listOf(VideoEffect(type = EffectType.GLOW, isEnabled = true, intensity = 0.7f))
        )
        val projectWithFx = projectWithoutFx.copy(
            tracks = listOf(Track(id = "track_v1", name = "Main Video", type = TrackType.MAIN_VIDEO, clips = listOf(fxClip)))
        )
        val planWithFx = pipeline.buildFramePlan(projectWithFx, currentTimeMs = 500L, selectedClipId = "clip_fx_test")
        assertFalse(planWithFx.layers.single().isRenderableByGlBasePass)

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
}
