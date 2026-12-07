package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaType
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.NetworkStreamDialog
import com.example.ui.navigation.FolderDetailRoute
import com.example.ui.navigation.FoldersRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.MusicRoute
import com.example.ui.navigation.NowPlayingRoute
import com.example.ui.navigation.OnboardingRoute
import com.example.ui.navigation.PrivateVaultRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.VideoPlayerRoute
import com.example.ui.navigation.VideosRoute
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.MediaXTheme

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaXApp(
    viewModel: MainViewModel,
    widthSizeClass: WindowWidthSizeClass
) {
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
    val effectsState by viewModel.audioEffectsState.collectAsStateWithLifecycle()
    val codecDiagnostics by viewModel.codecDiagnostics.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    var showStreamDialog by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        treeUri?.let { viewModel.linkFolder(it) }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        viewModel.importPickedMedia(uris, MediaType.VIDEO)
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importPickedMedia(uris, MediaType.AUDIO)
    }

    val vaultImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importToVault(uris)
    }

    LaunchedEffect(uiState.statusBanner) {
        uiState.statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val topDestinations = remember {
        listOf(
            TopLevelDestination(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelDestination(VideosRoute, "Videos", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_videos"),
            TopLevelDestination(MusicRoute, "Music", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_music"),
            TopLevelDestination(FoldersRoute, "Folders", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_folders"),
            TopLevelDestination(SettingsRoute, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val isTopLevel = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<VideosRoute>() ||
            dest.hasRoute<MusicRoute>() ||
            dest.hasRoute<FoldersRoute>() ||
            dest.hasRoute<SettingsRoute>()
    } ?: false

    val useNavRail = widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openVideoPlayer(item: MediaItemEntity) {
        viewModel.audioController.pauseForVideoPlayback()
        navController.navigate(VideoPlayerRoute(item.uri))
    }

    val startDestination: Any = if (settings.onboardingCompleted) HomeRoute else OnboardingRoute

    MediaXTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isTopLevel) {
                    val title = when {
                        currentDestination?.hasRoute<VideosRoute>() == true -> "Videos"
                        currentDestination?.hasRoute<MusicRoute>() == true -> "Music"
                        currentDestination?.hasRoute<FoldersRoute>() == true -> "Folders"
                        currentDestination?.hasRoute<SettingsRoute>() == true -> "Settings"
                        else -> "MediaX"
                    }
                    TopAppBar(
                        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        actions = {
                            IconButton(
                                onClick = { navController.navigate(PrivateVaultRoute) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_vault_button")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = "Private Vault")
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (isTopLevel) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MiniAudioPlayerBar(
                            playbackState = audioState,
                            onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                            onNext = { viewModel.audioController.next() },
                            onOpenNowPlaying = { navController.navigate(NowPlayingRoute) }
                        )
                        if (!useNavRail) {
                            NavigationBar {
                                topDestinations.forEach { dest ->
                                    val selected = when (dest.route) {
                                        HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                                        VideosRoute -> currentDestination?.hasRoute<VideosRoute>() == true
                                        MusicRoute -> currentDestination?.hasRoute<MusicRoute>() == true
                                        FoldersRoute -> currentDestination?.hasRoute<FoldersRoute>() == true
                                        SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                                        else -> false
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        topDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                                VideosRoute -> currentDestination?.hasRoute<VideosRoute>() == true
                                MusicRoute -> currentDestination?.hasRoute<MusicRoute>() == true
                                FoldersRoute -> currentDestination?.hasRoute<FoldersRoute>() == true
                                SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination
                    ) {
                        composable<OnboardingRoute> {
                            OnboardingScreen(
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onFinish = {
                                    viewModel.completeOnboarding()
                                    navController.navigate(HomeRoute) {
                                        popUpTo<OnboardingRoute> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<HomeRoute> {
                            HomeScreen(
                                uiState = uiState,
                                codecDiagnostics = codecDiagnostics,
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onPickVideos = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onOpenStreamDialog = { showStreamDialog = true },
                                onOpenVault = { navController.navigate(PrivateVaultRoute) },
                                onRescanFolders = { viewModel.rescanFolders() },
                                onPlayVideo = ::openVideoPlayer,
                                onPlayAudio = { item -> viewModel.playAudioTracks(listOf(item), 0) },
                                onNavigateToVideos = { navigateTopLevel(VideosRoute) },
                                onNavigateToMusic = { navigateTopLevel(MusicRoute) }
                            )
                        }

                        composable<VideosRoute> {
                            VideosScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::setSearchQuery,
                                onSortChange = viewModel::setSortOption,
                                onFilterChange = viewModel::setVideoFilter,
                                onToggleLayout = viewModel::toggleGridLayout,
                                onPickVideos = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onPlayVideo = ::openVideoPlayer,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onMoveToVault = viewModel::moveToPrivateVault,
                                onDeleteVideo = { viewModel.deleteMediaItem(it.uri) }
                            )
                        }

                        composable<MusicRoute> {
                            MusicScreen(
                                uiState = uiState,
                                audioState = audioState,
                                effectsState = effectsState,
                                onSearchChange = viewModel::setSearchQuery,
                                onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onPlayTracks = viewModel::playAudioTracks,
                                onEnqueueTrack = viewModel::enqueueAudio,
                                onMoveToVault = viewModel::moveToPrivateVault,
                                onDeleteTrack = { viewModel.deleteMediaItem(it.uri) },
                                onCreatePlaylist = viewModel::createPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                                onApplyEqPreset = viewModel::applyEqualizerPreset,
                                onSetEqBand = viewModel.audioEffectsManager::setBandLevel,
                                onSetBassBoost = viewModel::setBassBoost,
                                onSetSleepTimer = viewModel.audioController::setSleepTimer
                            )
                        }

                        composable<FoldersRoute> {
                            FoldersScreen(
                                uiState = uiState,
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onRescanAll = { viewModel.rescanFolders() },
                                onOpenFolder = { folder ->
                                    navController.navigate(
                                        FolderDetailRoute(folder.treeUri, folder.displayName)
                                    )
                                },
                                onRemoveFolder = { folder -> viewModel.removeFolder(folder.treeUri) }
                            )
                        }

                        composable<FolderDetailRoute> { entry ->
                            val route = entry.toRoute<FolderDetailRoute>()
                            val folderItems by viewModel.observeFolderMedia(route.folderUri)
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            FolderDetailScreen(
                                folderName = route.folderName,
                                items = folderItems,
                                onBack = { navController.popBackStack() },
                                onPlayVideo = ::openVideoPlayer,
                                onPlayAudio = viewModel::playAudioTracks,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onMoveToVault = viewModel::moveToPrivateVault,
                                onDeleteItem = { viewModel.deleteMediaItem(it.uri) }
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                settings = settings,
                                codecDiagnostics = codecDiagnostics,
                                onThemeModeChange = viewModel::setThemeMode,
                                onAccentPresetChange = viewModel::setAccentPreset,
                                onDefaultSpeedChange = viewModel::setDefaultPlaybackSpeed,
                                onDefaultAspectRatioChange = viewModel::setDefaultAspectRatio,
                                onGesturesToggle = viewModel::setSwipeGesturesEnabled,
                                onDoubleTapSeekChange = viewModel::setDoubleTapSeekSeconds,
                                onSoftwareDecoderToggle = viewModel::setSoftwareDecoderFallback,
                                onSetVaultPin = viewModel::setVaultPin,
                                onOpenVault = { navController.navigate(PrivateVaultRoute) }
                            )
                        }

                        composable<VideoPlayerRoute> { entry ->
                            val route = entry.toRoute<VideoPlayerRoute>()
                            var mediaItem by remember { mutableStateOf<MediaItemEntity?>(null) }
                            var resolvedUri by remember { mutableStateOf<Uri?>(null) }

                            LaunchedEffect(route.mediaUri) {
                                val loaded = viewModel.getMediaByUri(route.mediaUri)
                                mediaItem = loaded
                                resolvedUri = if (loaded != null) {
                                    viewModel.resolvePlayableUri(loaded)
                                } else {
                                    Uri.parse(route.mediaUri)
                                }
                            }

                            VideoPlayerScreen(
                                mediaItem = mediaItem,
                                resolvedUri = resolvedUri,
                                settings = settings,
                                onSaveProgress = viewModel::updatePlaybackProgress,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<NowPlayingRoute> {
                            NowPlayingScreen(
                                playbackState = audioState,
                                effectsState = effectsState,
                                onBack = { navController.popBackStack() },
                                onTogglePlayPause = viewModel.audioController::togglePlayPause,
                                onSeekTo = viewModel.audioController::seekTo,
                                onNext = viewModel.audioController::next,
                                onPrevious = viewModel.audioController::previous,
                                onToggleShuffle = viewModel.audioController::toggleShuffle,
                                onCycleRepeat = viewModel.audioController::cycleRepeatMode,
                                onJumpToQueueIndex = viewModel.audioController::jumpToQueueIndex,
                                onRemoveFromQueue = viewModel.audioController::removeFromQueue,
                                onApplyEqPreset = viewModel::applyEqualizerPreset,
                                onSetEqBand = viewModel.audioEffectsManager::setBandLevel,
                                onSetBassBoost = viewModel::setBassBoost,
                                onSetSleepTimer = viewModel.audioController::setSleepTimer
                            )
                        }

                        composable<PrivateVaultRoute> {
                            PrivateVaultScreen(
                                isUnlocked = uiState.isVaultUnlocked,
                                savedPin = settings.vaultPin,
                                vaultItems = uiState.vaultItems,
                                onUnlock = viewModel::unlockVault,
                                onLock = viewModel::lockVault,
                                onBack = { navController.popBackStack() },
                                onImportToVault = { vaultImportLauncher.launch(arrayOf("video/*", "audio/*")) },
                                onPlayVideo = ::openVideoPlayer,
                                onPlayAudio = viewModel::playAudioTracks,
                                onDeleteItem = { viewModel.deleteMediaItem(it.uri) }
                            )
                        }
                    }
                }
            }
        }

        if (showStreamDialog) {
            NetworkStreamDialog(
                onDismiss = { showStreamDialog = false },
                onConfirm = { title, url, type ->
                    viewModel.addNetworkStream(title, url, type) { entity ->
                        if (type == MediaType.VIDEO) {
                            openVideoPlayer(entity)
                        } else {
                            viewModel.playAudioTracks(listOf(entity), 0)
                        }
                    }
                }
            )
        }
    }
}
