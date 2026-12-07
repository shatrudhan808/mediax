package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlaylistEntity
import com.example.data.model.EqualizerPreset
import com.example.playback.AudioEffectsState
import com.example.playback.AudioPlaybackState
import com.example.ui.Formatters
import com.example.ui.LibraryUiState
import com.example.ui.components.AudioTrackRow
import com.example.ui.components.EmptyLibraryCard

@Composable
fun MusicScreen(
    uiState: LibraryUiState,
    audioState: AudioPlaybackState,
    effectsState: AudioEffectsState,
    onSearchChange: (String) -> Unit,
    onPickAudio: () -> Unit,
    onLinkFolder: () -> Unit,
    onPlayTracks: (List<MediaItemEntity>, Int) -> Unit,
    onEnqueueTrack: (MediaItemEntity) -> Unit,
    onMoveToVault: (MediaItemEntity) -> Unit,
    onDeleteTrack: (MediaItemEntity) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, String) -> Unit,
    onApplyEqPreset: (EqualizerPreset) -> Unit,
    onSetEqBand: (Int, Short) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var trackForPlaylistPicker by remember { mutableStateOf<MediaItemEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Songs") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Playlists") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Equalizer") })
        }

        when (selectedTab) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search songs, artists, albums") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onPickAudio,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("music_pick_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Import audio")
                    }
                }

                if (uiState.audioTracks.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyLibraryCard(
                            title = "No Music Tracks Yet",
                            subtitle = "Import MP3, FLAC, AAC, WAV, or Opus audio files, or link your Music folder.",
                            primaryActionLabel = "Pick Audio Files",
                            onPrimaryAction = onPickAudio,
                            secondaryActionLabel = "Link Folder",
                            onSecondaryAction = onLinkFolder
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onPlayTracks(uiState.audioTracks, 0) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play All")
                        }
                        FilledTonalButton(
                            onClick = {
                                val shuffled = uiState.audioTracks.shuffled()
                                onPlayTracks(shuffled, 0)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(uiState.audioTracks, key = { _, item -> item.uri }) { idx, track ->
                            AudioTrackRow(
                                track = track,
                                isCurrentlyPlaying = audioState.currentTrack?.uri == track.uri,
                                onPlay = { onPlayTracks(uiState.audioTracks, idx) },
                                onEnqueue = { onEnqueueTrack(track) },
                                onAddToPlaylist = { trackForPlaylistPicker = track },
                                onMoveToVault = { onMoveToVault(track) },
                                onDelete = { onDeleteTrack(track) }
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Button(
                            onClick = { showCreatePlaylistDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_playlist_button")
                        ) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create New Playlist")
                        }
                    }

                    if (uiState.playlists.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text("No Playlists Created", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Create a playlist and add songs from your library using the track menu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.playlists, key = { it.id }) { playlist ->
                            val trackUris = uiState.playlistEntries
                                .filter { it.playlistId == playlist.id }
                                .map { it.mediaUri }
                                .toSet()
                            val tracks = uiState.audioTracks.filter { it.uri in trackUris }

                            PlaylistCard(
                                playlist = playlist,
                                tracks = tracks,
                                onPlay = {
                                    if (tracks.isNotEmpty()) onPlayTracks(tracks, 0)
                                },
                                onDelete = { onDeletePlaylist(playlist.id) }
                            )
                        }
                    }
                }
            }

            2 -> {
                EqualizerAndSleepPanel(
                    effectsState = effectsState,
                    sleepTimerRemainingMs = audioState.sleepTimerRemainingMs,
                    onApplyPreset = onApplyEqPreset,
                    onSetBandLevel = onSetEqBand,
                    onSetBassBoost = onSetBassBoost,
                    onSetSleepTimer = onSetSleepTimer
                )
            }
        }
    }

    if (showCreatePlaylistDialog) {
        var playlistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            onCreatePlaylist(playlistName)
                            showCreatePlaylistDialog = false
                        }
                    },
                    enabled = playlistName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    trackForPlaylistPicker?.let { track ->
        AlertDialog(
            onDismissRequest = { trackForPlaylistPicker = null },
            title = { Text("Add to Playlist") },
            text = {
                if (uiState.playlists.isEmpty()) {
                    Text("Create a playlist in the Playlists tab first.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.playlists.forEach { playlist ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddTrackToPlaylist(playlist.id, track.uri)
                                        trackForPlaylistPicker = null
                                    },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlaylistPlay, contentDescription = null)
                                    Spacer(Modifier.width(10.dp))
                                    Text(playlist.name, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackForPlaylistPicker = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistEntity,
    tracks: List<MediaItemEntity>,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = tracks.isNotEmpty(), onClick = onPlay)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PlaylistPlay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${tracks.size} track${if (tracks.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (tracks.isNotEmpty()) {
                IconButton(onClick = onPlay, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play playlist")
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Default.Delete, contentDescription = "Delete playlist")
            }
        }
    }
}

@Composable
fun EqualizerAndSleepPanel(
    effectsState: AudioEffectsState,
    sleepTimerRemainingMs: Long?,
    onApplyPreset: (EqualizerPreset) -> Unit,
    onSetBandLevel: (Int, Short) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("5-Band Equalizer", style = MaterialTheme.typography.titleMedium)
                    }

                    Text(
                        text = if (effectsState.isAvailable) {
                            "Active on live audio session"
                        } else {
                            "Start playing a song to bind hardware DSP bands (presets saved)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EqualizerPreset.entries) { preset ->
                            FilterChip(
                                selected = effectsState.activePreset == preset,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.label) }
                            )
                        }
                    }

                    val minLv = effectsState.minLevelMb.toFloat()
                    val maxLv = effectsState.maxLevelMb.toFloat()
                    effectsState.bandLevelsMb.forEachIndexed { index, level ->
                        val hz = effectsState.bandCenterFreqHz.getOrElse(index) { 1000 }
                        val freqLabel = if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(freqLabel, style = MaterialTheme.typography.labelMedium)
                                Text("${level / 100} dB", style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = level.toFloat(),
                                onValueChange = { onSetBandLevel(index, it.toInt().toShort()) },
                                valueRange = minLv..maxLv
                            )
                        }
                    }

                    Text(
                        text = "Bass Boost (${effectsState.bassBoostStrength / 10}%)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = effectsState.bassBoostStrength.toFloat(),
                        onValueChange = { onSetBassBoost(it.toInt()) },
                        valueRange = 0f..1000f
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text("Sleep Timer", style = MaterialTheme.typography.titleMedium)
                    }
                    if (sleepTimerRemainingMs != null && sleepTimerRemainingMs > 0L) {
                        Text(
                            text = "Pausing playback in ${Formatters.formatDuration(sleepTimerRemainingMs)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(null to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                            OutlinedButton(
                                onClick = { onSetSleepTimer(mins) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
