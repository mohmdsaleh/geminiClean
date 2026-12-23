package com.vaultclean.storage.data.repository

import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.vaultclean.storage.data.model.FolderInfo
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.data.model.MediaType
import com.vaultclean.storage.data.model.StorageOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaRepository(private val context: Context) {

    suspend fun loadPhotos(): List<MediaItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<MediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.Images.Media.DISPLAY_NAME)
            add(MediaStore.Images.Media.SIZE)
            add(MediaStore.Images.Media.DATE_ADDED)
            add(MediaStore.Images.Media.DATE_MODIFIED)
            add(MediaStore.Images.Media.MIME_TYPE)
            add(MediaStore.Images.Media.BUCKET_ID)
            add(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Images.Media.WIDTH)
            add(MediaStore.Images.Media.HEIGHT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            "${MediaStore.Images.Media.IS_TRASHED} = 0 AND ${MediaStore.Images.Media.SIZE} > 0"
        } else {
            "${MediaStore.Images.Media.SIZE} > 0"
        }

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    list.add(
                        MediaItem(
                            id = id,
                            uri = uri,
                            displayName = cursor.getString(nameCol) ?: "IMG_$id.jpg",
                            sizeBytes = cursor.getLong(sizeCol),
                            dateAddedSec = cursor.getLong(addedCol),
                            dateModifiedSec = cursor.getLong(modCol),
                            mimeType = cursor.getString(mimeCol) ?: "image/jpeg",
                            bucketId = cursor.getString(bucketIdCol) ?: "root",
                            bucketName = cursor.getString(bucketNameCol) ?: "Internal Storage",
                            relativePath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else "",
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            mediaType = MediaType.PHOTO
                        )
                    )
                }
            }
        }
        list
    }

    suspend fun loadVideos(): List<MediaItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<MediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.DATE_MODIFIED)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.BUCKET_ID)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            "${MediaStore.Video.Media.IS_TRASHED} = 0 AND ${MediaStore.Video.Media.SIZE} > 0"
        } else {
            "${MediaStore.Video.Media.SIZE} > 0"
        }

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    list.add(
                        MediaItem(
                            id = id,
                            uri = uri,
                            displayName = cursor.getString(nameCol) ?: "VID_$id.mp4",
                            sizeBytes = cursor.getLong(sizeCol),
                            dateAddedSec = cursor.getLong(addedCol),
                            dateModifiedSec = cursor.getLong(modCol),
                            mimeType = cursor.getString(mimeCol) ?: "video/mp4",
                            bucketId = cursor.getString(bucketIdCol) ?: "root",
                            bucketName = cursor.getString(bucketNameCol) ?: "Videos",
                            relativePath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else "",
                            durationMs = cursor.getLong(durCol),
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            mediaType = MediaType.VIDEO
                        )
                    )
                }
            }
        }
        list
    }

    suspend fun loadDocuments(): List<MediaItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<MediaItem>()
        val collection = MediaStore.Files.getContentUri("external")

        val projection = buildList {
            add(MediaStore.Files.FileColumns._ID)
            add(MediaStore.Files.FileColumns.DISPLAY_NAME)
            add(MediaStore.Files.FileColumns.SIZE)
            add(MediaStore.Files.FileColumns.DATE_ADDED)
            add(MediaStore.Files.FileColumns.DATE_MODIFIED)
            add(MediaStore.Files.FileColumns.MIME_TYPE)
            add(MediaStore.Files.FileColumns.BUCKET_ID)
            add(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Files.FileColumns.RELATIVE_PATH)
            }
        }.toTypedArray()

        val docMimeSelection = buildString {
            append("${MediaStore.Files.FileColumns.MEDIA_TYPE} = ${MediaStore.Files.FileColumns.MEDIA_TYPE_NONE}")
            append(" AND ${MediaStore.Files.FileColumns.SIZE} > 0")
            append(" AND (${MediaStore.Files.FileColumns.MIME_TYPE} LIKE 'application/%' OR ${MediaStore.Files.FileColumns.MIME_TYPE} LIKE 'text/%')")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                append(" AND ${MediaStore.Files.FileColumns.IS_TRASHED} = 0")
            }
        }

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                docMimeSelection,
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val uri = ContentUris.withAppendedId(collection, id)
                    list.add(
                        MediaItem(
                            id = id,
                            uri = uri,
                            displayName = name,
                            sizeBytes = cursor.getLong(sizeCol),
                            dateAddedSec = cursor.getLong(addedCol),
                            dateModifiedSec = cursor.getLong(modCol),
                            mimeType = cursor.getString(mimeCol) ?: "application/octet-stream",
                            bucketId = cursor.getString(bucketIdCol) ?: "docs",
                            bucketName = cursor.getString(bucketNameCol) ?: "Documents",
                            relativePath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else "",
                            mediaType = MediaType.DOCUMENT
                        )
                    )
                }
            }
        }
        list
    }

    fun computeStorageOverview(
        photos: List<MediaItem>,
        videos: List<MediaItem>,
        documents: List<MediaItem>
    ): StorageOverview {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = (total - free).coerceAtLeast(0L)

        val screenshots = photos.filter { it.isScreenshot }
        val all = photos + videos + documents
        val largeThreshold = 25L * 1024L * 1024L // 25 MB
        val largeFiles = all.filter { it.sizeBytes >= largeThreshold }

        return StorageOverview(
            totalBytes = total,
            usedBytes = used,
            freeBytes = free,
            photosBytes = photos.sumOf { it.sizeBytes },
            photosCount = photos.size,
            videosBytes = videos.sumOf { it.sizeBytes },
            videosCount = videos.size,
            documentsBytes = documents.sumOf { it.sizeBytes },
            documentsCount = documents.size,
            screenshotsBytes = screenshots.sumOf { it.sizeBytes },
            screenshotsCount = screenshots.size,
            largeFilesBytes = largeFiles.sumOf { it.sizeBytes },
            largeFilesCount = largeFiles.size
        )
    }

    fun buildFolderList(items: List<MediaItem>, mediaType: MediaType): List<FolderInfo> {
        return items.groupBy { it.bucketId }
            .map { (bucketId, bucketItems) ->
                val first = bucketItems.first()
                FolderInfo(
                    bucketId = bucketId,
                    name = first.bucketName,
                    relativePath = first.relativePath,
                    itemCount = bucketItems.size,
                    totalSizeBytes = bucketItems.sumOf { it.sizeBytes },
                    coverUri = first.uri,
                    mediaType = mediaType
                )
            }
            .sortedByDescending { it.totalSizeBytes }
    }

    /**
     * Copies items into a target subfolder under Pictures/, Movies/, or Documents/.
     * Returns the URIs of the original items that were successfully copied (so the caller
     * can request trash/delete on originals via Scoped Storage).
     */
    suspend fun copyItemsToFolder(
        items: List<MediaItem>,
        targetFolderName: String
    ): List<Uri> = withContext(Dispatchers.IO) {
        val cleanName = targetFolderName.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (cleanName.isBlank()) return@withContext emptyList()

        val copiedOriginals = mutableListOf<Uri>()
        for (item in items) {
            val success = runCatching {
                val (collection, baseDir) = when (item.mediaType) {
                    MediaType.PHOTO -> Pair(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        Environment.DIRECTORY_PICTURES
                    )
                    MediaType.VIDEO -> Pair(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        else MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        Environment.DIRECTORY_MOVIES
                    )
                    MediaType.DOCUMENT -> Pair(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        else MediaStore.Files.getContentUri("external"),
                        Environment.DIRECTORY_DOCUMENTS
                    )
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, item.displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "$baseDir/$cleanName/")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val destUri = context.contentResolver.insert(collection, values)
                    ?: return@runCatching false

                context.contentResolver.openInputStream(item.uri)?.use { input ->
                    context.contentResolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val finalizeValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    context.contentResolver.update(destUri, finalizeValues, null, null)
                }
                true
            }.getOrDefault(false)

            if (success) {
                copiedOriginals.add(item.uri)
            }
        }
        copiedOriginals
    }

    /**
     * Builds a Scoped Storage PendingIntent for API 30+ (Trash or Permanent Delete).
     * For API 26-29, deletes directly and returns null.
     */
    fun createDeletionIntentOrDeleteDirectly(
        uris: List<Uri>,
        useTrash: Boolean
    ): PendingIntent? {
        if (uris.isEmpty()) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (useTrash) {
                MediaStore.createTrashRequest(context.contentResolver, uris, true)
            } else {
                MediaStore.createDeleteRequest(context.contentResolver, uris)
            }
        } else {
            uris.forEach { uri ->
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
            null
        }
    }
}
