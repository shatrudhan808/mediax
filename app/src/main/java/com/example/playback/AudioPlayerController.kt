package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.MediaItemEntity
import com.example.data.repository.MediaRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val currentTrack: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingMs: Long? = null,
    val errorMessage: String? = null
)

class AudioPlayerController(
    private val context: Context,
    private val repository: MediaRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressLoop() else progressJob?.cancel()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Audio playback failed (${error.errorCodeName})"
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, MediaXPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(playerListener)
                syncFromController()
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playQueue(tracks: List<MediaItemEntity>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        scope.launch {
            if (controller == null) connect()
            // Wait briefly if controller is still connecting
            var attempts = 0
            while (controller == null && attempts < 20) {
                delay(50)
                attempts++
            }
            val ctrl = controller ?: return@launch

            val mediaItems = tracks.map { track ->
                val resolvedUri = try {
                    repository.resolvePlayableUri(track)
                } catch (_: Exception) {
                    Uri.parse(track.uri)
                }
                buildMediaItem(track, resolvedUri)
            }

            _state.update {
                it.copy(
                    queue = tracks,
                    currentIndex = safeIndex,
                    currentTrack = tracks[safeIndex],
                    errorMessage = null
                )
            }

            ctrl.setMediaItems(mediaItems, safeIndex, tracks[safeIndex].resumePositionMs)
            ctrl.prepare()
            ctrl.play()
            repository.updatePlaybackProgress(tracks[safeIndex].uri, tracks[safeIndex].resumePositionMs)
        }
    }

    fun enqueueTrack(track: MediaItemEntity) {
        val currentQueue = _state.value.queue
        if (currentQueue.isEmpty()) {
            playQueue(listOf(track), 0)
            return
        }
        scope.launch {
            val resolvedUri = try {
                repository.resolvePlayableUri(track)
            } catch (_: Exception) {
                Uri.parse(track.uri)
            }
            controller?.addMediaItem(buildMediaItem(track, resolvedUri))
            _state.update { it.copy(queue = it.queue + track) }
        }
    }

    fun removeFromQueue(index: Int) {
        val queue = _state.value.queue.toMutableList()
        if (index !in queue.indices) return
        controller?.removeMediaItem(index)
        queue.removeAt(index)
        _state.update { state ->
            val nextTrack = controller?.currentMediaItemIndex?.let { queue.getOrNull(it) }
            state.copy(
                queue = queue,
                currentIndex = controller?.currentMediaItemIndex ?: -1,
                currentTrack = nextTrack
            )
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val ctrl = controller ?: return
        if (index in 0 until ctrl.mediaItemCount) {
            ctrl.seekToDefaultPosition(index)
            ctrl.play()
        }
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        val ctrl = controller ?: return
        if (ctrl.currentPosition > 3000L) {
            ctrl.seekTo(0L)
        } else {
            ctrl.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val ctrl = controller ?: return
        ctrl.shuffleModeEnabled = !ctrl.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val ctrl = controller ?: return
        ctrl.repeatMode = when (ctrl.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun pauseForVideoPlayback() {
        controller?.let {
            if (it.isPlaying) it.pause()
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingMs = null) }
            return
        }
        val totalMs = minutes * 60_000L
        _state.update { it.copy(sleepTimerRemainingMs = totalMs) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining -= 1000L
                _state.update { it.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L)) }
            }
            if (isActive) {
                controller?.pause()
                _state.update { it.copy(sleepTimerRemainingMs = null) }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun buildMediaItem(track: MediaItemEntity, resolvedUri: Uri): MediaItem {
        val artUri = track.thumbnailPath?.let { Uri.fromFile(java.io.File(it)) }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(artUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.uri)
            .setUri(resolvedUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun syncFromController() {
        val ctrl = controller ?: return
        val index = ctrl.currentMediaItemIndex
        val currentId = ctrl.currentMediaItem?.mediaId
        val matchedTrack = _state.value.queue.getOrNull(index)
            ?: _state.value.queue.firstOrNull { it.uri == currentId }
        val duration = ctrl.duration.takeIf { it > 0L } ?: matchedTrack?.durationMs ?: 0L
        _state.update {
            it.copy(
                currentIndex = index,
                currentTrack = matchedTrack ?: it.currentTrack,
                isPlaying = ctrl.isPlaying,
                positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = ctrl.shuffleModeEnabled,
                repeatMode = ctrl.repeatMode
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val ctrl = controller
                if (ctrl != null) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    _state.value.currentTrack?.let { track ->
                        if (pos > 0L && pos % 5000L < 550L) {
                            repository.updatePlaybackProgress(track.uri, pos)
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
