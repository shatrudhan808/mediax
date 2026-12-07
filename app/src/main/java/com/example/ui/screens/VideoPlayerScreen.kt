package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.MediaItemEntity
import com.example.data.model.AspectRatioMode
import com.example.data.preferences.UserSettings
import com.example.ui.Formatters
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayerScreen(
    mediaItem: MediaItemEntity?,
    resolvedUri: Uri?,
    settings: UserSettings,
    onSaveProgress: (String, Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(mediaItem?.resumePositionMs ?: 0L) }
    var durationMs by remember { mutableLongStateOf(mediaItem?.durationMs ?: 0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultPlaybackSpeed) }
    var aspectMode by remember { mutableStateOf(settings.defaultAspectRatio) }
    var tracksState by remember { mutableStateOf(Tracks.EMPTY) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }

    var showSpeedSheet by remember { mutableStateOf(false) }
    var showAudioTrackSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showDiagnosticDialog by remember { mutableStateOf(false) }
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragPos by remember { mutableFloatStateOf(0f) }

    val exoPlayer = remember(resolvedUri, retryToken, settings.softwareDecoderFallback) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(
                if (settings.softwareDecoderFallback) {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                } else {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                }
            )
            setEnableDecoderFallback(settings.softwareDecoderFallback)
        }
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .setUsage(C.USAGE_MEDIA)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                setPlaybackSpeed(playbackSpeed)
            }
    }

    LaunchedEffect(exoPlayer, resolvedUri, mediaItem) {
        if (resolvedUri != null) {
            errorMessage = null
            exoPlayer.setMediaItem(MediaItem.fromUri(resolvedUri))
            val resumePos = mediaItem?.resumePositionMs ?: 0L
            if (resumePos > 1500L) {
                exoPlayer.seekTo(resumePos)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                tracksState = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = "${error.errorCodeName}: ${error.localizedMessage ?: "Unsupported or unreadable stream"}"
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            mediaItem?.let { onSaveProgress(it.uri, pos) }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Periodic progress & HUD auto-hide
    LaunchedEffect(exoPlayer, isPlaying) {
        while (true) {
            if (!isDraggingSlider) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            }
            if (isPlaying && mediaItem != null && currentPosMs > 0L) {
                onSaveProgress(mediaItem.uri, currentPosMs)
            }
            delay(1000L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(4000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureHudLabel) {
        if (gestureHudLabel != null) {
            delay(1200L)
            gestureHudLabel = null
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val videoBoxModifier = when (aspectMode) {
            AspectRatioMode.RATIO_16_9 -> Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .align(Alignment.Center)
            AspectRatioMode.RATIO_4_3 -> Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .align(Alignment.Center)
            else -> Modifier.fillMaxSize()
        }

        val resizeMode = when (aspectMode) {
            AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = resizeMode
                view.keepScreenOn = isPlaying
            },
            modifier = videoBoxModifier
        )

        // Gesture capture layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, settings.swipeGesturesEnabled, settings.doubleTapSeekSeconds) {
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                        },
                        onDoubleTap = { offset ->
                            if (isLocked) return@detectTapGestures
                            val deltaMs = settings.doubleTapSeekSeconds * 1000L
                            if (offset.x < containerWidthPx / 2f) {
                                val next = (exoPlayer.currentPosition - deltaMs).coerceAtLeast(0L)
                                exoPlayer.seekTo(next)
                                gestureHudLabel = "-${settings.doubleTapSeekSeconds}s"
                            } else {
                                val cap = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val next = (exoPlayer.currentPosition + deltaMs).coerceAtMost(cap)
                                exoPlayer.seekTo(next)
                                gestureHudLabel = "+${settings.doubleTapSeekSeconds}s"
                            }
                        }
                    )
                }
                .pointerInput(isLocked, settings.swipeGesturesEnabled) {
                    if (isLocked || !settings.swipeGesturesEnabled) return@pointerInput
                    var dragStartX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            dragStartX = startOffset.x
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val deltaRatio = -dragAmount / (containerHeightPx * 0.65f)
                            if (dragStartX < containerWidthPx / 2f) {
                                // Brightness
                                val win = activity?.window
                                if (win != null) {
                                    val lp = win.attributes
                                    val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                    val next = (cur + deltaRatio).coerceIn(0.02f, 1.0f)
                                    lp.screenBrightness = next
                                    win.attributes = lp
                                    gestureHudLabel = "Brightness ${(next * 100).toInt()}%"
                                }
                            } else {
                                // Volume
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (deltaRatio > 0.03f) 1 else if (deltaRatio < -0.03f) -1 else 0
                                if (step != 0) {
                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    val pct = ((nextVol.toFloat() / maxVol.toFloat()) * 100).toInt()
                                    gestureHudLabel = "Volume $pct%"
                                }
                            }
                        }
                    )
                }
                .pointerInput(isLocked) {
                    if (isLocked) return@pointerInput
                    var accumulatedSeekMs = 0L
                    detectHorizontalDragGestures(
                        onDragStart = { accumulatedSeekMs = 0L },
                        onHorizontalDrag = { _, dragAmount ->
                            accumulatedSeekMs += ((dragAmount / containerWidthPx) * 60_000L).toLong()
                            val sec = accumulatedSeekMs / 1000L
                            gestureHudLabel = if (sec >= 0) "Seek +${sec}s" else "Seek ${sec}s"
                        },
                        onDragEnd = {
                            if (accumulatedSeekMs != 0L) {
                                val target = (exoPlayer.currentPosition + accumulatedSeekMs)
                                    .coerceIn(0L, exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE)
                                exoPlayer.seekTo(target)
                            }
                        }
                    )
                }
        )

        // Gesture feedback pill
        gestureHudLabel?.let { label ->
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Playback Error Overlay
        errorMessage?.let { err ->
            Surface(
                color = Color.Black.copy(alpha = 0.88f),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("Playback Error", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(err, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCCCCCC))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            errorMessage = null
                            retryToken++
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                        TextButton(onClick = { showDiagnosticDialog = true }) {
                            Text("Diagnostics", color = Color.White)
                        }
                    }
                }
            }
        }

        // Player Controls HUD
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    FilledIconButton(
                        onClick = { isLocked = false },
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Unlock screen")
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top HUD bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mediaItem?.title ?: "MediaX Video",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val badge = Formatters.resolutionBadge(mediaItem?.width ?: 0, mediaItem?.height ?: 0)
                            Text(
                                text = listOfNotNull(mediaItem?.codecInfo?.takeIf { it.isNotBlank() }, badge).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB5C0D8)
                            )
                        }

                        IconButton(onClick = { showAudioTrackSheet = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Audiotrack, contentDescription = "Audio tracks", tint = Color.White)
                        }
                        IconButton(onClick = { showSubtitleSheet = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                        }
                        IconButton(onClick = { showDiagnosticDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Info, contentDescription = "Format diagnostics", tint = Color.White)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                            IconButton(
                                onClick = {
                                    try {
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                        activity.enterPictureInPictureMode(params)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                            }
                        }
                    }

                    // Center transport
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "Seek back 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }

                        FilledIconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("video_play_pause_button"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val cap = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(cap)
                                exoPlayer.seekTo(target)
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "Seek forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }

                    // Bottom Scrubber & Options
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val dur = durationMs.coerceAtLeast(1L)
                        val displayPos = if (isDraggingSlider) sliderDragPos.toLong() else currentPosMs
                        Slider(
                            value = displayPos.toFloat().coerceIn(0f, dur.toFloat()),
                            onValueChange = {
                                isDraggingSlider = true
                                sliderDragPos = it
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                exoPlayer.seekTo(sliderDragPos.toLong())
                            },
                            valueRange = 0f..dur.toFloat(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${Formatters.formatDuration(displayPos)} / ${Formatters.formatDuration(durationMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { showSpeedSheet = true }) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${playbackSpeed}x", color = Color.White)
                                }
                                TextButton(onClick = {
                                    val entries = AspectRatioMode.entries
                                    aspectMode = entries[(entries.indexOf(aspectMode) + 1) % entries.size]
                                }) {
                                    Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(aspectMode.label, color = Color.White)
                                }
                                IconButton(
                                    onClick = {
                                        activity?.let { act ->
                                            act.requestedOrientation =
                                                if (act.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
                                                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                                } else {
                                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                                }
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate screen", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { isLocked = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = "Lock controls", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedSheet) {
        ModalBottomSheet(onDismissRequest = { showSpeedSheet = false }) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge)
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                playbackSpeed = speed
                                exoPlayer.setPlaybackSpeed(speed)
                                showSpeedSheet = false
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = playbackSpeed == speed, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${speed}x", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (showAudioTrackSheet) {
        TrackSelectorSheet(
            title = "Audio Tracks",
            tracks = tracksState,
            trackType = C.TRACK_TYPE_AUDIO,
            allowDisable = false,
            onDisable = {},
            onSelectTrack = { group, index ->
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
                    .build()
                showAudioTrackSheet = false
            },
            onDismiss = { showAudioTrackSheet = false }
        )
    }

    if (showSubtitleSheet) {
        TrackSelectorSheet(
            title = "Subtitles",
            tracks = tracksState,
            trackType = C.TRACK_TYPE_TEXT,
            allowDisable = true,
            onDisable = {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                showSubtitleSheet = false
            },
            onSelectTrack = { group, index ->
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
                    .build()
                showSubtitleSheet = false
            },
            onDismiss = { showSubtitleSheet = false }
        )
    }

    if (showDiagnosticDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticDialog = false },
            title = { Text("Stream & Format Diagnostics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Title: ${mediaItem?.title ?: "Stream"}")
                    Text("Container / Codec: ${mediaItem?.codecInfo ?: "Unknown"}")
                    Text("MIME: ${mediaItem?.mimeType?.ifBlank { "Auto-detected" }}")
                    Text("Resolution: ${mediaItem?.width ?: 0} x ${mediaItem?.height ?: 0}")
                    Text("Bitrate: ${Formatters.formatBitrate(mediaItem?.bitrateBps ?: 0L)}")
                    Text("Decoder Fallback: ${if (settings.softwareDecoderFallback) "Enabled" else "Hardware Preferred"}")
                }
            },
            confirmButton = {
                TextButton(onClick = { showDiagnosticDialog = false }) { Text("Close") }
            }
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackSelectorSheet(
    title: String,
    tracks: Tracks,
    trackType: Int,
    allowDisable: Boolean,
    onDisable: () -> Unit,
    onSelectTrack: (Tracks.Group, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val matchingGroups = tracks.groups.filter { it.type == trackType }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (allowDisable) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDisable)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val noneSelected = matchingGroups.none { group ->
                        (0 until group.length).any { group.isTrackSelected(it) }
                    }
                    RadioButton(selected = noneSelected, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Off")
                }
            }

            if (matchingGroups.isEmpty()) {
                Text(
                    text = "No embedded ${title.lowercase()} found in this media container.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                matchingGroups.forEachIndexed { gIdx, group ->
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val label = listOfNotNull(
                            format.label,
                            format.language?.uppercase(),
                            format.sampleMimeType
                        ).joinToString(" • ").ifBlank { "Track ${gIdx + 1}.${i + 1}" }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTrack(group, i) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = group.isTrackSelected(i), onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
