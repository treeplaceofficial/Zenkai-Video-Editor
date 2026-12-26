package com.zenkai.editor.core.preview

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.TrackType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PreviewQualityMode {
    AUTO,
    SMOOTH,
    SHARP,
}

data class PreviewState(
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val qualityMode: PreviewQualityMode = PreviewQualityMode.AUTO,
    val activeClipId: String? = null,
)

/**
 * Adaptive timeline preview engine backed by AndroidX Media3 ExoPlayer.
 * Maps non-destructive timeline clips onto clipped MediaItems without modifying originals.
 */
class TimelinePreviewEngine(context: Context) {

    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    private val _state = MutableStateFlow(PreviewState())
    val state: StateFlow<PreviewState> = _state.asStateFlow()

    private var indexedClips: List<TimelineClip> = emptyList()

    init {
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.value = _state.value.copy(isPlaying = isPlaying)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    updatePosition()
                }
            },
        )
    }

    @OptIn(UnstableApi::class)
    fun setQualityMode(mode: PreviewQualityMode, recommendedAutoHeight: Int = 720) {
        val maxHeight = when (mode) {
            PreviewQualityMode.SMOOTH -> 540
            PreviewQualityMode.AUTO -> recommendedAutoHeight
            PreviewQualityMode.SHARP -> Int.MAX_VALUE
        }
        val params = player.trackSelectionParameters
            .buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, maxHeight)
            .build()
        player.trackSelectionParameters = params
        _state.value = _state.value.copy(qualityMode = mode)
    }

    fun loadProject(project: ZenkaiProject) {
        val primaryVideoTrack = project.timeline.tracks.firstOrNull { it.type == TrackType.VIDEO }
        val clips = primaryVideoTrack?.clips?.sortedBy { it.timelineStartMs }.orEmpty()
        indexedClips = clips

        val items = clips.mapNotNull { clip ->
            val asset = project.findAsset(clip.assetId) ?: return@mapNotNull null
            if (asset.isMissing) return@mapNotNull null
            MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(asset.info.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.sourceStartMs)
                        .setEndPositionMs(clip.sourceEndMs)
                        .build(),
                )
                .build()
        }

        val wasPlaying = player.isPlaying
        player.setMediaItems(items, true)
        player.prepare()
        if (wasPlaying && items.isNotEmpty()) {
            player.play()
        }

        _state.value = _state.value.copy(
            totalDurationMs = project.timeline.durationMs,
            positionMs = 0L,
            activeClipId = clips.firstOrNull()?.id,
        )
    }

    fun togglePlayPause() {
        if (player.mediaItemCount == 0) return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                seekToTimelineMs(0L)
            }
            player.play()
        }
    }

    fun pause() {
        player.pause()
    }

    fun seekToTimelineMs(timelineMs: Long) {
        if (indexedClips.isEmpty()) {
            _state.value = _state.value.copy(positionMs = 0L, activeClipId = null)
            return
        }
        val clamped = timelineMs.coerceIn(0L, _state.value.totalDurationMs)
        var targetIndex = indexedClips.lastIndex
        var offsetInClip = 0L

        for (i in indexedClips.indices) {
            val clip = indexedClips[i]
            if (clamped <= clip.timelineEndMs) {
                targetIndex = i
                offsetInClip = (clamped - clip.timelineStartMs).coerceIn(0L, clip.timelineDurationMs)
                break
            }
        }

        if (targetIndex < player.mediaItemCount) {
            player.seekTo(targetIndex, offsetInClip)
        }
        _state.value = _state.value.copy(
            positionMs = clamped,
            activeClipId = indexedClips.getOrNull(targetIndex)?.id,
        )
    }

    fun updatePosition() {
        val index = player.currentMediaItemIndex
        val clip = indexedClips.getOrNull(index)
        if (clip != null) {
            val targetSpeed = clip.speed.toFloat().coerceIn(0.25f, 4.0f)
            if (kotlin.math.abs(player.playbackParameters.speed - targetSpeed) > 0.01f) {
                player.setPlaybackSpeed(targetSpeed)
            }
            val targetVol = if (clip.isMuted) 0f else clip.volume.coerceIn(0f, 1f)
            if (kotlin.math.abs(player.volume - targetVol) > 0.01f) {
                player.volume = targetVol
            }
        }
        val pos = if (clip != null) {
            (clip.timelineStartMs + (player.currentPosition.coerceAtLeast(0L) / clip.speed).toLong())
                .coerceAtMost(_state.value.totalDurationMs)
        } else {
            0L
        }
        _state.value = _state.value.copy(
            positionMs = pos,
            isPlaying = player.isPlaying,
            activeClipId = clip?.id,
        )
    }

    fun release() {
        player.release()
    }
}
