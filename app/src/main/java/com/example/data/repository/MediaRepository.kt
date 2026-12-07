package com.example.data.repository

import android.net.Uri
import com.example.data.local.MediaDao
import com.example.data.local.MediaFolderEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.model.CodecCapabilityInfo
import com.example.data.model.MediaType
import com.example.data.scanner.CodecDiagnostics
import com.example.data.scanner.MediaScanner
import com.example.data.vault.PrivateVaultManager
import kotlinx.coroutines.flow.Flow

class MediaRepository(
    private val dao: MediaDao,
    private val scanner: MediaScanner,
    private val vaultManager: PrivateVaultManager
) {
    val allVisibleMedia: Flow<List<MediaItemEntity>> = dao.observeAllVisibleMedia()
    val videos: Flow<List<MediaItemEntity>> = dao.observeMediaByType(MediaType.VIDEO)
    val audioTracks: Flow<List<MediaItemEntity>> = dao.observeMediaByType(MediaType.AUDIO)
    val vaultMedia: Flow<List<MediaItemEntity>> = dao.observeVaultMedia()
    val continueMedia: Flow<List<MediaItemEntity>> = dao.observeContinueMedia()
    val folders: Flow<List<MediaFolderEntity>> = dao.observeFolders()
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allPlaylistEntries: Flow<List<PlaylistItemEntity>> = dao.observeAllPlaylistEntries()

    fun observeFolderMedia(folderUri: String): Flow<List<MediaItemEntity>> =
        dao.observeMediaByFolder(folderUri)

    fun observePlaylistTracks(playlistId: Long): Flow<List<MediaItemEntity>> =
        dao.observePlaylistTracks(playlistId)

    suspend fun getMediaByUri(uri: String): MediaItemEntity? = dao.getMediaByUri(uri)

    suspend fun addAndScanFolder(treeUri: Uri, forceFullRescan: Boolean = false): Int {
        val existing = dao.getMediaByFolderOnce(treeUri.toString()).associateBy { it.uri }
        val (folder, items) = scanner.scanFolderTree(treeUri, existing, forceFullRescan)
        dao.upsertFolder(folder)
        dao.deleteMediaByFolder(treeUri.toString())
        if (items.isNotEmpty()) {
            dao.upsertMediaItems(items)
        }
        return items.size
    }

    suspend fun rescanAllFolders(): Int {
        var total = 0
        val currentFolders = dao.getFoldersOnce()
        for (folder in currentFolders) {
            total += addAndScanFolder(Uri.parse(folder.treeUri), forceFullRescan = false)
        }
        return total
    }

    suspend fun removeFolder(treeUri: String) {
        dao.deleteMediaByFolder(treeUri)
        dao.deleteFolder(treeUri)
    }

    suspend fun importPickedUris(uris: List<Uri>, forcedType: MediaType? = null): Int {
        val imported = mutableListOf<MediaItemEntity>()
        for (uri in uris) {
            val existing = dao.getMediaByUri(uri.toString())
            val entity = scanner.inspectPickedUri(uri, forcedType, existing)
            if (entity != null) {
                imported.add(entity)
            }
        }
        if (imported.isNotEmpty()) {
            dao.upsertMediaItems(imported)
        }
        return imported.size
    }

    suspend fun addNetworkStream(title: String, url: String, mediaType: MediaType): MediaItemEntity {
        val trimmedUrl = url.trim()
        val inferredTitle = title.trim().ifBlank {
            trimmedUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Network Stream" }
        }
        val codec = when {
            trimmedUrl.contains(".m3u8", ignoreCase = true) -> "HLS"
            trimmedUrl.contains(".mpd", ignoreCase = true) -> "DASH"
            trimmedUrl.contains(".mkv", ignoreCase = true) -> "MKV"
            trimmedUrl.contains(".mp3", ignoreCase = true) -> "MP3"
            else -> "STREAM"
        }
        val entity = MediaItemEntity(
            uri = trimmedUrl,
            title = inferredTitle,
            mediaType = mediaType,
            folderUri = "network_streams",
            folderName = "Network Streams",
            durationMs = 0L,
            sizeBytes = 0L,
            mimeType = if (mediaType == MediaType.VIDEO) "video/*" else "audio/*",
            codecInfo = codec,
            artist = "Network Stream",
            album = codec,
            isNetworkStream = true
        )
        dao.upsertMediaItem(entity)
        return entity
    }

    suspend fun updatePlaybackProgress(uri: String, positionMs: Long) {
        dao.updatePlaybackProgress(uri, positionMs.coerceAtLeast(0L), System.currentTimeMillis())
    }

    suspend fun toggleFavorite(uri: String, currentFavorite: Boolean) {
        dao.updateFavorite(uri, !currentFavorite)
    }

    suspend fun deleteItem(uri: String) {
        val item = dao.getMediaByUri(uri)
        if (item?.isInVault == true) {
            vaultManager.deleteEncryptedFile(uri)
        }
        dao.deleteMediaByUri(uri)
    }

    suspend fun moveToPrivateVault(item: MediaItemEntity) {
        val ext = item.codecInfo.lowercase().ifBlank {
            if (item.mediaType == MediaType.VIDEO) "mp4" else "mp3"
        }
        val encryptedUri = vaultManager.importIntoVault(Uri.parse(item.uri), ext)
        dao.deleteMediaByUri(item.uri)
        dao.upsertMediaItem(
            item.copy(
                uri = encryptedUri.toString(),
                folderUri = "private_vault",
                folderName = "Private Vault",
                isInVault = true
            )
        )
    }

    suspend fun resolvePlayableUri(item: MediaItemEntity): Uri {
        return if (item.isInVault) {
            vaultManager.decryptToSessionFile(item.uri)
        } else {
            Uri.parse(item.uri)
        }
    }

    fun lockVaultSession() {
        vaultManager.clearSessionCache()
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, mediaUri: String) {
        dao.addToPlaylist(PlaylistItemEntity(playlistId = playlistId, mediaUri = mediaUri))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, mediaUri: String) {
        dao.removeFromPlaylist(playlistId, mediaUri)
    }

    fun getCodecDiagnostics(): List<CodecCapabilityInfo> = CodecDiagnostics.probeDeviceCodecs()
}
