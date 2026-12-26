package com.zenkai.editor.core.decode

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class DecodePath {
    HARDWARE,
    SOFTWARE_FALLBACK,
    UNSUPPORTED,
}

/**
 * Resolves hardware/software MediaCodec availability and extracts scaled filmstrip thumbnails.
 */
object MediaDecodeEngine {

    fun resolveDecodePath(mimeType: String): DecodePath {
        val codecs = runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        }.getOrNull() ?: return DecodePath.UNSUPPORTED

        var hasSw = false
        for (info in codecs) {
            if (info.isEncoder) continue
            if (!info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }) continue
            val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                val n = info.name.lowercase()
                !n.startsWith("omx.google.") && !n.startsWith("c2.android.")
            }
            if (isHw) return DecodePath.HARDWARE
            hasSw = true
        }
        return if (hasSw) DecodePath.SOFTWARE_FALLBACK else DecodePath.UNSUPPORTED
    }

    suspend fun extractThumbnail(
        context: Context,
        uri: Uri,
        timeMs: Long,
        maxWidth: Int = 240,
        maxHeight: Int = 135,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val timeUs = timeMs.coerceAtLeast(0L) * 1000L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    maxWidth,
                    maxHeight,
                )
            } else {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
