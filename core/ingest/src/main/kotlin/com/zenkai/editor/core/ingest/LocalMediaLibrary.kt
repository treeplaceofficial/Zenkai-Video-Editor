package com.zenkai.editor.core.ingest

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import com.zenkai.editor.core.media.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalMediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val bucketName: String,
    val artist: String = "",
    val mediaType: MediaType,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
) {
    val isZenkaiRecording: Boolean
        get() = bucketName.contains("zenkai", ignoreCase = true) ||
            displayName.contains("zenkai", ignoreCase = true)
}

/**
 * Fast, offline-first on-device MediaStore scanner for Zenkai's built-in Media & Audio Browser.
 * Reads Content URIs non-destructively without copying or modifying user files.
 */
class LocalMediaLibrary(private val context: Context) {

    suspend fun loadVisualMedia(limit: Int = 200): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val videos = queryVideos(limit)
        val images = queryImages(limit)
        (videos + images).sortedByDescending { it.dateAddedSec }
    }

    suspend fun loadAudioMedia(limit: Int = 200): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<LocalMediaItem>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.DURATION} > 0",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val bucketCol = cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty() else ""
                    val artist = if (rawArtist == "<unknown>") "" else rawArtist
                    results += LocalMediaItem(
                        id = id,
                        uri = uri,
                        displayName = cursor.getString(nameCol) ?: "Audio_$id",
                        bucketName = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else "Audio",
                        artist = artist,
                        mediaType = MediaType.AUDIO,
                        durationMs = cursor.getLong(durCol).coerceAtLeast(1000L),
                        sizeBytes = cursor.getLong(sizeCol),
                        dateAddedSec = cursor.getLong(dateCol),
                    )
                }
            }
        }
        results
    }

    suspend fun loadThumbnail(item: LocalMediaItem, width: Int = 220, height: Int = 160): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(item.uri, Size(width, height), null)
                } else {
                    @Suppress("DEPRECATION")
                    when (item.mediaType) {
                        MediaType.VIDEO -> MediaStore.Video.Thumbnails.getThumbnail(
                            context.contentResolver,
                            item.id,
                            MediaStore.Video.Thumbnails.MINI_KIND,
                            null,
                        )
                        MediaType.IMAGE -> MediaStore.Images.Thumbnails.getThumbnail(
                            context.contentResolver,
                            item.id,
                            MediaStore.Images.Thumbnails.MINI_KIND,
                            null,
                        )
                        else -> null
                    }
                }
            }.getOrNull()
        }

    private fun queryVideos(limit: Int): List<LocalMediaItem> {
        val results = mutableListOf<LocalMediaItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)

                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    results += LocalMediaItem(
                        id = id,
                        uri = uri,
                        displayName = cursor.getString(nameCol) ?: "Video_$id",
                        bucketName = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else "Videos",
                        mediaType = MediaType.VIDEO,
                        durationMs = cursor.getLong(durCol).coerceAtLeast(1000L),
                        sizeBytes = cursor.getLong(sizeCol),
                        dateAddedSec = cursor.getLong(dateCol),
                    )
                }
            }
        }
        return results
    }

    private fun queryImages(limit: Int): List<LocalMediaItem> {
        val results = mutableListOf<LocalMediaItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    results += LocalMediaItem(
                        id = id,
                        uri = uri,
                        displayName = cursor.getString(nameCol) ?: "Image_$id",
                        bucketName = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else "Images",
                        mediaType = MediaType.IMAGE,
                        durationMs = 4_000L,
                        sizeBytes = cursor.getLong(sizeCol),
                        dateAddedSec = cursor.getLong(dateCol),
                    )
                }
            }
        }
        return results
    }
}
