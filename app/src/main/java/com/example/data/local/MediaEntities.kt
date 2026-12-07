package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.MediaType

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val mediaType: MediaType,
    val folderUri: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "",
    val codecInfo: String = "",
    val bitrateBps: Long = 0L,
    val artist: String = "",
    val album: String = "",
    val dateAddedMs: Long = System.currentTimeMillis(),
    val lastModifiedMs: Long = 0L,
    val lastPlayedMs: Long = 0L,
    val resumePositionMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isInVault: Boolean = false,
    val isNetworkStream: Boolean = false,
    val thumbnailPath: String? = null
)

@Entity(tableName = "media_folders")
data class MediaFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val itemCount: Int = 0,
    val videoCount: Int = 0,
    val audioCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val lastScannedMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaUri"]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaUri: String,
    val addedAtMs: Long = System.currentTimeMillis()
)
