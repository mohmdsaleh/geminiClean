package com.vaultclean.storage.ui.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vaultclean.storage.data.model.AppSettings
import com.vaultclean.storage.data.model.CompressionConfig
import com.vaultclean.storage.data.model.CompressionSummary
import com.vaultclean.storage.data.model.DocumentCategory
import com.vaultclean.storage.data.model.FolderInfo
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.data.model.MediaType
import com.vaultclean.storage.data.model.SmartCategory
import com.vaultclean.storage.data.model.SortOption
import com.vaultclean.storage.data.model.StorageOverview
import com.vaultclean.storage.data.model.VideoCategory
import com.vaultclean.storage.data.preferences.SettingsRepository
import com.vaultclean.storage.data.repository.MediaRepository
import com.vaultclean.storage.domain.ai.SmartCategorizer
import com.vaultclean.storage.domain.compression.MediaCompressor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SwipeHistoryEntry(
    val item: MediaItem,
    val markedForDeletion: Boolean
)

data class AiScanState(
    val isScanning: Boolean = false,
    val processed: Int = 0,
    val total: Int = 0,
    val currentFileName: String = "",
    val selectedFolderId: String? = null,
    val photoCategories: Map<SmartCategory, List<MediaItem>> = emptyMap(),
    val videoCategories: Map<VideoCategory, List<MediaItem>> = emptyMap(),
    val documentCategories: Map<DocumentCategory, List<MediaItem>> = emptyMap(),
    val hasScannedPhotos: Boolean = false
)

data class CompressionUiState(
    val queue: List<MediaItem> = emptyList(),
    val isCompressing: Boolean = false,
    val processed: Int = 0,
    val total: Int = 0,
    val currentFileName: String = "",
    val lastSummary: CompressionSummary? = null
)

