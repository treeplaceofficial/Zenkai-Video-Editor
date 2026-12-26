package com.zenkai.editor.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkai.editor.core.timeline.Timeline
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.TimelineMarker
import com.zenkai.editor.core.timeline.TimelineTrack
import com.zenkai.editor.core.timeline.TrackType
import com.zenkai.editor.formatTimecode
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBg
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated
import com.zenkai.editor.ui.theme.ZenkaiWarning
import kotlin.math.roundToInt
import kotlin.math.sin

fun formatTimecodeMillis(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val millis = safe % 1000L
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
}

/**
 * High-precision KineMaster / VN / CapCut-style multi-track timeline:
 * - Fixed center crimson playhead needle with floating crimson `00:00.000` timecode pill
 * - Floating white total-duration pill at top-right of ruler
 * - Synchronized horizontal scrolling + pinch-to-zoom gesture
 * - Multi-frame video filmstrips with draggable left/right trim handles
 */
@Composable
fun StudioTimelineCanvas(
    timeline: Timeline,
    positionMs: Long,
    isPlaying: Boolean,
    selectedClipId: String?,
    clipFilmstrips: Map<String, List<Bitmap>>,
    dpPerSecond: Float,
    onZoomChange: (Float) -> Unit = {},
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onTransitionClick: (String) -> Unit = {},
    onTrimClipStart: (String, Long) -> Unit,
    onTrimClipEnd: (String, Long) -> Unit,
    onAddVideoClick: () -> Unit,
    onAddAudioClick: () -> Unit,
    onAddTextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val pxPerSecond = with(density) { dpPerSecond.dp.toPx() }
    val pxPerMs = pxPerSecond / 1000f
    val scrollState = rememberScrollState()

    val totalDurationMs = timeline.durationMs.coerceAtLeast(10_000L)
    val contentWidthDp = ((totalDurationMs / 1000f) * dpPerSecond).dp + 120.dp

    LaunchedEffect(positionMs, isPlaying, dpPerSecond) {
        val targetPx = (positionMs * pxPerMs).roundToInt().coerceAtLeast(0)
        if (!scrollState.isScrollInProgress && kotlin.math.abs(scrollState.value - targetPx) > 3) {
            scrollState.scrollTo(targetPx)
        }
    }

    LaunchedEffect(scrollState.value, scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress && timeline.durationMs > 0L) {
            val newMs = (scrollState.value / pxPerMs).toLong().coerceIn(0L, timeline.durationMs)
            onSeek(newMs)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(ZenkaiBg)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
            ) { onSelectClip(null) }
            .pointerInput(dpPerSecond) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (kotlin.math.abs(zoom - 1f) > 0.02f) {
                        onZoomChange((dpPerSecond * zoom).coerceIn(24f, 130f))
                    }
                }
            },
    ) {
        val halfViewportDp = maxWidth / 2

        val textTracks = timeline.tracks.filter { it.type == TrackType.TEXT }
        val videoTracks = timeline.tracks.filter { it.type == TrackType.VIDEO || it.type == TrackType.IMAGE }
        val audioTracks = timeline.tracks.filter { it.type == TrackType.AUDIO }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
            ) {
                Row {
                    Spacer(Modifier.width(halfViewportDp))

                    Column(
                        modifier = Modifier.width(contentWidthDp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // 1. Minimalist Dot & Second Time Ruler
                        TimelineRuler(
                            totalDurationMs = totalDurationMs,
                            dpPerSecond = dpPerSecond,
                            markers = timeline.markers,
                        )

                        // 2. Primary Video Filmstrip Track(s)
                        videoTracks.forEachIndexed { idx, track ->
                            VideoTrackLane(
                                track = track,
                                dpPerSecond = dpPerSecond,
                                selectedClipId = selectedClipId,
                                clipFilmstrips = clipFilmstrips,
                                showTrailingAddButton = idx == 0,
                                onSelectClip = onSelectClip,
                                onTransitionClick = onTransitionClick,
                                onTrimStart = onTrimClipStart,
                                onTrimEnd = onTrimClipEnd,
                                onAddVideoClick = onAddVideoClick,
                            )
                        }

                        // 3. Text / Overlay Track(s)
                        if (textTracks.any { it.clips.isNotEmpty() }) {
                            textTracks.forEach { track ->
                                OverlayTrackLane(
                                    track = track,
                                    dpPerSecond = dpPerSecond,
                                    selectedClipId = selectedClipId,
                                    onSelectClip = onSelectClip,
                                    onTrimStart = onTrimClipStart,
                                    onTrimEnd = onTrimClipEnd,
                                )
                            }
                        } else {
                            QuickAddLanePill(
                                icon = Icons.Default.Title,
                                label = "+ Add Text / Layer",
                                tint = Color(0xFF60A5FA),
                                onClick = onAddTextClick,
                            )
                        }

                        // 4. Audio / Music Track(s)
                        if (audioTracks.any { it.clips.isNotEmpty() }) {
                            audioTracks.forEach { track ->
                                AudioTrackLane(
                                    track = track,
                                    dpPerSecond = dpPerSecond,
                                    selectedClipId = selectedClipId,
                                    onSelectClip = onSelectClip,
                                    onTrimStart = onTrimClipStart,
                                    onTrimEnd = onTrimClipEnd,
                                )
                            }
                        } else {
                            QuickAddLanePill(
                                icon = Icons.Default.MusicNote,
                                label = "+ Add Audio / Music",
                                tint = Color(0xFF34D399),
                                onClick = onAddAudioClick,
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                    }

                    Spacer(Modifier.width(halfViewportDp))
                }
            }
        }

        // Fixed Center Crimson Playhead Line + Crimson Timecode Pill (KineMaster signature!)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE53935))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = formatTimecodeMillis(positionMs),
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(Color(0xFFE53935)),
            )
        }

        // Total Duration White Pill (top-right of ruler)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 3.dp, end = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = formatTimecodeMillis(timeline.durationMs),
                color = Color(0xFF0B0B0C),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun TimelineRuler(
    totalDurationMs: Long,
    dpPerSecond: Float,
    markers: List<TimelineMarker>,
) {
    val totalSeconds = ((totalDurationMs / 1000L) + 2L).toInt()
    val stepSec = if (dpPerSecond < 44f) 2 else 1

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pxPerSec = dpPerSecond.dp.toPx()
            val midY = size.height * 0.55f
            for (s in 0..totalSeconds) {
                val x = s * pxPerSec
                if (s % stepSec != 0) {
                    drawCircle(
                        color = Color(0xFF52525B),
                        radius = 1.6.dp.toPx(),
                        center = Offset(x, midY),
                    )
                }
            }
            markers.forEach { m ->
                val mx = (m.timeMs / 1000f) * pxPerSec
                drawCircle(
                    color = ZenkaiWarning,
                    radius = 3.5.dp.toPx(),
                    center = Offset(mx, size.height - 4.dp.toPx()),
                )
            }
        }
        for (s in 0..totalSeconds step stepSec) {
            Text(
                text = "%02d:%02d".format(s / 60, s % 60),
                color = Color(0xFF71717A),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                modifier = Modifier.offset(x = (s * dpPerSecond).dp + 2.dp, y = 6.dp),
            )
        }
    }
}

