package com.zenkai.editor.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkai.editor.core.ingest.LocalMediaItem
import com.zenkai.editor.core.media.MediaType
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBg
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated

enum class ActiveBrowserMode {
    NONE,
    MEDIA,
    AUDIO,
}

private enum class MediaFilterTab(val label: String, val icon: ImageVector) {
    ALL("All", Icons.Default.PermMedia),
    VIDEO("Video", Icons.Default.Videocam),
    IMAGE("Image", Icons.Default.Image),
    ZENKAI("Zenkai", Icons.Default.GraphicEq),
}

private enum class AudioFilterTab(val label: String, val icon: ImageVector) {
    ALL("All", Icons.Default.MusicNote),
    MUSIC("Music", Icons.Default.MusicNote),
    VOICE("Voice", Icons.Default.Mic),
}

/**
 * KineMaster-style In-App Media Browser overlay.
 * Opens over the upper half of the studio while keeping the live timeline visible below.
 */
@Composable
fun ZenkaiMediaBrowserPanel(
    items: List<LocalMediaItem>,
    hasPermission: Boolean,
    loadThumbnail: suspend (LocalMediaItem) -> Bitmap?,
    onRequestPermission: () -> Unit,
    onOpenSystemPicker: () -> Unit,
    onSelectItem: (Uri) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(MediaFilterTab.ALL) }
    var sortByName by remember { mutableStateOf(false) }

    val filtered = remember(items, activeTab, sortByName) {
        val base = when (activeTab) {
            MediaFilterTab.ALL -> items
            MediaFilterTab.VIDEO -> items.filter { it.mediaType == MediaType.VIDEO }
            MediaFilterTab.IMAGE -> items.filter { it.mediaType == MediaType.IMAGE }
            MediaFilterTab.ZENKAI -> items.filter { it.isZenkaiRecording }
        }
        if (sortByName) base.sortedBy { it.displayName.lowercase() } else base
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(ZenkaiSurface),
    ) {
        // Left Sidebar (KineMaster Media Browser style)
        Column(
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight()
                .background(Color(0xFF0E0E12))
                .border(0.5.dp, ZenkaiBorder)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MediaFilterTab.entries.forEach { tab ->
                val selected = activeTab == tab
                SidebarTabItem(
                    icon = tab.icon,
                    label = tab.label,
                    selected = selected,
                    onClick = { activeTab = tab },
                )
            }
            Spacer(Modifier.height(4.dp))
            SidebarTabItem(
                icon = Icons.Default.FolderOpen,
                label = "Files",
                selected = false,
                onClick = onOpenSystemPicker,
            )
        }

        // Right Content Area
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(Color(0xFF141418))
                    .border(0.5.dp, ZenkaiBorder)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Media · ${activeTab.label} (${filtered.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { sortByName = !sortByName }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = "Sort",
                            tint = if (sortByName) ZenkaiAccent else Color(0xFFD4D4D8),
                        )
                    }
                    IconButton(onClick = onOpenSystemPicker, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "System Picker", tint = Color(0xFFD4D4D8))
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            if (!hasPermission) {
                PermissionPromptBox(
                    title = "Enable Zenkai Media Library",
                    subtitle = "Browse your videos, photos, and Zenkai Screen Recorder clips directly inside the studio.",
                    onGrant = onRequestPermission,
                    onFallback = onOpenSystemPicker,
                )
            } else if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (activeTab == MediaFilterTab.ZENKAI) {
                                "No Zenkai Screen Recorder clips found yet"
                            } else {
                                "No media found in ${activeTab.label}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA1A1AA),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenSystemPicker) {
                            Text("Browse Files")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { "${it.mediaType}_${it.id}" }) { item ->
                        MediaGridTile(
                            item = item,
                            loadThumbnail = loadThumbnail,
                            onClick = { onSelectItem(item.uri) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * KineMaster-style In-App Audio Browser overlay.
 * Responsive 1-col (Portrait) / 2-col (Landscape/Tablet) list with instant search & 1-tap add.
 */
@Composable
fun ZenkaiAudioBrowserPanel(
    items: List<LocalMediaItem>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemPicker: () -> Unit,
    onSelectAudio: (Uri) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(AudioFilterTab.ALL) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(items, activeTab, query) {
        val byTab = when (activeTab) {
            AudioFilterTab.ALL -> items
            AudioFilterTab.MUSIC -> items.filter { !it.bucketName.contains("record", true) }
            AudioFilterTab.VOICE -> items.filter {
                it.bucketName.contains("record", true) || it.displayName.contains("voice", true)
            }
        }
        if (query.isBlank()) byTab else byTab.filter {
            it.displayName.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true)
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(ZenkaiSurface),
    ) {
        // Left Sidebar (KineMaster Audio Browser style)
        Column(
            modifier = Modifier
                .width(78.dp)
                .fillMaxHeight()
                .background(Color(0xFF0E0E12))
                .border(0.5.dp, ZenkaiBorder)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AudioFilterTab.entries.forEach { tab ->
                SidebarTabItem(
                    icon = tab.icon,
                    label = tab.label,
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                )
            }
            Spacer(Modifier.height(4.dp))
            SidebarTabItem(
                icon = Icons.Default.FolderOpen,
                label = "My Files",
                selected = false,
                onClick = onOpenSystemPicker,
            )
        }

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Header + Search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(Color(0xFF141418))
                    .border(0.5.dp, ZenkaiBorder)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = ZenkaiAccent, modifier = Modifier.size(18.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search audio…", fontSize = 12.sp) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f).height(44.dp),
                )
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (!hasPermission) {
                PermissionPromptBox(
                    title = "Enable Zenkai Audio Library",
                    subtitle = "Access your device music, SFX, and voice recordings right inside the editor.",
                    onGrant = onRequestPermission,
                    onFallback = onOpenSystemPicker,
                )
            } else if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OutlinedButton(onClick = onOpenSystemPicker) {
                        Text("Pick Audio File")
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val cols = if (maxWidth > 460.dp) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            AudioTrackTile(
                                item = item,
                                onAdd = { onSelectAudio(item.uri) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFF2B1416) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) ZenkaiAccent else Color(0xFFA1A1AA),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else Color(0xFFA1A1AA),
            maxLines = 1,
        )
    }
}

@Composable
private fun MediaGridTile(
    item: LocalMediaItem,
    loadThumbnail: suspend (LocalMediaItem) -> Bitmap?,
    onClick: () -> Unit,
) {
    val thumb by produceState<Bitmap?>(initialValue = null, item.id, item.mediaType) {
        value = loadThumbnail(item)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.2f)
            .clip(RoundedCornerShape(10.dp))
            .background(ZenkaiSurfaceElevated)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = if (item.mediaType == MediaType.VIDEO) Icons.Default.Videocam else Icons.Default.Image,
                contentDescription = null,
                tint = Color(0xFF52525B),
                modifier = Modifier.align(Alignment.Center).size(28.dp),
            )
        }

        // Bottom gradient badge with duration / type
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xAA0A0A0C))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.displayName,
                color = Color.White,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (item.mediaType == MediaType.VIDEO) formatShortDuration(item.durationMs) else "IMG",
                color = if (item.isZenkaiRecording) ZenkaiAccent else Color(0xFFE4E4E7),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AudioTrackTile(
    item: LocalMediaItem,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ZenkaiSurfaceElevated)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onAdd)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF064E3B)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${formatShortDuration(item.durationMs)}${if (item.artist.isNotBlank()) " · ${item.artist}" else ""}",
                color = Color(0xFFA1A1AA),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(ZenkaiAccent)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Audio", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PermissionPromptBox(
    title: String,
    subtitle: String,
    onGrant: () -> Unit,
    onFallback: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFA1A1AA))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGrant,
                    colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                ) { Text("Allow Access") }
                OutlinedButton(onClick = onFallback) { Text("System Picker") }
            }
        }
    }
}

private fun formatShortDuration(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(sec / 60L, sec % 60L)
}