data class VaultUiState(
    val isLoading: Boolean = false,
    val storageOverview: StorageOverview = StorageOverview(),
    val photos: List<MediaItem> = emptyList(),
    val videos: List<MediaItem> = emptyList(),
    val documents: List<MediaItem> = emptyList(),
    val photoFolders: List<FolderInfo> = emptyList(),
    val videoFolders: List<FolderInfo> = emptyList(),
    val documentFolders: List<FolderInfo> = emptyList(),

    // Explorer state
    val activeMediaType: MediaType = MediaType.PHOTO,
    val selectedFolderId: String? = null,
    val activeSmartCategoryFilter: SmartCategory? = null,
    val activeVideoCategoryFilter: VideoCategory? = null,
    val activeDocCategoryFilter: DocumentCategory? = null,
    val searchQuery: String = "",
    val quickTapDeleteMode: Boolean = false,
    val multiSelectMode: Boolean = false,
    val markedForDeleteIds: Set<Long> = emptySet(),
    val selectedIds: Set<Long> = emptySet(),

    // Swipe Triage state
    val swipeScopeFolderId: String? = null,
    val swipeMediaType: MediaType = MediaType.PHOTO,
    val swipeQueue: List<MediaItem> = emptyList(),
    val swipeHistory: List<SwipeHistoryEntry> = emptyList(),
    val swipeMarkedDelete: List<MediaItem> = emptyList(),
    val swipeKeptCount: Int = 0,

    // AI & Compression
    val aiScan: AiScanState = AiScanState(),
    val compression: CompressionUiState = CompressionUiState()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaRepository = MediaRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val smartCategorizer = SmartCategorizer(application)
    private val mediaCompressor = MediaCompressor(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private val _pendingDeleteIntent = MutableSharedFlow<PendingIntent>(extraBufferCapacity = 1)
    val pendingDeleteIntent = _pendingDeleteIntent.asSharedFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    fun refreshAllMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val photos = mediaRepository.loadPhotos()
            val videos = mediaRepository.loadVideos()
            val documents = mediaRepository.loadDocuments()
            val overview = mediaRepository.computeStorageOverview(photos, videos, documents)
            val photoFolders = mediaRepository.buildFolderList(photos, MediaType.PHOTO)
            val videoFolders = mediaRepository.buildFolderList(videos, MediaType.VIDEO)
            val docFolders = mediaRepository.buildFolderList(documents, MediaType.DOCUMENT)
            val videoCats = smartCategorizer.categorizeVideos(videos)
            val docCats = smartCategorizer.categorizeDocuments(documents)

            _uiState.update { state ->
                val newSwipeQueue = buildSwipeItems(
                    photos = photos,
                    videos = videos,
                    documents = documents,
                    mediaType = state.swipeMediaType,
                    folderId = state.swipeScopeFolderId,
                    sortOption = settings.value.sortOption
                )
                state.copy(
                    isLoading = false,
                    storageOverview = overview,
                    photos = photos,
                    videos = videos,
                    documents = documents,
                    photoFolders = photoFolders,
                    videoFolders = videoFolders,
                    documentFolders = docFolders,
                    swipeQueue = newSwipeQueue,
                    swipeHistory = emptyList(),
                    swipeMarkedDelete = emptyList(),
                    swipeKeptCount = 0,
                    markedForDeleteIds = emptySet(),
                    selectedIds = emptySet(),
                    aiScan = state.aiScan.copy(
                        videoCategories = videoCats,
                        documentCategories = docCats
                    )
                )
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
        }
    }

    // --- Explorer Controls ---

    fun setExplorerMediaType(type: MediaType) {
        _uiState.update {
            it.copy(
                activeMediaType = type,
                selectedFolderId = null,
                activeSmartCategoryFilter = null,
                activeVideoCategoryFilter = null,
                activeDocCategoryFilter = null,
                selectedIds = emptySet(),
                markedForDeleteIds = emptySet(),
                multiSelectMode = false
            )
        }
    }

    fun setExplorerFolder(folderId: String?) {
        _uiState.update {
            it.copy(
                selectedFolderId = folderId,
                activeSmartCategoryFilter = null,
                activeVideoCategoryFilter = null,
                activeDocCategoryFilter = null,
                selectedIds = emptySet(),
                markedForDeleteIds = emptySet()
            )
        }
    }

    fun openSmartPhotoCategory(category: SmartCategory) {
        _uiState.update {
            it.copy(
                activeMediaType = MediaType.PHOTO,
                selectedFolderId = null,
                activeSmartCategoryFilter = category,
                activeVideoCategoryFilter = null,
                activeDocCategoryFilter = null,
                quickTapDeleteMode = true,
                multiSelectMode = false,
                selectedIds = emptySet(),
                markedForDeleteIds = emptySet()
            )
        }
    }

    fun openSmartVideoCategory(category: VideoCategory) {
        _uiState.update {
            it.copy(
                activeMediaType = MediaType.VIDEO,
                selectedFolderId = null,
                activeSmartCategoryFilter = null,
                activeVideoCategoryFilter = category,
                activeDocCategoryFilter = null,
                quickTapDeleteMode = true,
                multiSelectMode = false,
                selectedIds = emptySet(),
                markedForDeleteIds = emptySet()
            )
        }
    }

    fun openSmartDocumentCategory(category: DocumentCategory) {
        _uiState.update {
            it.copy(
                activeMediaType = MediaType.DOCUMENT,
                selectedFolderId = null,
                activeSmartCategoryFilter = null,
                activeVideoCategoryFilter = null,
                activeDocCategoryFilter = category,
                quickTapDeleteMode = true,
                multiSelectMode = false,
                selectedIds = emptySet(),
                markedForDeleteIds = emptySet()
            )
        }
    }

    fun clearCategoryFilters() {
        _uiState.update {
            it.copy(
                activeSmartCategoryFilter = null,
                activeVideoCategoryFilter = null,
                activeDocCategoryFilter = null
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleQuickTapDeleteMode() {
        _uiState.update { state ->
            val next = !state.quickTapDeleteMode
            state.copy(
                quickTapDeleteMode = next,
                multiSelectMode = if (next) false else state.multiSelectMode,
                selectedIds = if (next) emptySet() else state.selectedIds,
                markedForDeleteIds = if (!next) emptySet() else state.markedForDeleteIds
            )
        }
    }

    fun toggleMultiSelectMode() {
        _uiState.update { state ->
            val next = !state.multiSelectMode
            state.copy(
                multiSelectMode = next,
                quickTapDeleteMode = if (next) false else state.quickTapDeleteMode,
                markedForDeleteIds = if (next) emptySet() else state.markedForDeleteIds,
                selectedIds = if (!next) emptySet() else state.selectedIds
            )
        }
    }

    fun toggleMarkForDelete(itemId: Long) {
        _uiState.update { state ->
            val updated = state.markedForDeleteIds.toMutableSet()
            if (!updated.add(itemId)) updated.remove(itemId)
            state.copy(markedForDeleteIds = updated)
        }
    }

    fun toggleSelection(itemId: Long) {
        _uiState.update { state ->
            val updated = state.selectedIds.toMutableSet()
            if (!updated.add(itemId)) updated.remove(itemId)
            state.copy(
                selectedIds = updated,
                multiSelectMode = updated.isNotEmpty()
            )
        }
    }

    fun selectAllVisible(visibleItems: List<MediaItem>) {
        _uiState.update { state ->
            if (state.quickTapDeleteMode) {
                state.copy(markedForDeleteIds = visibleItems.map { it.id }.toSet())
            } else {
                state.copy(
                    multiSelectMode = true,
                    selectedIds = visibleItems.map { it.id }.toSet()
                )
            }
        }
    }

    fun clearAllMarksAndSelections() {
        _uiState.update {
            it.copy(
                markedForDeleteIds = emptySet(),
                selectedIds = emptySet(),
                multiSelectMode = false
            )
        }
    }

    fun getFilteredExplorerItems(): List<MediaItem> {
        val state = _uiState.value
        val base = when {
            state.activeSmartCategoryFilter != null ->
                state.aiScan.photoCategories[state.activeSmartCategoryFilter].orEmpty()
            state.activeVideoCategoryFilter != null ->
                state.aiScan.videoCategories[state.activeVideoCategoryFilter].orEmpty()
            state.activeDocCategoryFilter != null ->
                state.aiScan.documentCategories[state.activeDocCategoryFilter].orEmpty()
            else -> when (state.activeMediaType) {
                MediaType.PHOTO -> state.photos
                MediaType.VIDEO -> state.videos
                MediaType.DOCUMENT -> state.documents
            }
        }

        val folderFiltered = if (state.selectedFolderId != null) {
            base.filter { it.bucketId == state.selectedFolderId }
        } else base

        val query = state.searchQuery.trim()
        val searched = if (query.isNotEmpty()) {
            folderFiltered.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                    it.bucketName.contains(query, ignoreCase = true)
            }
        } else folderFiltered

        return sortItems(searched, settings.value.sortOption)
    }

    private fun sortItems(items: List<MediaItem>, sort: SortOption): List<MediaItem> = when (sort) {
        SortOption.DATE_DESC -> items.sortedByDescending { it.dateAddedSec }
        SortOption.DATE_ASC -> items.sortedBy { it.dateAddedSec }
        SortOption.SIZE_DESC -> items.sortedByDescending { it.sizeBytes }
        SortOption.SIZE_ASC -> items.sortedBy { it.sizeBytes }
        SortOption.NAME_ASC -> items.sortedBy { it.displayName.lowercase() }
    }

    // --- Swipe Triage ---

    fun setSwipeScope(mediaType: MediaType, folderId: String?) {
        _uiState.update { state ->
            val queue = buildSwipeItems(
                photos = state.photos,
                videos = state.videos,
                documents = state.documents,
                mediaType = mediaType,
                folderId = folderId,
                sortOption = settings.value.sortOption
            )
            state.copy(
                swipeMediaType = mediaType,
                swipeScopeFolderId = folderId,
                swipeQueue = queue,
                swipeHistory = emptyList(),
                swipeMarkedDelete = emptyList(),
                swipeKeptCount = 0
            )
        }
    }

    private fun buildSwipeItems(
        photos: List<MediaItem>,
        videos: List<MediaItem>,
        documents: List<MediaItem>,
        mediaType: MediaType,
        folderId: String?,
        sortOption: SortOption
    ): List<MediaItem> {
        val base = when (mediaType) {
            MediaType.PHOTO -> photos
            MediaType.VIDEO -> videos
            MediaType.DOCUMENT -> documents
        }
        val scoped = if (folderId != null) base.filter { it.bucketId == folderId } else base
        return sortItems(scoped, sortOption)
    }

    fun onSwipeDecision(markForDelete: Boolean) {
        _uiState.update { state ->
            val top = state.swipeQueue.firstOrNull() ?: return@update state
            val remaining = state.swipeQueue.drop(1)
            val newHistory = state.swipeHistory + SwipeHistoryEntry(top, markForDelete)
            val newMarked = if (markForDelete) state.swipeMarkedDelete + top else state.swipeMarkedDelete
            val newKept = if (!markForDelete) state.swipeKeptCount + 1 else state.swipeKeptCount
            state.copy(
                swipeQueue = remaining,
                swipeHistory = newHistory,
                swipeMarkedDelete = newMarked,
                swipeKeptCount = newKept
            )
        }
    }

    fun undoLastSwipe() {
        _uiState.update { state ->
            val last = state.swipeHistory.lastOrNull() ?: return@update state
            state.copy(
                swipeQueue = listOf(last.item) + state.swipeQueue,
                swipeHistory = state.swipeHistory.dropLast(1),
                swipeMarkedDelete = if (last.markedForDeletion) {
                    state.swipeMarkedDelete.filterNot { it.id == last.item.id }
                } else state.swipeMarkedDelete,
                swipeKeptCount = if (!last.markedForDeletion) (state.swipeKeptCount - 1).coerceAtLeast(0) else state.swipeKeptCount
            )
        }
    }

    fun removeFromSwipeTrashQueue(itemId: Long) {
        _uiState.update { state ->
            state.copy(
                swipeMarkedDelete = state.swipeMarkedDelete.filterNot { it.id == itemId }
            )
        }
    }

    // --- Deletion & Move Operations ---

    fun requestDeleteItems(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val uris = items.map { it.uri }
        requestDeleteUris(uris)
    }

    fun requestDeleteUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val pendingIntent = mediaRepository.createDeletionIntentOrDeleteDirectly(
                uris = uris,
                useTrash = settings.value.useTrashInsteadOfDelete
            )
            if (pendingIntent != null) {
                _pendingDeleteIntent.emit(pendingIntent)
            } else {
                _snackbarMessages.emit("Deleted ${uris.size} item(s)")
                refreshAllMedia()
            }
        }
    }

    fun onDeletionResult(succeeded: Boolean) {
        viewModelScope.launch {
            if (succeeded) {
                _snackbarMessages.emit(
                    if (settings.value.useTrashInsteadOfDelete) "Moved items to Trash"
                    else "Permanently deleted items"
                )
                refreshAllMedia()
            } else {
                _snackbarMessages.emit("Deletion cancelled")
            }
        }
    }

    fun moveItemsToFolder(items: List<MediaItem>, targetFolderName: String, removeOriginals: Boolean = true) {
        if (items.isEmpty() || targetFolderName.isBlank()) return
        viewModelScope.launch {
            val copiedOriginals = mediaRepository.copyItemsToFolder(items, targetFolderName)
            if (copiedOriginals.isEmpty()) {
                _snackbarMessages.emit("Could not move items to "$targetFolderName"")
                return@launch
            }
            _snackbarMessages.emit("Copied ${copiedOriginals.size} item(s) to $targetFolderName")
            clearAllMarksAndSelections()
            if (removeOriginals) {
                requestDeleteUris(copiedOriginals)
            } else {
                refreshAllMedia()
            }
        }
    }

    // --- AI Smart Categorization ---

    fun setAiScanFolder(folderId: String?) {
        _uiState.update { it.copy(aiScan = it.aiScan.copy(selectedFolderId = folderId)) }
    }

    fun runAiPhotoScan() {
        val state = _uiState.value
        if (state.aiScan.isScanning) return

        val targets = if (state.aiScan.selectedFolderId != null) {
            state.photos.filter { it.bucketId == state.aiScan.selectedFolderId }
        } else {
            state.photos
        }

        if (targets.isEmpty()) {
            viewModelScope.launch { _snackbarMessages.emit("No photos found in selected scope") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiScan = it.aiScan.copy(
                        isScanning = true,
                        processed = 0,
                        total = targets.size,
                        currentFileName = ""
                    )
                )
            }
            val categories = smartCategorizer.categorizePhotos(targets) { processed, total, name ->
                _uiState.update {
                    it.copy(
                        aiScan = it.aiScan.copy(
                            processed = processed,
                            total = total,
                            currentFileName = name
                        )
                    )
                }
            }
            _uiState.update {
                it.copy(
                    aiScan = it.aiScan.copy(
                        isScanning = false,
                        photoCategories = categories,
                        hasScannedPhotos = true
                    )
                )
            }
            _snackbarMessages.emit("AI organized ${targets.size} photos into ${categories.size} categories")
        }
    }

    fun clearAiCache() {
        smartCategorizer.clearCache()
        _uiState.update {
            it.copy(
                aiScan = it.aiScan.copy(
                    photoCategories = emptyMap(),
                    hasScannedPhotos = false
                )
            )
        }
        viewModelScope.launch { _snackbarMessages.emit("AI classification cache cleared") }
    }

    // --- Batch Compression ---

    fun queueForCompression(items: List<MediaItem>) {
        val compressible = items.filter { it.mediaType == MediaType.PHOTO || it.mediaType == MediaType.VIDEO }
        _uiState.update {
            it.copy(
                compression = it.compression.copy(
                    queue = compressible,
                    lastSummary = null
                )
            )
        }
    }

    fun removeFromCompressionQueue(itemId: Long) {
        _uiState.update {
            it.copy(
                compression = it.compression.copy(
                    queue = it.compression.queue.filterNot { item -> item.id == itemId }
                )
            )
        }
    }

    fun startCompression(config: CompressionConfig) {
        val queue = _uiState.value.compression.queue
        if (queue.isEmpty() || _uiState.value.compression.isCompressing) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    compression = it.compression.copy(
                        isCompressing = true,
                        processed = 0,
                        total = queue.size,
                        currentFileName = "",
                        lastSummary = null
                    )
                )
            }

            val result = mediaCompressor.compressBatch(queue, config) { idx, total, name ->
                _uiState.update {
                    it.copy(
                        compression = it.compression.copy(
                            processed = idx,
                            total = total,
                            currentFileName = name
                        )
                    )
                }
            }

            _uiState.update {
                it.copy(
                    compression = it.compression.copy(
                        isCompressing = false,
                        lastSummary = result.summary
                    )
                )
            }

            if (result.originalsToDelete.isNotEmpty()) {
                requestDeleteUris(result.originalsToDelete)
            } else {
                refreshAllMedia()
            }
        }
    }
}