@Composable
private fun VideoTrackLane(
    track: TimelineTrack,
    dpPerSecond: Float,
    selectedClipId: String?,
    clipFilmstrips: Map<String, List<Bitmap>>,
    showTrailingAddButton: Boolean,
    onSelectClip: (String?) -> Unit,
    onTransitionClick: (String) -> Unit,
    onTrimStart: (String, Long) -> Unit,
    onTrimEnd: (String, Long) -> Unit,
    onAddVideoClick: () -> Unit,
) {
    val laneHeight = 60.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(laneHeight),
    ) {
        track.clips.forEach { clip ->
            val leftDp = ((clip.timelineStartMs / 1000f) * dpPerSecond).dp
            val widthDp = ((clip.timelineDurationMs / 1000f) * dpPerSecond).coerceAtLeast(36f).dp
            val isSelected = clip.id == selectedClipId
            val frames = clipFilmstrips[clip.id].orEmpty()

            FilmstripClipView(
                clip = clip,
                frames = frames,
                isSelected = isSelected,
                dpPerSecond = dpPerSecond,
                leftOffset = leftDp,
                clipWidth = widthDp,
                clipHeight = laneHeight,
                onClick = { onSelectClip(if (isSelected) null else clip.id) },
                onTrimStartDelta = { deltaMs -> onTrimStart(clip.id, deltaMs) },
                onTrimEndDelta = { deltaMs -> onTrimEnd(clip.id, deltaMs) },
            )
        }

        // CapCut-style tappable transition square between adjacent clips
        track.clips.forEachIndexed { index, clip ->
            if (index > 0) {
                val cutDp = ((clip.timelineStartMs / 1000f) * dpPerSecond).dp - 11.dp
                val hasTransition = clip.transitionIn != com.zenkai.editor.core.timeline.TransitionType.NONE
                Box(
                    modifier = Modifier
                        .offset(x = cutDp.coerceAtLeast(0.dp), y = (laneHeight - 22.dp) / 2)
                        .size(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (hasTransition) ZenkaiAccent else Color.White)
                        .border(1.dp, Color(0xFF0A0A0C), RoundedCornerShape(5.dp))
                        .clickable { onTransitionClick(clip.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (hasTransition) "✦" else "⇄",
                        color = if (hasTransition) Color.White else Color(0xFF0A0A0C),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (showTrailingAddButton) {
            val endDp = ((track.durationMs / 1000f) * dpPerSecond).dp + 8.dp
            Box(
                modifier = Modifier
                    .offset(x = endDp)
                    .size(44.dp, laneHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ZenkaiSurfaceElevated)
                    .border(1.dp, ZenkaiBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onAddVideoClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Video Clip",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun FilmstripClipView(
    clip: TimelineClip,
    frames: List<Bitmap>,
    isSelected: Boolean,
    dpPerSecond: Float,
    leftOffset: Dp,
    clipWidth: Dp,
    clipHeight: Dp,
    onClick: () -> Unit,
    onTrimStartDelta: (Long) -> Unit,
    onTrimEndDelta: (Long) -> Unit,
) {
    val density = LocalDensity.current
    val pxPerMs = with(density) { dpPerSecond.dp.toPx() } / 1000f

    Box(
        modifier = Modifier
            .offset(x = leftOffset)
            .width(clipWidth)
            .height(clipHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(ZenkaiSurfaceElevated)
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) Color(0xFFFACC15) else ZenkaiBorder,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick),
    ) {
        if (frames.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxSize()) {
                frames.forEach { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x550B0B0C)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isSelected) 16.dp else 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = clip.label,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val badges = buildList {
                add(formatTimecode(clip.timelineDurationMs))
                if (kotlin.math.abs(clip.speed - 1.0) > 0.01) add("${clip.speed}x")
                if (clip.isMuted) add("MUTE")
                if (!clip.colorGrade.isIdentity) add(clip.colorGrade.preset.name)
            }.joinToString(" • ")
            Text(
                text = badges,
                color = Color(0xFFE4E4E7),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isSelected) {
            TrimHandle(Alignment.CenterStart, pxPerMs, onTrimStartDelta)
            TrimHandle(Alignment.CenterEnd, pxPerMs, onTrimEndDelta)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.TrimHandle(
    alignment: Alignment,
    pxPerMs: Float,
    onDeltaMs: (Long) -> Unit,
) {
    var accumulatedPx by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .align(alignment)
            .width(14.dp)
            .fillMaxHeight()
            .background(Color(0xFFFACC15))
            .pointerInput(pxPerMs) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val deltaMs = (accumulatedPx / pxPerMs).toLong()
                        if (kotlin.math.abs(deltaMs) >= 100L) {
                            onDeltaMs(deltaMs)
                        }
                        accumulatedPx = 0f
                    },
                    onDragCancel = { accumulatedPx = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedPx += dragAmount
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color(0xFF0B0B0C)),
        )
    }
}

@Composable
private fun OverlayTrackLane(
    track: TimelineTrack,
    dpPerSecond: Float,
    selectedClipId: String?,
    onSelectClip: (String?) -> Unit,
    onTrimStart: (String, Long) -> Unit,
    onTrimEnd: (String, Long) -> Unit,
) {
    val laneHeight = 32.dp
    val density = LocalDensity.current
    val pxPerMs = with(density) { dpPerSecond.dp.toPx() } / 1000f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(laneHeight),
    ) {
        track.clips.forEach { clip ->
            val leftDp = ((clip.timelineStartMs / 1000f) * dpPerSecond).dp
            val widthDp = ((clip.timelineDurationMs / 1000f) * dpPerSecond).coerceAtLeast(48f).dp
            val isSelected = clip.id == selectedClipId
            Box(
                modifier = Modifier
                    .offset(x = leftDp)
                    .width(widthDp)
                    .height(laneHeight)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) Color(0xFF2563EB) else Color(0xFF1E3A5F))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Color(0xFFFACC15) else Color(0xFF3B82F6),
                        shape = RoundedCornerShape(6.dp),
                    )
                    .clickable { onSelectClip(if (isSelected) null else clip.id) },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "T  ${clip.label}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = if (isSelected) 16.dp else 8.dp),
                )
                if (isSelected) {
                    TrimHandle(Alignment.CenterStart, pxPerMs) { onTrimStart(clip.id, it) }
                    TrimHandle(Alignment.CenterEnd, pxPerMs) { onTrimEnd(clip.id, it) }
                }
            }
        }
    }
}

@Composable
private fun AudioTrackLane(
    track: TimelineTrack,
    dpPerSecond: Float,
    selectedClipId: String?,
    onSelectClip: (String?) -> Unit,
    onTrimStart: (String, Long) -> Unit,
    onTrimEnd: (String, Long) -> Unit,
) {
    val laneHeight = 36.dp
    val density = LocalDensity.current
    val pxPerMs = with(density) { dpPerSecond.dp.toPx() } / 1000f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(laneHeight),
    ) {
        track.clips.forEach { clip ->
            val leftDp = ((clip.timelineStartMs / 1000f) * dpPerSecond).dp
            val widthDp = ((clip.timelineDurationMs / 1000f) * dpPerSecond).coerceAtLeast(48f).dp
            val isSelected = clip.id == selectedClipId

            Box(
                modifier = Modifier
                    .offset(x = leftDp)
                    .width(widthDp)
                    .height(laneHeight)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) Color(0xFF065F46) else Color(0xFF064E3B))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Color(0xFFFACC15) else Color(0xFF10B981),
                        shape = RoundedCornerShape(6.dp),
                    )
                    .clickable { onSelectClip(if (isSelected) null else clip.id) },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bars = (size.width / 5.dp.toPx()).toInt().coerceAtLeast(4)
                    val step = size.width / bars
                    val midY = size.height / 2f
                    val ampScale = if (clip.isMuted) 0.1f else clip.volume.coerceIn(0.2f, 1.5f) * 0.45f
                    for (i in 0 until bars) {
                        val amp = (0.3f + 0.7f * kotlin.math.abs(sin(i * 0.75f + clip.id.hashCode()))) *
                            size.height * ampScale
                        drawLine(
                            color = Color(0xFF34D399).copy(alpha = 0.55f),
                            start = Offset(i * step + 2f, midY - amp / 2f),
                            end = Offset(i * step + 2f, midY + amp / 2f),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                }
                Text(
                    text = "${clip.label}${if (clip.isMuted) " (MUTE)" else ""}",
                    color = Color.White,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = if (isSelected) 16.dp else 6.dp, vertical = 2.dp),
                )
                if (isSelected) {
                    TrimHandle(Alignment.CenterStart, pxPerMs) { onTrimStart(clip.id, it) }
                    TrimHandle(Alignment.CenterEnd, pxPerMs) { onTrimEnd(clip.id, it) }
                }
            }
        }
    }
}

@Composable
private fun QuickAddLanePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .width(196.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ZenkaiSurface)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFA1A1AA),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
