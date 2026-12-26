package com.zenkai.editor.core.ingest

import android.content.Context
import android.content.Intent
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.zenkai.editor.core.media.AudioTrackInfo
import com.zenkai.editor.core.media.ColorStandard
import com.zenkai.editor.core.media.MediaInfo
import com.zenkai.editor.core.media.MediaType
import com.zenkai.editor.core.media.VideoTrackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Non-destructive media importer. Reads metadata directly from Android Content URIs
 * without modifying, copying, or re-encoding original user files.
 */
class AndroidMediaImporter(private val context: Context) {

    suspend fun inspect(uri: Uri): Result<MediaInfo> = withContext(Dispatchers.IO) {
        runCatching {
            takePersistableReadPermissionIfPossible(uri)

            val containerMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val (displayName, fileSize) = queryDisplayNameAndSize(uri)
            val mediaType = classifyMediaType(containerMime, displayName)

            if (mediaType == MediaType.IMAGE) {
                return@runCatching MediaInfo(
                    uri = uri.toString(),
                    displayName = displayName,
                    mediaType = MediaType.IMAGE,
                    containerMimeType = containerMime,
                    durationMs = 5_000L,
                    fileSizeBytes = fileSize,
                )
            }

            var durationMs = 0L
            var rotationDegrees = 0
            var fallbackWidth = 0
            var fallbackHeight = 0

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                rotationDegrees = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
                fallbackWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                fallbackHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
            } finally {
                runCatching { retriever.release() }
            }

            var videoTrack: VideoTrackInfo? = null
            var audioTrack: AudioTrackInfo? = null

            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("video/") && videoTrack == null) {
                        val width = format.getIntOrDefault(MediaFormat.KEY_WIDTH, fallbackWidth)
                        val height = format.getIntOrDefault(MediaFormat.KEY_HEIGHT, fallbackHeight)
                        val fps = readFrameRate(format)
                        val bitrate = format.getIntOrDefault(MediaFormat.KEY_BIT_RATE, 0).toLong()
                        val colorStandard = readColorStandard(format)
                        val bitDepth = if (colorStandard == ColorStandard.HDR_BT2020_PQ ||
                            colorStandard == ColorStandard.HDR_BT2020_HLG
                        ) 10 else 8
                        val trackDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                            format.getLong(MediaFormat.KEY_DURATION) / 1000L
                        } else {
                            0L
                        }
                        if (durationMs <= 0L) durationMs = trackDurationMs
                        videoTrack = VideoTrackInfo(
                            mimeType = mime,
                            width = width,
                            height = height,
                            frameRate = fps,
                            rotationDegrees = rotationDegrees,
                            bitRateBps = bitrate,
                            bitDepth = bitDepth,
                            colorStandard = colorStandard,
                        )
                    } else if (mime.startsWith("audio/") && audioTrack == null) {
                        val sampleRate = format.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 48_000)
                        val channels = format.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
                        val bitrate = format.getIntOrDefault(MediaFormat.KEY_BIT_RATE, 0).toLong()
                        val trackDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                            format.getLong(MediaFormat.KEY_DURATION) / 1000L
                        } else {
                            0L
                        }
                        if (durationMs <= 0L) durationMs = trackDurationMs
                        audioTrack = AudioTrackInfo(
                            mimeType = mime,
                            sampleRateHz = sampleRate,
                            channelCount = channels,
                            bitRateBps = bitrate,
                        )
                    }
                }
            } finally {
                runCatching { extractor.release() }
            }

            require(durationMs > 0L) { "Unable to read valid media duration for $displayName" }

            val resolvedType = when {
                videoTrack != null -> MediaType.VIDEO
                audioTrack != null -> MediaType.AUDIO
                else -> mediaType
            }

            MediaInfo(
                uri = uri.toString(),
                displayName = displayName,
                mediaType = resolvedType,
                containerMimeType = containerMime,
                durationMs = durationMs,
                fileSizeBytes = fileSize,
                videoTrack = videoTrack,
                audioTrack = audioTrack,
            )
        }
    }

    fun isUriAccessible(uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    private fun takePersistableReadPermissionIfPossible(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Media"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { name = it }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private fun classifyMediaType(mime: String, name: String): MediaType = when {
        mime.startsWith("video/") -> MediaType.VIDEO
        mime.startsWith("audio/") -> MediaType.AUDIO
        mime.startsWith("image/") -> MediaType.IMAGE
        name.endsWith(".srt", true) || name.endsWith(".ass", true) || name.endsWith(".vtt", true) -> MediaType.SUBTITLE
        else -> MediaType.UNKNOWN
    }

    private fun readFrameRate(format: MediaFormat): Double {
        if (!format.containsKey(MediaFormat.KEY_FRAME_RATE)) return 30.0
        return runCatching { format.getInteger(MediaFormat.KEY_FRAME_RATE).toDouble() }
            .recoverCatching { format.getFloat(MediaFormat.KEY_FRAME_RATE).toDouble() }
            .getOrDefault(30.0)
            .takeIf { it > 0.0 } ?: 30.0
    }

    private fun readColorStandard(format: MediaFormat): ColorStandard {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return ColorStandard.SDR_BT709
        val standard = format.getIntOrDefault(MediaFormat.KEY_COLOR_STANDARD, -1)
        val transfer = format.getIntOrDefault(MediaFormat.KEY_COLOR_TRANSFER, -1)
        return when {
            standard == MediaFormat.COLOR_STANDARD_BT2020 &&
                transfer == MediaFormat.COLOR_TRANSFER_ST2084 -> ColorStandard.HDR_BT2020_PQ
            standard == MediaFormat.COLOR_STANDARD_BT2020 &&
                transfer == MediaFormat.COLOR_TRANSFER_HLG -> ColorStandard.HDR_BT2020_HLG
            standard == MediaFormat.COLOR_STANDARD_BT709 -> ColorStandard.SDR_BT709
            standard == MediaFormat.COLOR_STANDARD_BT601_NTSC ||
                standard == MediaFormat.COLOR_STANDARD_BT601_PAL -> ColorStandard.SDR_BT601
            else -> ColorStandard.UNKNOWN
        }
    }

    private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(default) else default
}
