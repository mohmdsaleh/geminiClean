package com.vaultclean.storage.domain.ai

import android.content.Context
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.vaultclean.storage.data.model.DocumentCategory
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.data.model.SmartCategory
import com.vaultclean.storage.data.model.VideoCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class SmartCategorizer(private val context: Context) {

    private val imageLabeler by lazy {
        val options = ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.55f)
            .build()
        ImageLabeling.getClient(options)
    }

    private val faceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .build()
        FaceDetection.getClient(options)
    }

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val categoryCache = mutableMapOf<Long, SmartCategory>()

    fun clearCache() {
        categoryCache.clear()
    }

    suspend fun categorizePhotos(
        photos: List<MediaItem>,
        onProgress: (processed: Int, total: Int, currentName: String) -> Unit
    ): Map<SmartCategory, List<MediaItem>> = withContext(Dispatchers.Default) {
        val grouped = linkedMapOf<SmartCategory, MutableList<MediaItem>>()
        SmartCategory.entries.forEach { grouped[it] = mutableListOf() }

        val total = photos.size
        photos.forEachIndexed { index, item ->
            onProgress(index + 1, total, item.displayName)
            val category = categoryCache[item.id] ?: classifySinglePhoto(item).also {
                categoryCache[item.id] = it
            }
            grouped[category]?.add(item)
        }

        grouped.filterValues { it.isNotEmpty() }
    }

    private suspend fun classifySinglePhoto(item: MediaItem): SmartCategory {
        // Fast path: screenshots
        if (item.isScreenshot) {
            return SmartCategory.SCREENSHOTS
        }

        val inputImage = runCatching {
            InputImage.fromFilePath(context, item.uri)
        }.getOrNull() ?: return SmartCategory.OTHER

        // 1. Face detection (high priority for People & Faces)
        val faces = runCatching { faceDetector.process(inputImage).await() }.getOrDefault(emptyList())
        if (faces.isNotEmpty()) {
            return SmartCategory.PEOPLE_FACES
        }

        // 2. ML Kit general image labeling
        val labels = runCatching { imageLabeler.process(inputImage).await() }.getOrDefault(emptyList())
        val labelTexts = labels.map { it.text.lowercase() }

        if (labelTexts.any { it in PEOPLE_KEYWORDS }) return SmartCategory.PEOPLE_FACES
        if (labelTexts.any { it in VEHICLE_KEYWORDS }) return SmartCategory.CARS_VEHICLES
        if (labelTexts.any { it in FOOD_KEYWORDS }) return SmartCategory.FOOD_DRINK
        if (labelTexts.any { it in ANIMAL_KEYWORDS }) return SmartCategory.ANIMALS_PETS
        if (labelTexts.any { it in DOCUMENT_KEYWORDS }) return SmartCategory.DOCUMENTS_TEXT
        if (labelTexts.any { it in BUILDING_KEYWORDS }) return SmartCategory.BUILDINGS_ARCHITECTURE
        if (labelTexts.any { it in NATURE_KEYWORDS }) return SmartCategory.NATURE_LANDSCAPE

        // 3. Text recognition fallback for documents, receipts, whiteboards, notes
        val textResult = runCatching { textRecognizer.process(inputImage).await() }.getOrNull()
        val charCount = textResult?.text?.count { it.isLetterOrDigit() } ?: 0
        if (charCount >= 45) {
            return SmartCategory.DOCUMENTS_TEXT
        }

        return SmartCategory.OTHER
    }

    fun categorizeVideos(videos: List<MediaItem>): Map<VideoCategory, List<MediaItem>> {
        val result = linkedMapOf<VideoCategory, MutableList<MediaItem>>()
        VideoCategory.entries.forEach { result[it] = mutableListOf() }

        for (video in videos) {
            val isScreenRec = video.bucketName.contains("screen", ignoreCase = true) ||
                video.displayName.contains("screen", ignoreCase = true) ||
                video.relativePath.contains("screen", ignoreCase = true)
            val cat = when {
                isScreenRec -> VideoCategory.SCREEN_RECORDINGS
                video.sizeBytes >= 50L * 1024L * 1024L -> VideoCategory.LARGE_VIDEOS
                video.width >= 1920 || video.height >= 1920 -> VideoCategory.HD_4K
                video.durationMs in 1L..30_000L -> VideoCategory.SHORT_CLIPS
                else -> VideoCategory.OTHER
            }
            result[cat]?.add(video)
        }
        return result.filterValues { it.isNotEmpty() }
    }

    fun categorizeDocuments(docs: List<MediaItem>): Map<DocumentCategory, List<MediaItem>> {
        val result = linkedMapOf<DocumentCategory, MutableList<MediaItem>>()
        DocumentCategory.entries.forEach { result[it] = mutableListOf() }

        for (doc in docs) {
            val ext = doc.extension
            val mime = doc.mimeType.lowercase()
            val cat = when {
                ext == "pdf" || mime.contains("pdf") -> DocumentCategory.PDF
                ext in setOf("doc", "docx", "odt", "rtf") || mime.contains("word") -> DocumentCategory.WORD
                ext in setOf("xls", "xlsx", "csv", "ods") || mime.contains("sheet") || mime.contains("excel") -> DocumentCategory.SPREADSHEET
                ext in setOf("ppt", "pptx", "odp") || mime.contains("presentation") -> DocumentCategory.PRESENTATION
                ext in setOf("zip", "rar", "7z", "tar", "gz") || mime.contains("zip") || mime.contains("compressed") -> DocumentCategory.ARCHIVE
                ext == "apk" || mime.contains("android.package-archive") -> DocumentCategory.APK
                ext in setOf("txt", "md", "json", "xml", "kt", "java", "py", "html", "css", "js", "log") || mime.startsWith("text/") -> DocumentCategory.TEXT_CODE
                else -> DocumentCategory.OTHER
            }
            result[cat]?.add(doc)
        }
        return result.filterValues { it.isNotEmpty() }
    }

    companion object {
        private val PEOPLE_KEYWORDS = setOf(
            "person", "people", "face", "selfie", "smile", "crowd", "portrait",
            "beard", "eyelash", "hair", "hand", "human", "man", "woman", "child", "baby"
        )
        private val VEHICLE_KEYWORDS = setOf(
            "car", "vehicle", "automobile", "truck", "motorcycle", "bicycle", "bus",
            "train", "airplane", "aircraft", "boat", "ship", "wheel", "tire", "van", "scooter"
        )
        private val FOOD_KEYWORDS = setOf(
            "food", "meal", "dish", "cuisine", "fruit", "vegetable", "dessert", "cake",
            "coffee", "drink", "beverage", "pizza", "burger", "bread", "fast food",
            "snack", "restaurant", "baking", "salad", "meat", "pasta", "breakfast"
        )
        private val BUILDING_KEYWORDS = setOf(
            "building", "architecture", "house", "skyscraper", "tower", "bridge", "city",
            "room", "interior", "furniture", "office", "home", "apartment", "facade",
            "temple", "mosque", "church", "castle", "street", "road", "urban"
        )
        private val DOCUMENT_KEYWORDS = setOf(
            "paper", "document", "text", "book", "receipt", "screenshot", "poster",
            "newspaper", "magazine", "handwriting", "whiteboard", "page", "menu", "invoice", "letter"
        )
        private val NATURE_KEYWORDS = setOf(
            "sky", "cloud", "mountain", "beach", "sea", "ocean", "forest", "tree",
            "flower", "plant", "garden", "lake", "river", "sunset", "sunrise", "landscape",
            "park", "grass", "desert", "waterfall", "nature", "field"
        )
        private val ANIMAL_KEYWORDS = setOf(
            "cat", "dog", "bird", "animal", "pet", "wildlife", "horse", "fish",
            "insect", "butterfly", "mammal", "reptile", "kitten", "puppy"
        )
    }
}
