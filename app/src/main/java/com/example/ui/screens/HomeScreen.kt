package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.MediaItemEntity
import com.example.data.model.CodecCapabilityInfo
import com.example.data.model.MediaType
import com.example.ui.Formatters
import com.example.ui.LibraryUiState
import com.example.ui.components.EmptyLibraryCard
import java.io.File

@Composable
fun HomeScreen(
    uiState: LibraryUiState,
    codecDiagnostics: List<CodecCapabilityInfo>,
    onLinkFolder: () -> Unit,
    onPickVideos: () -> Unit,
    onPickAudio: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onOpenVault: () -> Unit,
    onRescanFolders: () -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    onPlayAudio: (MediaItemEntity) -> Unit,
    onNavigateToVideos: () -> Unit,
    onNavigateToMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero Studio Banner
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_studio),
                        contentDescription = "MediaX Studio Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF0B0E14).copy(alpha = 0.94f),
                                        Color(0xFF0B0E14).copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "MEDIAX STUDIO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (uiState.folders.isNotEmpty()) {
                                IconButton(
                                    onClick = onRescanFolders,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Sync folders",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "Your Offline Cinema & Hi-Fi Hub",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${uiState.videos.size} Videos • ${uiState.audioTracks.size} Tracks • ${uiState.folders.size} Folders",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFB7C2D9)
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleLarge
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        QuickActionPill(
                            icon = Icons.Default.CreateNewFolder,
                            label = "Link Folder",
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "home_link_folder",
                            onClick = onLinkFolder
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Default.VideoLibrary,
                            label = "Pick Videos",
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "home_pick_videos",
                            onClick = onPickVideos
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Default.Audiotrack,
                            label = "Pick Music",
                            tint = MaterialTheme.colorScheme.tertiary,
                            testTag = "home_pick_audio",
                            onClick = onPickAudio
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Default.AddLink,
                            label = "Network URL",
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "home_network_stream",
                            onClick = onOpenStreamDialog
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Default.Lock,
                            label = "Private Vault (${uiState.vaultItems.size})",
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "home_private_vault",
                            onClick = onOpenVault
                        )
                    }
                }
            }
        }

        // Continue Watching / Listening
        if (uiState.continueMedia.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Continue Playing",
                        style = MaterialTheme.typography.titleLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(uiState.continueMedia, key = { it.uri }) { item ->
                            ContinueMediaCard(
                                item = item,
                                onClick = {
                                    if (item.mediaType == MediaType.VIDEO) onPlayVideo(item)
                                    else onPlayAudio(item)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Library Overview / Empty CTA
        if (uiState.videos.isEmpty() && uiState.audioTracks.isEmpty()) {
            item {
                EmptyLibraryCard(
                    title = "Build Your MediaX Library",
                    subtitle = "Link a folder on your device, import videos or music, or stream an HLS/MP4 URL right away.",
                    primaryActionLabel = "Link Media Folder",
                    onPrimaryAction = onLinkFolder,
                    secondaryActionLabel = "Play Stream URL",
                    onSecondaryAction = onOpenStreamDialog
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LibrarySummaryTile(
                        title = "Videos",
                        count = uiState.videos.size,
                        subtitle = "4K, MKV, MP4",
                        onClick = onNavigateToVideos,
                        modifier = Modifier.weight(1f)
                    )
                    LibrarySummaryTile(
                        title = "Music",
                        count = uiState.audioTracks.size,
                        subtitle = "${uiState.playlists.size} Playlists",
                        onClick = onNavigateToMusic,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hardware & Format Diagnostics Summary
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Device Decoder Matrix",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val hwCount = codecDiagnostics.count { it.hasHardwareDecoder }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "$hwCount/${codecDiagnostics.size} HW",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(codecDiagnostics.take(6), key = { it.mimeType }) { codec ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = codec.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = when {
                                            codec.hasHardwareDecoder -> "HW + SW"
                                            codec.hasSoftwareDecoder -> "Software"
                                            else -> "Container"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (codec.hasHardwareDecoder) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ContinueMediaCard(
    item: MediaItemEntity,
    onClick: () -> Unit
) {
    val progress = if (item.durationMs > 0L) {
        (item.resumePositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .width(190.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                val thumb = item.thumbnailPath?.let { File(it) }?.takeIf { it.exists() }
                if (thumb != null) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = if (item.mediaType == MediaType.VIDEO) Icons.Default.PlayArrow else Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                if (progress > 0.01f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.resumePositionMs > 0L) {
                        "Resume ${Formatters.formatDuration(item.resumePositionMs)}"
                    } else {
                        item.codecInfo
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LibrarySummaryTile(
    title: String,
    count: Int,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
