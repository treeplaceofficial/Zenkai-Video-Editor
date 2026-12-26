package com.zenkai.editor.core.project

import com.zenkai.editor.core.media.MediaInfo
import com.zenkai.editor.core.timeline.Timeline
import com.zenkai.editor.core.timeline.TimelineTrack
import com.zenkai.editor.core.timeline.TrackType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
enum class AspectRatioPreset(val label: String, val ratio: Float, val width: Int, val height: Int) {
    RATIO_16_9("16:9", 16f / 9f, 1920, 1080),
    RATIO_9_16("9:16", 9f / 16f, 1080, 1920),
    RATIO_1_1("1:1", 1f, 1080, 1080),
    RATIO_4_5("4:5", 4f / 5f, 1080, 1350),
    RATIO_21_9("21:9", 21f / 9f, 2520, 1080),
}

@Serializable
data class ProjectSettings(
    val width: Int = 1920,
    val height: Int = 1080,
    val frameRate: Double = 30.0,
    val audioSampleRateHz: Int = 48_000,
    val audioChannels: Int = 2,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
    val canvasBackgroundArgb: Long = 0xFF000000L,
    val defaultImageDurationMs: Long = 4_000L,
    val snapEnabled: Boolean = true,
    val masterAudioFadeInMs: Long = 0L,
    val masterAudioFadeOutMs: Long = 0L,
)

@Serializable
data class MediaAsset(
    val id: String,
    val info: MediaInfo,
    val addedAtEpochMs: Long,
    val isMissing: Boolean = false,
)

/**
 * Immutable, versioned non-destructive video editing project.
 * Original media files are referenced by URI inside [assets] and are never modified.
 */
@Serializable
data class ZenkaiProject(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val id: String,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val settings: ProjectSettings = ProjectSettings(),
    val assets: List<MediaAsset> = emptyList(),
    val timeline: Timeline = Timeline(),
    val sourceEcosystemApp: String? = null,
) {
    fun findAsset(assetId: String): MediaAsset? = assets.firstOrNull { it.id == assetId }

    fun relinkAsset(assetId: String, newUri: String, newDisplayName: String? = null): ZenkaiProject {
        val updatedAssets = assets.map { asset ->
            if (asset.id == assetId) {
                asset.copy(
                    info = asset.info.copy(
                        uri = newUri,
                        displayName = newDisplayName ?: asset.info.displayName,
                    ),
                    isMissing = false,
                )
            } else {
                asset
            }
        }
        return copy(assets = updatedAssets, updatedAtEpochMs = System.currentTimeMillis())
    }

    fun markMissingAssets(existingUris: Set<String>): ZenkaiProject {
        val updatedAssets = assets.map { asset ->
            asset.copy(isMissing = asset.info.uri !in existingUris)
        }
        return copy(assets = updatedAssets)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        fun createNew(
            name: String,
            settings: ProjectSettings = ProjectSettings(),
            sourceEcosystemApp: String? = null,
            nowMs: Long = System.currentTimeMillis(),
            id: String = UUID.randomUUID().toString(),
        ): ZenkaiProject {
            val defaultTimeline = Timeline(
                tracks = listOf(
                    TimelineTrack(id = "video-1", name = "Video 1", type = TrackType.VIDEO),
                    TimelineTrack(id = "audio-1", name = "Audio 1", type = TrackType.AUDIO),
                ),
                frameRate = settings.frameRate,
            )
            return ZenkaiProject(
                id = id,
                name = name.ifBlank { "Untitled Project" },
                createdAtEpochMs = nowMs,
                updatedAtEpochMs = nowMs,
                settings = settings,
                timeline = defaultTimeline,
                sourceEcosystemApp = sourceEcosystemApp,
            )
        }
    }
}

object ProjectSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(project: ZenkaiProject): String = json.encodeToString(project)

    fun decode(raw: String): ZenkaiProject {
        val parsed = json.decodeFromString<ZenkaiProject>(raw)
        require(parsed.schemaVersion <= ZenkaiProject.CURRENT_SCHEMA_VERSION) {
            "Project schemaVersion=${parsed.schemaVersion} is newer than supported ${ZenkaiProject.CURRENT_SCHEMA_VERSION}"
        }
        return parsed
    }
}
