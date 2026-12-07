package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

@Serializable
data object HomeRoute

@Serializable
data object VideosRoute

@Serializable
data object MusicRoute

@Serializable
data object FoldersRoute

@Serializable
data class FolderDetailRoute(
    val folderUri: String,
    val folderName: String
)

@Serializable
data object SettingsRoute

@Serializable
data class VideoPlayerRoute(
    val mediaUri: String
)

@Serializable
data object NowPlayingRoute

@Serializable
data object PrivateVaultRoute
