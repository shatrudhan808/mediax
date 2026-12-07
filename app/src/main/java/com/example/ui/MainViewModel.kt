package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaFolderEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.model.AspectRatioMode
import com.example.data.model.CodecCapabilityInfo
import com.example.data.model.EqualizerPreset
import com.example.data.model.MediaType
import com.example.data.model.SortOption
import com.example.data.model.VideoFilter
import com.example.data.preferences.MediaXPreferences
import com.example.data.preferences.UserSettings
import com.example.data.repository.MediaRepository
import com.example.di.AppContainer
import com.example.playback.AudioEffectsManager
import com.example.playback.AudioEffectsState
import com.example.playback.AudioPlaybackState
import com.example.playback.AudioPlayerController
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val videos: List<MediaItemEntity> = emptyList(),
    val audioTracks: List<MediaItemEntity> = emptyList(),
    val continueMedia: List<MediaItemEntity> = emptyList(),
    val folders: List<MediaFolderEntity> = emptyList(),
    val playlists: List<PlaylistEntity> = emptyList(),
    val playlistEntries: List<PlaylistItemEntity> = emptyList(),
    val vaultItems: List<MediaItemEntity> = emptyList(),
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.DATE_DESC,
    val videoFilter: VideoFilter = VideoFilter.ALL,
    val isGridLayout: Boolean = true,
    val isScanning: Boolean = false,
    val statusBanner: String? = null,
    val isVaultUnlocked: Boolean = false
)

