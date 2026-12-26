package com.zenkai.editor.core.render

import android.content.ContentValues
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.timeline.TrackType
import java.io.File
import java.io.FileInputStream

enum class ExportResolution(val label: String, val height: Int) {
    HD_720P("720p", 720),
    FHD_1080P("1080p", 1080),
    QHD_1440P("1440p", 1440),
    UHD_4K("4K", 2160),
}

enum class ExportVideoCodec(val label: String, val mimeType: String) {
    H264("H.264 / AVC", MimeTypes.VIDEO_H264),
    H265("H.265 / HEVC", MimeTypes.VIDEO_H265),
}

data class ExportConfig(
    val outputName: String,
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val codec: ExportVideoCodec = ExportVideoCodec.H264,
    val frameRate: Int = 30,
) {
    fun sanitizedFileName(): String {
        val base = outputName
            .trim()
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .ifBlank { "Zenkai_Export" }
        return if (base.endsWith(".mp4", ignoreCase = true)) base else "$base.mp4"
    }
}

data class ExportVerification(
    val isValid: Boolean,
    val durationMs: Long,
    val hasVideoTrack: Boolean,
    val hasAudioTrack: Boolean,
    val fileSizeBytes: Long,
    val failureReason: String? = null,
)

sealed interface ExportStatus {
    data object Idle : ExportStatus
    data class Running(val progressPercent: Int) : ExportStatus
    data class Completed(
        val publishedUri: Uri,
        val displayName: String,
        val verification: ExportVerification,
    ) : ExportStatus

    data class Failed(val reason: String) : ExportStatus
}

/**
 * Hardware-accelerated export engine backed by AndroidX Media3 Transformer.
 * Always exports from original source assets (never proxies), renders into a private temporary file,
 * verifies container/duration/tracks, and only then publishes to Android MediaStore.
 */
class AndroidRenderEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var activeTempFile: File? = null
    private var progressRunnable: Runnable? = null

    @OptIn(UnstableApi::class)
    fun startExport(
        project: ZenkaiProject,
        config: ExportConfig,
        onStatus: (ExportStatus) -> Unit,
    ) {
        val primaryVideoTrack = project.timeline.tracks.firstOrNull { it.type == TrackType.VIDEO }
        val clips = primaryVideoTrack?.clips?.sortedBy { it.timelineStartMs }.orEmpty()
        if (clips.isEmpty()) {
            onStatus(ExportStatus.Failed("Timeline has no video clips to export."))
            return
        }

        val editedItems = mutableListOf<EditedMediaItem>()
        for (clip in clips) {
            val asset = project.findAsset(clip.assetId)
            if (asset == null || asset.isMissing) {
                onStatus(ExportStatus.Failed("Missing source media for clip '${clip.label}'. Relink before exporting."))
                return
            }
            val mediaItem = MediaItem.Builder()
                .setUri(asset.info.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.sourceStartMs)
                        .setEndPositionMs(clip.sourceEndMs)
                        .build(),
                )
                .build()

            val videoEffects = listOf(
                Presentation.createForHeight(config.resolution.height),
            )
            val editedItem = EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(clip.isMuted || clip.volume <= 0f)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
            editedItems += editedItem
        }

        val tempDir = File(context.cacheDir, "exports_in_progress").apply { mkdirs() }
        val tempFile = File(tempDir, "export_${System.currentTimeMillis()}.mp4")
        activeTempFile = tempFile

        val sequence = EditedMediaItemSequence.Builder(editedItems).build()
        val composition = Composition.Builder(listOf(sequence)).build()

        val transformer = Transformer.Builder(context.applicationContext)
            .setVideoMimeType(config.codec.mimeType)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(
                object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopProgressPolling()
                        activeTransformer = null
                        val verification = verifyExportFile(tempFile)
                        if (!verification.isValid) {
                            tempFile.delete()
                            onStatus(
                                ExportStatus.Failed(
                                    verification.failureReason ?: "Exported file failed integrity verification.",
                                ),
                            )
                            return
                        }
                        val published = publishToMediaStore(tempFile, config.sanitizedFileName())
                        tempFile.delete()
                        if (published != null) {
                            onStatus(
                                ExportStatus.Completed(
                                    publishedUri = published,
                                    displayName = config.sanitizedFileName(),
                                    verification = verification,
                                ),
                            )
                        } else {
                            onStatus(ExportStatus.Failed("Export succeeded, but publishing to MediaStore failed."))
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        stopProgressPolling()
                        activeTransformer = null
                        tempFile.delete()
                        onStatus(
                            ExportStatus.Failed(
                                exportException.localizedMessage
                                    ?: "MediaCodec export error (${exportException.errorCodeName})",
                            ),
                        )
                    }
                },
            )
            .build()

        activeTransformer = transformer
        onStatus(ExportStatus.Running(0))
        transformer.start(composition, tempFile.absolutePath)
        startProgressPolling(transformer, onStatus)
    }

    @OptIn(UnstableApi::class)
    fun cancelExport() {
        stopProgressPolling()
        activeTransformer?.cancel()
        activeTransformer = null
        activeTempFile?.delete()
        activeTempFile = null
    }

    @OptIn(UnstableApi::class)
    private fun startProgressPolling(transformer: Transformer, onStatus: (ExportStatus) -> Unit) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                if (activeTransformer !== transformer) return
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onStatus(ExportStatus.Running(holder.progress.coerceIn(0, 100)))
                }
                mainHandler.postDelayed(this, 250L)
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun verifyExportFile(file: File): ExportVerification {
        if (!file.exists() || file.length() <= 0L) {
            return ExportVerification(
                isValid = false,
                durationMs = 0L,
                hasVideoTrack = false,
                hasAudioTrack = false,
                fileSizeBytes = 0L,
                failureReason = "Output file is empty or missing.",
            )
        }

        var hasVideo = false
        var hasAudio = false
        var durationMs = 0L

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) hasVideo = true
                if (mime.startsWith("audio/")) hasAudio = true
            }
        } catch (e: Exception) {
            return ExportVerification(
                isValid = false,
                durationMs = 0L,
                hasVideoTrack = false,
                hasAudioTrack = false,
                fileSizeBytes = file.length(),
                failureReason = "Output container unreadable: ${e.localizedMessage}",
            )
        } finally {
            runCatching { extractor.release() }
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            durationMs = 0L
        } finally {
            runCatching { retriever.release() }
        }

        val valid = hasVideo && durationMs > 0L
        return ExportVerification(
            isValid = valid,
            durationMs = durationMs,
            hasVideoTrack = hasVideo,
            hasAudioTrack = hasAudio,
            fileSizeBytes = file.length(),
            failureReason = if (valid) null else "Verified container missing valid video stream or duration.",
        )
    }

    private fun publishToMediaStore(sourceFile: File, displayName: String): Uri? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Zenkai")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            } ?: return null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val ready = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, ready, null, null)
            }
            uri
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }
}
