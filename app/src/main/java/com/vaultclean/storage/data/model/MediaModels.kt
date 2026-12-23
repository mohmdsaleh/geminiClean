package com.vaultclean.storage.data.model

import android.net.Uri

enum class MediaType(val label: String) {
    PHOTO("Photos"),
    VIDEO("Videos"),
    DOCUMENT("Documents")
}

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val mimeType: String,
    val bucketId: String,
    val bucketName: String,
    val relativePath: String,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val mediaType: MediaType
) {
    val isScreenshot: Boolean
        get() = bucketName.contains("screenshot", ignoreCase = true) ||
            relativePath.contains("screenshot", ignoreCase = true) ||
            displayName.startsWith("Screenshot", ignoreCase = true)

    val extension: String
        get() = displayName.substringAfterLast('.', "").lowercase()
}

data class FolderInfo(
    val bucketId: String,
    val name: String,
    val relativePath: String,
    val itemCount: Int,
    val totalSizeBytes: Long,
    val coverUri: Uri?,
    val mediaType: MediaType
)

data class StorageOverview(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val photosBytes: Long = 0L,
    val photosCount: Int = 0,
    val videosBytes: Long = 0L,
    val videosCount: Int = 0,
    val documentsBytes: Long = 0L,
    val documentsCount: Int = 0,
    val screenshotsBytes: Long = 0L,
    val screenshotsCount: Int = 0,
    val largeFilesBytes: Long = 0L,
    val largeFilesCount: Int = 0
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class SmartCategory(
    val title: String,
    val subtitle: String,
    val colorHex: Long
) {
    PEOPLE_FACES("People & Faces", "Portraits, selfies & group shots", 0xFF5C6BC0),
    DOCUMENTS_TEXT("Documents & Text", "Receipts, notes, scans & pages", 0xFF26A69A),
    CARS_VEHICLES("Cars & Vehicles", "Cars, bikes, planes & transit", 0xFFEF5350),
    BUILDINGS_ARCHITECTURE("Buildings & Places", "Architecture, interiors & cities", 0xFF7E57C2),
    FOOD_DRINK("Food & Drink", "Meals, coffee, desserts & dining", 0xFFFF7043),
    NATURE_LANDSCAPE("Nature & Outdoors", "Sky, plants, beaches & mountains", 0xFF66BB6A),
    ANIMALS_PETS("Animals & Pets", "Cats, dogs, wildlife & birds", 0xFFFFA726),
    SCREENSHOTS("Screenshots", "Screen captures & UI grabs", 0xFF42A5F5),
    OTHER("Other Media", "Uncategorized & general items", 0xFF78909C)
}

enum class DocumentCategory(val title: String, val colorHex: Long) {
    PDF("PDF Documents", 0xFFE53935),
    WORD("Word & Docs", 0xFF1E88E5),
    SPREADSHEET("Spreadsheets", 0xFF43A047),
    PRESENTATION("Presentations", 0xFFFB8C00),
    ARCHIVE("Archives (ZIP/RAR)", 0xFF8E24AA),
    APK("Installers (APK)", 0xFF00ACC1),
    TEXT_CODE("Text & Code", 0xFF546E7A),
    OTHER("Other Files", 0xFF757575)
}

enum class VideoCategory(val title: String, val colorHex: Long) {
    LARGE_VIDEOS("Large Videos (>50 MB)", 0xFFE53935),
    HD_4K("Full HD & 4K", 0xFF5E35B1),
    SHORT_CLIPS("Short Clips (<30s)", 0xFF039BE5),
    SCREEN_RECORDINGS("Screen Recordings", 0xFF00897B),
    OTHER("Standard Videos", 0xFF6D4C41)
}
