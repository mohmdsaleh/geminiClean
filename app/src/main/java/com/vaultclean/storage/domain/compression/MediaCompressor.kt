package com.vaultclean.storage.domain.compression

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.exifinterface.media.ExifInterface
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.vaultclean.storage.data.model.CompressionConfig
import com.vaultclean.storage.data.model.CompressionSummary
import com.vaultclean.storage.data.model.ImageCompressFormat
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

class MediaCompressor(private val context: Context) {

    data class BatchCompressionResult(
        val summary: CompressionSummary,
        val originalsToDelete: List<Uri>
    )

    suspend fun compressBatch(
        items: List<MediaItem>,
        config: CompressionConfig,
        onProgress: (index: Int, total: Int, currentName: String) -> Unit
    ): BatchCompressionResult {
        var processed = 0
        var failed = 0
        var origTotal = 0L
        var compTotal = 0L
        val originalsToDelete = mutableListOf<Uri>()

        items.forEachIndexed { index, item ->
            onProgress(index + 1, items.size, item.displayName)
            val newBytes: Long? = when (item.mediaType) {
                MediaType.PHOTO -> compressPhoto(item, config)
                MediaType.VIDEO -> compressVideo(item, config)
                MediaType.DOCUMENT -> null
            }

            if (newBytes != null && newBytes > 0L) {
                processed++
                origTotal += item.sizeBytes
                compTotal += newBytes
                if (config.replaceOriginal) {
                    originalsToDelete.add(item.uri)
                }
            } else {
                failed++
            }
        }

        return BatchCompressionResult(
            summary = CompressionSummary(
                processedCount = processed,
                failedCount = failed,
                originalTotalBytes = origTotal,
                compressedTotalBytes = compTotal
            ),
            originalsToDelete = originalsToDelete
        )
    }

    private suspend fun compressPhoto(item: MediaItem, config: CompressionConfig): Long? =
        withContext(Dispatchers.IO) {
            runCatching {
                // 1. Read bounds
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                // 2. Calculate sample size for memory efficiency
                val maxDim = config.imageMaxDimension
                var sampleSize = 1
                if (maxDim > 0) {
                    val largest = max(bounds.outWidth, bounds.outHeight)
                    while (largest / (sampleSize * 2) >= maxDim) {
                        sampleSize *= 2
                    }
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                var bitmap = context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching null

                // 3. Preserve EXIF rotation
                val rotationDegrees = context.contentResolver.openInputStream(item.uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f

                if (rotationDegrees != 0f) {
                    val matrix = Matrix().apply { postRotate(rotationDegrees) }
                    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    if (rotated != bitmap) bitmap.recycle()
                    bitmap = rotated
                }

                // 4. Exact downscale if still larger than maxDim
                if (maxDim > 0 && max(bitmap.width, bitmap.height) > maxDim) {
                    val scale = maxDim.toFloat() / max(bitmap.width, bitmap.height).toFloat()
                    val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                    if (scaled != bitmap) bitmap.recycle()
                    bitmap = scaled
                }

                // 5. Compress to memory buffer
                val compressFormat = when (config.imageFormat) {
                    ImageCompressFormat.JPEG -> Bitmap.CompressFormat.JPEG
                    ImageCompressFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                }

                val baos = ByteArrayOutputStream()
                bitmap.compress(compressFormat, config.imageQuality.coerceIn(25, 95), baos)
                bitmap.recycle()
                val compressedBytes = baos.toByteArray()

                // 6. Save to MediaStore
                val baseName = item.displayName.substringBeforeLast('.')
                val outName = "${baseName}_compressed.${config.imageFormat.extension}"
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, outName)
                    put(MediaStore.Images.Media.MIME_TYPE, config.imageFormat.mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val relPath = if (config.replaceOriginal && item.relativePath.isNotBlank()) {
                            item.relativePath
                        } else {
                            "${Environment.DIRECTORY_PICTURES}/${config.outputFolderName}/"
                        }
                        put(MediaStore.Images.Media.RELATIVE_PATH, relPath)
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val destUri = context.contentResolver.insert(collection, values) ?: return@runCatching null
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(compressedBytes)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    context.contentResolver.update(destUri, done, null, null)
                }

                compressedBytes.size.toLong()
            }.getOrNull()
        }

    @OptIn(UnstableApi::class)
    private suspend fun compressVideo(item: MediaItem, config: CompressionConfig): Long? {
        val tempOut = File(context.cacheDir, "vc_vid_${System.currentTimeMillis()}.mp4")
        val targetHeight = config.videoTargetHeight.coerceIn(360, 1080)

        val transcodeSucceeded = withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(true)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) cont.resume(false)
                        }
                    })
                    .build()

                val videoEffects = listOf(Presentation.createForHeight(targetHeight))
                val editedItem = EditedMediaItem.Builder(Media3Item.fromUri(item.uri))
                    .setEffects(Effects(emptyList(), videoEffects))
                    .build()

                cont.invokeOnCancellation {
                    transformer.cancel()
                }

                runCatching {
                    transformer.start(editedItem, tempOut.absolutePath)
                }.onFailure {
                    if (cont.isActive) cont.resume(false)
                }
            }
        }

        if (!transcodeSucceeded || !tempOut.exists() || tempOut.length() <= 0L) {
            tempOut.delete()
            return null
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val baseName = item.displayName.substringBeforeLast('.')
                val outName = "${baseName}_${targetHeight}p.mp4"
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }

                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, outName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val relPath = if (config.replaceOriginal && item.relativePath.isNotBlank()) {
                            item.relativePath
                        } else {
                            "${Environment.DIRECTORY_MOVIES}/${config.outputFolderName}/"
                        }
                        put(MediaStore.Video.Media.RELATIVE_PATH, relPath)
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }

                val destUri = context.contentResolver.insert(collection, values)
                    ?: return@runCatching null

                tempOut.inputStream().use { input ->
                    context.contentResolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                    context.contentResolver.update(destUri, done, null, null)
                }

                val finalSize = tempOut.length()
                tempOut.delete()
                finalSize
            }.onFailure {
                tempOut.delete()
            }.getOrNull()
        }
    }
}
