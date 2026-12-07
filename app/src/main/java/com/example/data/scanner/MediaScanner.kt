package com.example.data.scanner

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.MediaFolderEntity
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class MediaScanner(private val context: Context) {

    private val thumbDir: File by lazy {
        File(context.cacheDir, "thumbs").apply { mkdirs() }
    }

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "flv", "wmv", "3gp", "m4v", "ts", "mts", "m2ts", "vob"
    )
    private val audioExtensions = setOf(
        "mp3", "flac", "aac", "m4a", "wav", "ogg", "opus", "wma", "alac", "aiff", "mid"
    )

    suspend fun scanFolderTree(
        treeUri: Uri,
        existingByUri: Map<String, MediaItemEntity>,
        forceFullRescan: Boolean = false
    ): Pair<MediaFolderEntity, List<MediaItemEntity>> = withContext(Dispatchers.IO) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
            // Persistable permission may not be granted for temporary URIs
        }

        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        val folderName = rootDoc?.name ?: treeUri.lastPathSegment ?: "Media Folder"
        val discovered = mutableListOf<MediaItemEntity>()

        if (rootDoc != null && rootDoc.exists()) {
            traverseDocumentTree(
                doc = rootDoc,
                rootTreeUri = treeUri.toString(),
                rootFolderName = folderName,
                existingByUri = existingByUri,
                forceFullRescan = forceFullRescan,
                out = discovered
            )
        }

        val videoCount = discovered.count { it.mediaType == MediaType.VIDEO }
        val audioCount = discovered.count { it.mediaType == MediaType.AUDIO }
        val totalSize = discovered.sumOf { it.sizeBytes }

        val folder = MediaFolderEntity(
            treeUri = treeUri.toString(),
            displayName = folderName,
            itemCount = discovered.size,
            videoCount = videoCount,
            audioCount = audioCount,
            totalSizeBytes = totalSize,
            lastScannedMs = System.currentTimeMillis()
        )
        folder to discovered
    }

    private fun traverseDocumentTree(
        doc: DocumentFile,
        rootTreeUri: String,
        rootFolderName: String,
        existingByUri: Map<String, MediaItemEntity>,
        forceFullRescan: Boolean,
        out: MutableList<MediaItemEntity>
    ) {
        val children = try {
            doc.listFiles()
        } catch (_: Exception) {
            emptyArray()
        }
        for (child in children) {
            if (child.isDirectory) {
                traverseDocumentTree(
                    doc = child,
                    rootTreeUri = rootTreeUri,
                    rootFolderName = rootFolderName,
                    existingByUri = existingByUri,
                    forceFullRescan = forceFullRescan,
                    out = out
                )
            } else if (child.isFile) {
                val name = child.name ?: continue
                val mime = child.type.orEmpty()
                val type = detectMediaType(name, mime) ?: continue
                val uriStr = child.uri.toString()
                val lastMod = child.lastModified()
                val size = child.length()
                val existing = existingByUri[uriStr]

                if (!forceFullRescan && existing != null &&
                    existing.lastModifiedMs == lastMod &&
                    existing.sizeBytes == size
                ) {
                    out.add(existing)
                } else {
                    val entity = extractMetadata(
                        uri = child.uri,
                        displayName = name,
                        mediaType = type,
                        folderUri = rootTreeUri,
                        folderName = doc.name ?: rootFolderName,
                        sizeBytes = size,
                        mimeType = mime,
                        lastModifiedMs = lastMod,
                        existing = existing
                    )
                    out.add(entity)
                }
            }
        }
    }

    suspend fun inspectPickedUri(
        uri: Uri,
        forcedType: MediaType? = null,
        existing: MediaItemEntity? = null
    ): MediaItemEntity? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Photo Picker URIs are non-persistable; still readable in session or copied to vault
        }

        var displayName = uri.lastPathSegment ?: "Media File"
        var sizeBytes = 0L
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
        }

        val mime = context.contentResolver.getType(uri).orEmpty()
        val mediaType = forcedType ?: detectMediaType(displayName, mime) ?: return@withContext null

        extractMetadata(
            uri = uri,
            displayName = displayName,
            mediaType = mediaType,
            folderUri = "picked_imports",
            folderName = "Imported Media",
            sizeBytes = sizeBytes,
            mimeType = mime,
            lastModifiedMs = System.currentTimeMillis(),
            existing = existing
        )
    }

    private fun detectMediaType(fileName: String, mimeType: String): MediaType? {
        if (mimeType.startsWith("video/")) return MediaType.VIDEO
        if (mimeType.startsWith("audio/")) return MediaType.AUDIO
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when {
            ext in videoExtensions -> MediaType.VIDEO
            ext in audioExtensions -> MediaType.AUDIO
            else -> null
        }
    }

    private fun extractMetadata(
        uri: Uri,
        displayName: String,
        mediaType: MediaType,
        folderUri: String,
        folderName: String,
        sizeBytes: Long,
        mimeType: String,
        lastModifiedMs: Long,
        existing: MediaItemEntity?
    ): MediaItemEntity {
        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var width = 0
        var height = 0
        var bitrate = 0L
        var artist = ""
        var album = ""
        var detectedMime = mimeType
        var thumbPath: String? = existing?.thumbnailPath

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: 0L
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
            if (detectedMime.isBlank()) {
                detectedMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            }

            if (thumbPath == null || !File(thumbPath).exists()) {
                thumbPath = if (mediaType == MediaType.VIDEO) {
                    val frameTimeUs = if (durationMs > 4000L) (durationMs * 1000L) / 4L else 0L
                    val bitmap = retriever.getFrameAtTime(
                        frameTimeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                    bitmap?.let { saveThumbnail(uri.toString(), it) }
                } else {
                    val artBytes = retriever.embeddedPicture
                    artBytes?.let { saveRawArt(uri.toString(), it) }
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val ext = displayName.substringAfterLast('.', "").uppercase()
        val codecLabel = when {
            detectedMime.contains("matroska", ignoreCase = true) || ext == "MKV" -> "MKV"
            detectedMime.contains("mp4", ignoreCase = true) || ext == "MP4" -> "MP4"
            detectedMime.contains("webm", ignoreCase = true) || ext == "WEBM" -> "WebM"
            detectedMime.contains("avi", ignoreCase = true) || ext == "AVI" -> "AVI"
            detectedMime.contains("flac", ignoreCase = true) || ext == "FLAC" -> "FLAC"
            detectedMime.contains("mpeg", ignoreCase = true) || ext == "MP3" -> "MP3"
            ext.isNotBlank() -> ext
            else -> if (mediaType == MediaType.VIDEO) "VIDEO" else "AUDIO"
        }

        return MediaItemEntity(
            uri = uri.toString(),
            title = displayName.substringBeforeLast('.').ifBlank { displayName },
            mediaType = mediaType,
            folderUri = folderUri,
            folderName = folderName,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            mimeType = detectedMime,
            codecInfo = codecLabel,
            bitrateBps = bitrate,
            artist = artist.ifBlank { "Unknown Artist" },
            album = album.ifBlank { folderName },
            dateAddedMs = existing?.dateAddedMs ?: System.currentTimeMillis(),
            lastModifiedMs = lastModifiedMs,
            lastPlayedMs = existing?.lastPlayedMs ?: 0L,
            resumePositionMs = existing?.resumePositionMs ?: 0L,
            isFavorite = existing?.isFavorite ?: false,
            isInVault = existing?.isInVault ?: false,
            isNetworkStream = false,
            thumbnailPath = thumbPath
        )
    }

    private fun saveThumbnail(uriKey: String, bitmap: Bitmap): String? {
        return try {
            val file = File(thumbDir, "${sha256(uriKey)}.jpg")
            val scaled = scaleDownBitmap(bitmap, 480)
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun saveRawArt(uriKey: String, bytes: ByteArray): String? {
        return try {
            val file = File(thumbDir, "${sha256(uriKey)}.jpg")
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = w.toFloat() / h.toFloat()
        val (nw, nh) = if (ratio >= 1f) {
            maxDim to (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxDim * ratio).toInt().coerceAtLeast(1) to maxDim
        }
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }
}
