package com.kreativekoala.cleanup.domain.service

import com.kreativekoala.cleanup.data.model.CompressionQuality
import com.kreativekoala.cleanup.data.model.VideoAsset
import kotlin.math.min
import kotlin.math.roundToInt

/** The decisions behind video compression, free of Android types so they can be unit tested. */
object CompressionPlan {
    private const val AUDIO_BITRATE = 128_000L
    private const val MIN_VIDEO_BITRATE = 250_000L

    /** A copy that is not at least this much smaller than its original is not worth the extra storage. */
    private const val MIN_SAVING_PERCENT = 10

    fun estimatedSize(originalSize: Long, quality: CompressionQuality): Long =
        originalSize * (100 - quality.estimatedReductionPercent) / 100

    /** Video bitrate that brings a file of [originalSize] bytes close to the reduction the quality option promises. */
    fun videoBitrate(originalSize: Long, durationMs: Long, quality: CompressionQuality): Int {
        require(durationMs > 0)
        val total = estimatedSize(originalSize, quality) * 8_000 / durationMs
        return (total - AUDIO_BITRATE).coerceIn(MIN_VIDEO_BITRATE, Int.MAX_VALUE.toLong()).toInt()
    }

    /** Output height that brings the short side down to the quality's resolution, or null to keep the size (never upscale). */
    fun scaledHeight(width: Int, height: Int, quality: CompressionQuality): Int? {
        val shortSide = min(width, height)
        if (shortSide <= quality.resolution) return null
        return (height * quality.resolution.toDouble() / shortSide / 2).roundToInt() * 2
    }

    fun isWorthSaving(originalSize: Long, compressedSize: Long): Boolean =
        compressedSize > 0 && compressedSize <= originalSize * (100 - MIN_SAVING_PERCENT) / 100

    fun copyName(originalName: String): String =
        originalName.substringBeforeLast('.').ifBlank { "video" } + "_compressed.mp4"
}

data class CompressionSummary(val saved: Int, val notSaved: Int, val savedBytes: Long)

/** Compresses each video in turn. [onSaved] runs once for every copy that really reached the media library. */
suspend fun runCompressionBatch(
    videos: List<VideoAsset>,
    compressAndSave: suspend (Int, VideoAsset) -> CompressionResult,
    onSaved: () -> Unit
): CompressionSummary {
    var saved = 0
    var savedBytes = 0L
    videos.forEachIndexed { index, video ->
        val result = compressAndSave(index, video)
        if (result.success && result.outputUri != null) {
            saved++
            savedBytes += result.savedBytes
            onSaved()
        }
    }
    return CompressionSummary(saved, videos.size - saved, savedBytes)
}
