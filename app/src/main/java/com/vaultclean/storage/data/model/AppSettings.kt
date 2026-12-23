package com.vaultclean.storage.data.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED Black")
}

enum class AccentTheme(val label: String, val seedHex: Long) {
    INDIGO("Royal Indigo", 0xFF3F51B5),
    EMERALD("Mint Emerald", 0xFF00897B),
    CORAL("Sunset Coral", 0xFFE65100),
    OCEAN("Deep Ocean", 0xFF0277BD),
    VIOLET("Electric Violet", 0xFF6A1B9A)
}

enum class GridLayoutMode(val label: String) {
    GRID("Square Grid"),
    STAGGERED("Masonry"),
    LIST("Detailed List")
}

enum class SortOption(val label: String) {
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    SIZE_DESC("Largest First"),
    SIZE_ASC("Smallest First"),
    NAME_ASC("Name (A–Z)")
}

enum class SwipeDirectionMode(val label: String) {
    RIGHT_KEEP_LEFT_DELETE("Swipe Right = Keep, Left = Delete"),
    LEFT_KEEP_RIGHT_DELETE("Swipe Left = Keep, Right = Delete")
}

enum class ImageCompressFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG (Best Compatibility)", "jpg", "image/jpeg"),
    WEBP("WebP (Smaller Size)", "webp", "image/webp")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentTheme: AccentTheme = AccentTheme.INDIGO,
    val gridLayoutMode: GridLayoutMode = GridLayoutMode.GRID,
    val gridColumns: Int = 3,
    val sortOption: SortOption = SortOption.DATE_DESC,
    val swipeDirectionMode: SwipeDirectionMode = SwipeDirectionMode.RIGHT_KEEP_LEFT_DELETE,
    val showFileSizeOverlay: Boolean = true,
    val useTrashInsteadOfDelete: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val defaultImageQuality: Int = 70,
    val defaultImageMaxDimension: Int = 1440,
    val defaultImageFormat: ImageCompressFormat = ImageCompressFormat.JPEG,
    val defaultVideoTargetHeight: Int = 720,
    val replaceOriginalOnCompress: Boolean = false
)

data class CompressionConfig(
    val imageQuality: Int = 70,
    val imageMaxDimension: Int = 1440, // 0 = Original
    val imageFormat: ImageCompressFormat = ImageCompressFormat.JPEG,
    val videoTargetHeight: Int = 720,
    val replaceOriginal: Boolean = false,
    val outputFolderName: String = "VaultClean_Compressed"
)

data class CompressionSummary(
    val processedCount: Int = 0,
    val failedCount: Int = 0,
    val originalTotalBytes: Long = 0L,
    val compressedTotalBytes: Long = 0L
) {
    val savedBytes: Long
        get() = (originalTotalBytes - compressedTotalBytes).coerceAtLeast(0L)

    val savedPercent: Int
        get() = if (originalTotalBytes > 0L) {
            ((savedBytes * 100L) / originalTotalBytes).toInt().coerceIn(0, 99)
        } else 0
}
