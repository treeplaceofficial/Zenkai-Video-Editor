package com.zenkai.editor.core.render

import android.content.ContentValues
import android.content.Context
import android.graphics.Typeface
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.ColorPreset
import com.zenkai.editor.core.timeline.TimelineClip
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
 * Supports:
 * - Multi-track composition (primary video sequence + parallel audio/music sequences)
 * - Non-destructive 2D transforms (scale, rotation)
 * - GPU color grading & presets (brightness, contrast, saturation, monochrome/vivid/cinema/warm/cool)
 * - Text overlays baked from TEXT tracks
 * - Clip playback speed adjustments
 * - Post-export container/duration/track verification before atomic MediaStore publishing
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
        val videoClips = primaryVideoTrack?.clips?.sortedBy { it.timelineStartMs }.orEmpty()
        if (videoClips.isEmpty()) {
            onStatus(ExportStatus.Failed("Timeline has no video clips to export."))
            return
        }

        val textClips = project.timeline.tracks
            .filter { it.type == TrackType.TEXT && it.isVisible }
            .flatMap { it.clips }
            .filter { it.isTextClip }

        val videoEditedItems = mutableListOf<EditedMediaItem>()
        for (clip in videoClips) {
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

            val videoEffects = buildVideoEffects(clip, config, textClips)
            val audioProcessors = mutableListOf<AudioProcessor>()

            val effects = if (kotlin.math.abs(clip.speed - 1.0) > 0.01) {
                val speed = clip.speed.toFloat().coerceIn(0.25f, 4.0f)
                val speedProvider = object : SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = speed
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = androidx.media3.common.C.TIME_UNSET
                }
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                audioProcessors += speedPair.first
                Effects(audioProcessors, videoEffects + speedPair.second)
            } else {
                Effects(audioProcessors, videoEffects)
            }

            val editedItem = EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(clip.isMuted || clip.volume <= 0f || primaryVideoTrack?.isMuted == true)
                .setEffects(effects)
                .build()
            videoEditedItems += editedItem
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        sequences += EditedMediaItemSequence.Builder(videoEditedItems).build()

        // Add parallel AUDIO tracks for music/voiceover mixing
        val audioTracks = project.timeline.tracks.filter { it.type == TrackType.AUDIO && !it.isMuted }
        for (audioTrack in audioTracks) {
            val audioClips = audioTrack.clips.sortedBy { it.timelineStartMs }
            if (audioClips.isEmpty()) continue
            val audioItems = audioClips.mapNotNull { clip ->
                if (clip.isMuted || clip.volume <= 0f) return@mapNotNull null
                val asset = project.findAsset(clip.assetId) ?: return@mapNotNull null
                if (asset.isMissing) return@mapNotNull null
                val item = MediaItem.Builder()
                    .setUri(asset.info.uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.sourceStartMs)
                            .setEndPositionMs(clip.sourceEndMs)
                            .build(),
                    )
                    .build()
                EditedMediaItem.Builder(item)
                    .setRemoveVideo(true)
                    .build()
            }
            if (audioItems.isNotEmpty()) {
                sequences += EditedMediaItemSequence.Builder(audioItems).build()
            }
        }

        val tempDir = File(context.cacheDir, "exports_in_progress").apply { mkdirs() }
        val tempFile = File(tempDir, "export_${System.currentTimeMillis()}.mp4")
        activeTempFile = tempFile

        val composition = Composition.Builder(sequences).build()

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
    private fun buildVideoEffects(
        clip: TimelineClip,
        config: ExportConfig,
        textClips: List<TimelineClip>,
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        // 1. Resolution target
        effects += Presentation.createForHeight(config.resolution.height)

        // 2. 2D Transform (scale, flip H/V, rotation)
        if (!clip.transform.isIdentity) {
            effects += ScaleAndRotateTransformation.Builder()
                .setScale(clip.transform.effectiveScaleX, clip.transform.effectiveScaleY)
                .setRotationDegrees(clip.transform.rotationDegrees)
                .build()
        }

        // 3. GPU Color Grade & Preset
        effects += buildColorEffects(clip.colorGrade)

        // 4. Overlapping Text Overlays
        val overlappingText = textClips.filter { tc ->
            tc.timelineEndMs > clip.timelineStartMs && tc.timelineStartMs < clip.timelineEndMs
        }
        if (overlappingText.isNotEmpty()) {
            val overlays = overlappingText.mapNotNull { tc ->
                val cfg = tc.textOverlay ?: return@mapNotNull null
                val spannable = SpannableString(cfg.text).apply {
                    setSpan(ForegroundColorSpan(cfg.colorArgb.toInt()), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(RelativeSizeSpan(1.4f), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                val settings = StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(cfg.offsetX.coerceIn(-0.9f, 0.9f), (-cfg.offsetY).coerceIn(-0.9f, 0.9f))
                    .build()
                TextOverlay.createStaticTextOverlay(spannable, settings) as TextureOverlay
            }
            if (overlays.isNotEmpty()) {
                effects += OverlayEffect(overlays)
            }
        }

        return effects
    }

    @OptIn(UnstableApi::class)
    private fun buildColorEffects(grade: ColorGrade): List<Effect> {
        if (grade.isIdentity) return emptyList()
        val list = mutableListOf<Effect>()
        when (grade.preset) {
            ColorPreset.NONE -> Unit
            ColorPreset.MONOCHROME -> list += RgbFilter.createGrayscaleFilter()
            ColorPreset.VIVID -> {
                list += Contrast(0.15f)
                list += HslAdjustment.Builder().adjustSaturation(28f).build()
            }
            ColorPreset.CINEMA -> {
                list += Contrast(0.22f)
                list += HslAdjustment.Builder().adjustSaturation(-14f).build()
                list += RgbAdjustment.Builder().setRedScale(1.04f).setBlueScale(0.95f).build()
            }
            ColorPreset.WARM -> {
                list += RgbAdjustment.Builder().setRedScale(1.12f).setGreenScale(1.03f).setBlueScale(0.88f).build()
            }
            ColorPreset.COOL -> {
                list += RgbAdjustment.Builder().setRedScale(0.90f).setGreenScale(1.0f).setBlueScale(1.14f).build()
            }
        }
        if (grade.brightness != 0f) {
            list += Brightness(grade.brightness.coerceIn(-0.8f, 0.8f))
        }
        if (grade.contrast != 0f) {
            list += Contrast(grade.contrast.coerceIn(-0.8f, 0.8f))
        }
        if (grade.saturation != 0f) {
            list += HslAdjustment.Builder()
                .adjustSaturation((grade.saturation * 100f).coerceIn(-100f, 100f))
                .build()
        }
        return list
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
