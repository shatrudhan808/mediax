package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {

    @Query("SELECT * FROM media_items WHERE isInVault = 0 ORDER BY dateAddedMs DESC")
    fun observeAllVisibleMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = :type AND isInVault = 0 ORDER BY dateAddedMs DESC")
    fun observeMediaByType(type: MediaType): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE folderUri = :folderUri AND isInVault = 0 ORDER BY title ASC")
    fun observeMediaByFolder(folderUri: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isInVault = 1 ORDER BY dateAddedMs DESC")
    fun observeVaultMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE lastPlayedMs > 0 AND isInVault = 0 ORDER BY lastPlayedMs DESC LIMIT 12")
    fun observeContinueMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE uri = :uri LIMIT 1")
    suspend fun getMediaByUri(uri: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE folderUri = :folderUri")
    suspend fun getMediaByFolderOnce(folderUri: String): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaItems(items: List<MediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaItem(item: MediaItemEntity)

    @Query("UPDATE media_items SET resumePositionMs = :positionMs, lastPlayedMs = :playedAtMs WHERE uri = :uri")
    suspend fun updatePlaybackProgress(uri: String, positionMs: Long, playedAtMs: Long)

    @Query("UPDATE media_items SET isFavorite = :isFavorite WHERE uri = :uri")
    suspend fun updateFavorite(uri: String, isFavorite: Boolean)

    @Query("UPDATE media_items SET isInVault = :inVault, uri = :newUri WHERE uri = :oldUri")
    suspend fun updateVaultTransfer(oldUri: String, newUri: String, inVault: Boolean)

    @Query("DELETE FROM media_items WHERE uri = :uri")
    suspend fun deleteMediaByUri(uri: String)

    @Query("DELETE FROM media_items WHERE folderUri = :folderUri AND isInVault = 0")
    suspend fun deleteMediaByFolder(folderUri: String)

    // Folders
    @Query("SELECT * FROM media_folders ORDER BY lastScannedMs DESC")
    fun observeFolders(): Flow<List<MediaFolderEntity>>

    @Query("SELECT * FROM media_folders")
    suspend fun getFoldersOnce(): List<MediaFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: MediaFolderEntity)

    @Query("DELETE FROM media_folders WHERE treeUri = :treeUri")
    suspend fun deleteFolder(treeUri: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToPlaylist(crossRef: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaUri = :mediaUri")
    suspend fun removeFromPlaylist(playlistId: Long, mediaUri: String)

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playlist_items p ON m.uri = p.mediaUri
        WHERE p.playlistId = :playlistId AND m.isInVault = 0
        ORDER BY p.addedAtMs ASC
        """
    )
    fun observePlaylistTracks(playlistId: Long): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM playlist_items")
    fun observeAllPlaylistEntries(): Flow<List<PlaylistItemEntity>>
}
