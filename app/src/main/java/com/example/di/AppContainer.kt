package com.example.di

import android.content.Context
import com.example.data.local.MediaXDatabase
import com.example.data.preferences.MediaXPreferences
import com.example.data.repository.MediaRepository
import com.example.data.scanner.MediaScanner
import com.example.data.vault.PrivateVaultManager
import com.example.playback.AudioEffectsManager
import com.example.playback.AudioPlayerController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MediaXDatabase by lazy { MediaXDatabase.getInstance(appContext) }
    val preferences: MediaXPreferences by lazy { MediaXPreferences(appContext) }
    val scanner: MediaScanner by lazy { MediaScanner(appContext) }
    val vaultManager: PrivateVaultManager by lazy { PrivateVaultManager(appContext) }
    val repository: MediaRepository by lazy {
        MediaRepository(
            dao = database.mediaDao(),
            scanner = scanner,
            vaultManager = vaultManager
        )
    }
    val audioEffectsManager: AudioEffectsManager by lazy { AudioEffectsManager() }
    val audioPlayerController: AudioPlayerController by lazy {
        AudioPlayerController(appContext, repository)
    }
}
