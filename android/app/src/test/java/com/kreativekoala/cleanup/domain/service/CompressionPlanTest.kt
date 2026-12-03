package com.kreativekoala.cleanup.domain.service

import android.net.Uri
import com.kreativekoala.cleanup.data.model.CompressionQuality
import com.kreativekoala.cleanup.data.model.VideoAsset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CompressionPlanTest {

    private fun video(id: Long) = VideoAsset(
        id = id, uri = Uri.parse("content://videos/$id"), dateAdded = 0, fileSize = 50_000_000,
        duration = 20_000, width = 1920, height = 1080, displayName = "clip$id.mp4", mimeType = "video/mp4"
    )

    private fun saved(video: VideoAsset) =
        CompressionResult(true, video.fileSize, 20_000_000, 30_000_000, Uri.parse("content://saved/${video.id}"))

    private fun notSaved(video: VideoAsset) = CompressionResult(false, video.fileSize, 0, 0, null, "no")

    @Test fun usageIsRecordedOnlyForCopiesThatWereSaved() = runTest {
        var usage = 0
        val summary = runCompressionBatch(listOf(video(1), video(2), video(3)), { _, v ->
            if (v.id == 2L) notSaved(v) else saved(v)
        }) { usage++ }
        assertEquals(2, usage)
        assertEquals(CompressionSummary(saved = 2, notSaved = 1, savedBytes = 60_000_000), summary)
    }

    @Test fun nothingSavedRecordsNothing() = runTest {
        var usage = 0
        runCompressionBatch(listOf(video(1)), { _, v -> notSaved(v) }) { usage++ }
        runCompressionBatch(listOf(video(1)), { _, v -> saved(v).copy(outputUri = null) }) { usage++ }
        assertEquals(0, usage)
    }

    @Test fun estimateMatchesThePercentOnTheQualityOption() {
        assertEquals(700L, CompressionPlan.estimatedSize(1000, CompressionQuality.HIGH))
        assertEquals(500L, CompressionPlan.estimatedSize(1000, CompressionQuality.MEDIUM))
        assertEquals(300L, CompressionPlan.estimatedSize(1000, CompressionQuality.LOW))
    }

    @Test fun bitrateAimsAtTheEstimateAndHasAFloor() {
        // 50 MB over 20 s is 20 Mbit/s; half of that, less the audio track.
        assertEquals(9_872_000, CompressionPlan.videoBitrate(50_000_000, 20_000, CompressionQuality.MEDIUM))
        assertEquals(250_000, CompressionPlan.videoBitrate(100_000, 20_000, CompressionQuality.LOW))
    }

    @Test fun scalesTheShortSideDownAndNeverUp() {
        assertEquals(720, CompressionPlan.scaledHeight(1920, 1080, CompressionQuality.MEDIUM))
        assertEquals(1280, CompressionPlan.scaledHeight(1080, 1920, CompressionQuality.MEDIUM))
        assertNull(CompressionPlan.scaledHeight(1920, 1080, CompressionQuality.HIGH))
        assertNull(CompressionPlan.scaledHeight(640, 360, CompressionQuality.LOW))
    }

    @Test fun aCopyThatBarelyShrinksIsNotKept() {
        assertTrue(CompressionPlan.isWorthSaving(1000, 900))
        assertFalse(CompressionPlan.isWorthSaving(1000, 999))
        assertFalse(CompressionPlan.isWorthSaving(1000, 0))
        assertFalse(CompressionPlan.isWorthSaving(0, 10))
    }

    @Test fun theCopyNeverTakesTheOriginalsName() {
        assertEquals("holiday.2025_compressed.mp4", CompressionPlan.copyName("holiday.2025.mov"))
        assertEquals("video_compressed.mp4", CompressionPlan.copyName(""))
    }
}
