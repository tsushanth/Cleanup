package com.kreativekoala.cleanup.domain.service

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import com.kreativekoala.cleanup.AppFailures
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.kreativekoala.cleanup.data.model.CompressionQuality
import com.kreativekoala.cleanup.data.model.VideoAsset
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CompressionResult(
    val success: Boolean,
    val originalSize: Long,
    val compressedSize: Long,
    val savedBytes: Long,
    val outputUri: Uri?,
    val error: String? = null
) {
    val savingsPercentage: Double
        get() = if (originalSize > 0) savedBytes.toDouble() / originalSize * 100 else 0.0
}

/**
 * Port of iOS VideoCompressionService using Media3 Transformer.
 * Unlike iOS, the original is never touched: the smaller copy is saved next to it in Movies/SmartSpace.
 */
@OptIn(UnstableApi::class)
@Singleton
class VideoCompressionService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver get() = context.contentResolver

    fun estimateCompressedSize(originalSize: Long, quality: CompressionQuality): Long =
        CompressionPlan.estimatedSize(originalSize, quality)

    fun estimateSavings(originalSize: Long, quality: CompressionQuality): Long {
        return originalSize - estimateCompressedSize(originalSize, quality)
    }

    /**
     * Compress [video] and save the smaller copy to the media library. The original is only read.
     *
     * @return success with the saved copy's uri only when a smaller copy is really in the library
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun compressAndSave(
        video: VideoAsset,
        quality: CompressionQuality,
        onProgress: (Float) -> Unit = {}
    ): CompressionResult {
        val outputDir = File(context.cacheDir, "compressed_videos")
        outputDir.mkdirs()
        val tempFile = File(outputDir, "${UUID.randomUUID()}.mp4")
        return try {
            transcode(video, quality, tempFile, onProgress)
            val compressedSize = tempFile.length()
            if (!CompressionPlan.isWorthSaving(video.fileSize, compressedSize)) {
                failure(video, "not smaller than the original")
            } else {
                // Finish the copy even if the screen is closed meanwhile, so no half-written entry stays behind.
                val savedUri = withContext(NonCancellable + Dispatchers.IO) {
                    saveToMovies(tempFile, CompressionPlan.copyName(video.displayName))
                }
                if (savedUri == null) {
                    failure(video, "could not save the copy")
                } else {
                    CompressionResult(
                        success = true,
                        originalSize = video.fileSize,
                        compressedSize = compressedSize,
                        savedBytes = video.fileSize - compressedSize,
                        outputUri = savedUri
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Compression failed", e)
            AppFailures.report("Compress video", e)
            failure(video, e.message)
        } finally {
            tempFile.delete()
        }
    }

    private fun failure(video: VideoAsset, error: String?) = CompressionResult(
        success = false,
        originalSize = video.fileSize,
        compressedSize = 0,
        savedBytes = 0,
        outputUri = null,
        error = error
    ).also { Log.i(TAG, "No copy saved: $error") }

    private data class SourceInfo(val width: Int, val height: Int, val durationMs: Long)

    /** Size as displayed (rotation applied) and duration. */
    private fun readSourceInfo(uri: Uri): SourceInfo {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            fun number(key: Int) = retriever.extractMetadata(key)?.toLongOrNull() ?: 0L
            val width = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toInt()
            val height = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toInt()
            val sideways = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0L
            return SourceInfo(
                width = if (sideways) height else width,
                height = if (sideways) width else height,
                durationMs = number(MediaMetadataRetriever.METADATA_KEY_DURATION)
            )
        } finally {
            retriever.release()
        }
    }

    /**
     * Re-encode into [outputFile]. A target bitrate is always requested: without it Media3 copies an H.264 stream
     * unchanged and nothing gets smaller.
     */
    private suspend fun transcode(
        video: VideoAsset,
        quality: CompressionQuality,
        outputFile: File,
        onProgress: (Float) -> Unit
    ) {
        val info = withContext(Dispatchers.IO) { readSourceInfo(video.uri) }
        val bitrate = CompressionPlan.videoBitrate(video.fileSize, info.durationMs, quality)
        val effects = CompressionPlan.scaledHeight(info.width, info.height, quality)
            ?.let { Effects(emptyList(), listOf(Presentation.createForHeight(it))) }
            ?: Effects.EMPTY
        val item = EditedMediaItem.Builder(MediaItem.fromUri(video.uri))
            .setEffects(effects)
            .build()

        withContext(Dispatchers.Main) {
            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build())
                .build()
            var transformer: Transformer? = null
            val progress = launch {
                val holder = ProgressHolder()
                while (true) {
                    delay(300)
                    if (transformer?.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(holder.progress / 100f)
                    }
                }
            }
            try {
                suspendCancellableCoroutine { continuation ->
                    val created = Transformer.Builder(context)
                        .setVideoMimeType("video/avc")
                        .setEncoderFactory(encoderFactory)
                        .addListener(object : Transformer.Listener {
                            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                continuation.resume(Unit)
                            }

                            override fun onError(
                                composition: Composition,
                                exportResult: ExportResult,
                                exportException: ExportException
                            ) {
                                continuation.resumeWithException(exportException)
                            }
                        })
                        .build()
                    transformer = created
                    continuation.invokeOnCancellation { created.cancel() }
                    created.start(item, outputFile.absolutePath)
                }
            } finally {
                progress.cancel()
            }
        }
    }

    /** Adds a new video under Movies/SmartSpace. Needs no permission on Android 10+ and cannot overwrite a file. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToMovies(file: File, displayName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SmartSpace")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        var uri: Uri? = null
        var published = false
        try {
            uri = contentResolver.insert(collection, values) ?: return null
            val written = contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            if (written != file.length()) return null
            val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            published = contentResolver.update(uri, done, null, null) == 1
            return uri.takeIf { published }
        } catch (e: Exception) {
            Log.w(TAG, "Saving the compressed copy failed", e)
            return null
        } finally {
            // Only ever removes the unfinished entry inserted above.
            if (!published) uri?.let { runCatching { contentResolver.delete(it, null, null) } }
        }
    }

    /**
     * Delete video assets via SAF or MediaStore.
     */
    suspend fun deleteVideos(videos: List<VideoAsset>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        for (video in videos) {
            try {
                if (DocumentsContract.deleteDocument(contentResolver, video.uri)) {
                    deleted++
                }
            } catch (_: Exception) {
                try {
                    contentResolver.delete(video.uri, null, null)
                    deleted++
                } catch (_: SecurityException) {}
            }
        }
        deleted
    }

    private companion object {
        const val TAG = "VideoCompression"
    }
}