class MainViewModel(
    private val repository: MediaRepository,
    private val preferences: MediaXPreferences,
    val audioController: AudioPlayerController,
    val audioEffectsManager: AudioEffectsManager
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val audioPlaybackState: StateFlow<AudioPlaybackState> = audioController.state
    val audioEffectsState: StateFlow<AudioEffectsState> = audioEffectsManager.state

    private val _searchQuery = MutableStateFlow("")
    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    private val _videoFilter = MutableStateFlow(VideoFilter.ALL)
    private val _isGridLayout = MutableStateFlow(true)
    private val _isScanning = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isVaultUnlocked = MutableStateFlow(false)

    private val _codecDiagnostics = MutableStateFlow<List<CodecCapabilityInfo>>(emptyList())
    val codecDiagnostics: StateFlow<List<CodecCapabilityInfo>> = _codecDiagnostics.asStateFlow()

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.videos,
        repository.audioTracks,
        repository.continueMedia,
        repository.folders,
        repository.playlists,
        repository.allPlaylistEntries,
        repository.vaultMedia,
        _searchQuery,
        _sortOption,
        _videoFilter,
        _isGridLayout,
        _isScanning,
        _statusBanner,
        _isVaultUnlocked
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawVideos = values[0] as List<MediaItemEntity>
        @Suppress("UNCHECKED_CAST")
        val rawAudio = values[1] as List<MediaItemEntity>
        @Suppress("UNCHECKED_CAST")
        val continueList = values[2] as List<MediaItemEntity>
        @Suppress("UNCHECKED_CAST")
        val folderList = values[3] as List<MediaFolderEntity>
        @Suppress("UNCHECKED_CAST")
        val playlistList = values[4] as List<PlaylistEntity>
        @Suppress("UNCHECKED_CAST")
        val entryList = values[5] as List<PlaylistItemEntity>
        @Suppress("UNCHECKED_CAST")
        val vaultList = values[6] as List<MediaItemEntity>
        val query = values[7] as String
        val sort = values[8] as SortOption
        val filter = values[9] as VideoFilter
        val grid = values[10] as Boolean
        val scanning = values[11] as Boolean
        val banner = values[12] as String?
        val vaultUnlocked = values[13] as Boolean

        val filteredVideos = rawVideos
            .filter { item ->
                val matchesQuery = query.isBlank() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.folderName.contains(query, ignoreCase = true)
                val matchesFilter = when (filter) {
                    VideoFilter.ALL -> true
                    VideoFilter.HD_4K -> maxOf(item.width, item.height) >= 1260
                    VideoFilter.FAVORITES -> item.isFavorite
                    VideoFilter.STREAMS -> item.isNetworkStream
                    VideoFilter.RECENT -> item.resumePositionMs > 0L
                }
                matchesQuery && matchesFilter
            }
            .let { list -> applySort(list, sort) }

        val filteredAudio = rawAudio
            .filter { item ->
                query.isBlank() ||
                    item.title.contains(query, ignoreCase = true) ||
                    item.artist.contains(query, ignoreCase = true) ||
                    item.album.contains(query, ignoreCase = true)
            }
            .let { list -> applySort(list, sort) }

        LibraryUiState(
            videos = filteredVideos,
            audioTracks = filteredAudio,
            continueMedia = continueList,
            folders = folderList,
            playlists = playlistList,
            playlistEntries = entryList,
            vaultItems = vaultList,
            searchQuery = query,
            sortOption = sort,
            videoFilter = filter,
            isGridLayout = grid,
            isScanning = scanning,
            statusBanner = banner,
            isVaultUnlocked = vaultUnlocked
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    init {
        audioController.connect()
        viewModelScope.launch {
            _codecDiagnostics.value = repository.getCodecDiagnostics()
        }
    }

    private fun applySort(items: List<MediaItemEntity>, sort: SortOption): List<MediaItemEntity> {
        return when (sort) {
            SortOption.DATE_DESC -> items.sortedByDescending { it.dateAddedMs }
            SortOption.NAME_ASC -> items.sortedBy { it.title.lowercase() }
            SortOption.DURATION_DESC -> items.sortedByDescending { it.durationMs }
            SortOption.SIZE_DESC -> items.sortedByDescending { it.sizeBytes }
        }
    }

    fun observeFolderMedia(folderUri: String) = repository.observeFolderMedia(folderUri)
    fun observePlaylistTracks(playlistId: Long) = repository.observePlaylistTracks(playlistId)

    suspend fun getMediaByUri(uri: String): MediaItemEntity? = repository.getMediaByUri(uri)
    suspend fun resolvePlayableUri(item: MediaItemEntity): Uri = repository.resolvePlayableUri(item)

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setSortOption(option: SortOption) { _sortOption.value = option }
    fun setVideoFilter(filter: VideoFilter) { _videoFilter.value = filter }
    fun toggleGridLayout() { _isGridLayout.update { !it } }
    fun clearStatusBanner() { _statusBanner.value = null }

    fun linkFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val count = repository.addAndScanFolder(treeUri, forceFullRescan = false)
                _statusBanner.value = "Indexed $count media file${if (count == 1) "" else "s"} from folder"
            } catch (e: Exception) {
                _statusBanner.value = "Folder scan error: ${e.localizedMessage ?: "Unknown"}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun rescanFolders() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val count = repository.rescanAllFolders()
                _statusBanner.value = "Library synced: $count folder item${if (count == 1) "" else "s"}"
            } catch (e: Exception) {
                _statusBanner.value = "Rescan failed: ${e.localizedMessage ?: "Unknown"}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun removeFolder(treeUri: String) {
        viewModelScope.launch {
            repository.removeFolder(treeUri)
            _statusBanner.value = "Folder removed from library"
        }
    }

    fun importPickedMedia(uris: List<Uri>, forcedType: MediaType? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val count = repository.importPickedUris(uris, forcedType)
                _statusBanner.value = "Added $count media item${if (count == 1) "" else "s"}"
            } catch (e: Exception) {
                _statusBanner.value = "Import error: ${e.localizedMessage ?: "Unknown"}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun addNetworkStream(title: String, url: String, mediaType: MediaType, onAdded: (MediaItemEntity) -> Unit = {}) {
        if (url.isBlank()) return
        viewModelScope.launch {
            val entity = repository.addNetworkStream(title, url, mediaType)
            _statusBanner.value = "Added stream: ${entity.title}"
            onAdded(entity)
        }
    }

    fun updatePlaybackProgress(uri: String, positionMs: Long) {
        viewModelScope.launch {
            repository.updatePlaybackProgress(uri, positionMs)
        }
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(item.uri, item.isFavorite)
        }
    }

    fun deleteMediaItem(uri: String) {
        viewModelScope.launch {
            repository.deleteItem(uri)
            _statusBanner.value = "Removed from MediaX library"
        }
    }

    fun moveToPrivateVault(item: MediaItemEntity) {
        viewModelScope.launch {
            try {
                repository.moveToPrivateVault(item)
                _statusBanner.value = "Encrypted & moved '${item.title}' to Private Vault"
            } catch (e: Exception) {
                _statusBanner.value = "Vault encryption failed: ${e.localizedMessage ?: "Unable to read source"}"
            }
        }
    }

    fun importToVault(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            var added = 0
            for (uri in uris) {
                try {
                    val existing = repository.getMediaByUri(uri.toString())
                    val count = repository.importPickedUris(listOf(uri), null)
                    val target = repository.getMediaByUri(uri.toString()) ?: existing
                    if (target != null && (count > 0 || !target.isInVault)) {
                        repository.moveToPrivateVault(target)
                        added++
                    }
                } catch (_: Exception) {
                }
            }
            _isScanning.value = false
            _statusBanner.value = "Encrypted $added file${if (added == 1) "" else "s"} in Private Vault"
        }
    }

    fun unlockVault() { _isVaultUnlocked.value = true }

    fun lockVault() {
        _isVaultUnlocked.value = false
        repository.lockVaultSession()
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name)
            _statusBanner.value = "Playlist '$name' created"
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addTrackToPlaylist(playlistId: Long, mediaUri: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, mediaUri)
            _statusBanner.value = "Added track to playlist"
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, mediaUri: String) {
        viewModelScope.launch { repository.removeTrackFromPlaylist(playlistId, mediaUri) }
    }

    // Audio playback
    fun playAudioTracks(tracks: List<MediaItemEntity>, startIndex: Int = 0) {
        audioController.playQueue(tracks, startIndex)
    }

    fun enqueueAudio(track: MediaItemEntity) {
        audioController.enqueueTrack(track)
        _statusBanner.value = "Added '${track.title}' to queue"
    }

    fun applyEqualizerPreset(preset: EqualizerPreset) {
        audioEffectsManager.applyPreset(preset)
        viewModelScope.launch { preferences.setEqualizerPreset(preset) }
    }

    fun setBassBoost(strength: Int) {
        audioEffectsManager.setBassBoost(strength)
        viewModelScope.launch { preferences.setBassBoostStrength(strength) }
    }

    // Settings
    fun completeOnboarding() { viewModelScope.launch { preferences.setOnboardingCompleted(true) } }
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { preferences.setThemeMode(mode) } }
    fun setAccentPreset(preset: AccentPreset) { viewModelScope.launch { preferences.setAccentPreset(preset) } }
    fun setDefaultPlaybackSpeed(speed: Float) { viewModelScope.launch { preferences.setDefaultPlaybackSpeed(speed) } }
    fun setDefaultAspectRatio(mode: AspectRatioMode) { viewModelScope.launch { preferences.setDefaultAspectRatio(mode) } }
    fun setSwipeGesturesEnabled(enabled: Boolean) { viewModelScope.launch { preferences.setSwipeGesturesEnabled(enabled) } }
    fun setDoubleTapSeekSeconds(sec: Int) { viewModelScope.launch { preferences.setDoubleTapSeekSeconds(sec) } }
    fun setSoftwareDecoderFallback(enabled: Boolean) { viewModelScope.launch { preferences.setSoftwareDecoderFallback(enabled) } }
    fun setVaultPin(pin: String) { viewModelScope.launch { preferences.setVaultPin(pin) } }

    override fun onCleared() {
        super.onCleared()
        repository.lockVaultSession()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                repository = container.repository,
                preferences = container.preferences,
                audioController = container.audioPlayerController,
                audioEffectsManager = container.audioEffectsManager
            ) as T
        }
    }
}
