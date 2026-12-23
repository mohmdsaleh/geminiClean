package com.vaultclean.storage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vaultclean.storage.data.model.AppSettings
import com.vaultclean.storage.data.model.GridLayoutMode
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.data.model.MediaType
import com.vaultclean.storage.data.model.SortOption
import com.vaultclean.storage.ui.components.FolderPickerDialog
import com.vaultclean.storage.ui.components.MediaDetailDialog
import com.vaultclean.storage.ui.components.MoveToFolderDialog
import com.vaultclean.storage.ui.components.formatDate
import com.vaultclean.storage.ui.components.formatDuration
import com.vaultclean.storage.ui.components.formatFileSize
import com.vaultclean.storage.ui.viewmodel.VaultUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaExplorerScreen(
    state: VaultUiState,
    settings: AppSettings,
    filteredItems: List<MediaItem>,
    onSelectMediaType: (MediaType) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onClearCategoryFilter: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleQuickTapDelete: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onToggleMarkDelete: (Long) -> Unit,
    onToggleSelectItem: (Long) -> Unit,
    onSelectAll: (List<MediaItem>) -> Unit,
    onClearMarks: () -> Unit,
    onDeleteItems: (List<MediaItem>) -> Unit,
    onMoveItems: (List<MediaItem>, String, Boolean) -> Unit,
    onCompressItems: (List<MediaItem>) -> Unit,
    onUpdateLayout: (GridLayoutMode) -> Unit,
    onUpdateColumns: (Int) -> Unit,
    onUpdateSort: (SortOption) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showFolderPicker by remember { mutableStateOf(false) }
    var showLayoutSheet by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<MediaItem?>(null) }

    val activeFolders = when (state.activeMediaType) {
        MediaType.PHOTO -> state.photoFolders
        MediaType.VIDEO -> state.videoFolders
        MediaType.DOCUMENT -> state.documentFolders
    }
    val currentFolderName = activeFolders.find { it.bucketId == state.selectedFolderId }?.name ?: "All Storage"
    val activeCategoryBadge = state.activeSmartCategoryFilter?.title
        ?: state.activeVideoCategoryFilter?.title
        ?: state.activeDocCategoryFilter?.title

    val markedItems = remember(filteredItems, state.markedForDeleteIds) {
        filteredItems.filter { it.id in state.markedForDeleteIds }
    }
    val selectedItems = remember(filteredItems, state.selectedIds) {
        filteredItems.filter { it.id in state.selectedIds }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = activeCategoryBadge ?: currentFolderName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredItems.size} items • ${formatFileSize(filteredItems.sumOf { it.sizeBytes })}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Rounded.Search, "Search")
                    }
                    IconButton(onClick = { showLayoutSheet = true }) {
                        Icon(Icons.Rounded.GridView, "Customize layout")
                    }
                    IconButton(onClick = { showSortDialog = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, "Sort")
                    }
                }
            )
        },
        bottomBar = {
            // Quick-Tap Delete Action Bar
            AnimatedVisibility(visible = state.quickTapDeleteMode && markedItems.isNotEmpty()) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${markedItems.size} marked to delete",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Free ${formatFileSize(markedItems.sumOf { it.sizeBytes })}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                        TextButton(onClick = onClearMarks) {
                            Text("Clear", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onDeleteItems(markedItems) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (settings.useTrashInsteadOfDelete) "Trash" else "Delete")
                        }
                    }
                }
            }

            // Multi-Select Action Bar
            AnimatedVisibility(visible = state.multiSelectMode && selectedItems.isNotEmpty()) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedItems.size} selected",
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { onSelectAll(filteredItems) }) {
                                Icon(Icons.Rounded.SelectAll, "Select all")
                            }
                            IconButton(onClick = { showMoveDialog = true }) {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, "Move to folder")
                            }
                            if (state.activeMediaType != MediaType.DOCUMENT) {
                                IconButton(onClick = { onCompressItems(selectedItems) }) {
                                    Icon(Icons.Rounded.Compress, "Compress selected")
                                }
                            }
                            IconButton(onClick = { onDeleteItems(selectedItems) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    "Delete selected",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = onClearMarks) {
                                Icon(Icons.Rounded.Close, "Cancel selection")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Media Type Tabs
            TabRow(selectedTabIndex = state.activeMediaType.ordinal) {
                MediaType.entries.forEach { type ->
                    Tab(
                        selected = state.activeMediaType == type,
                        onClick = { onSelectMediaType(type) },
                        text = { Text(type.label) }
                    )
                }
            }

            // Search bar (collapsible)
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search file or folder name...") },
                    singleLine = true,
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Mode & Scope Control Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { showFolderPicker = true },
                    label = { Text(currentFolderName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) }
                )

                FilterChip(
                    selected = state.quickTapDeleteMode,
                    onClick = onToggleQuickTapDelete,
                    label = { Text("Quick-Tap Delete") },
                    leadingIcon = { Icon(Icons.Rounded.TouchApp, null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.error
                    )
                )

                FilterChip(
                    selected = state.multiSelectMode,
                    onClick = onToggleMultiSelect,
                    label = { Text("Select") }
                )
            }

            // Active AI Category Banner
            if (activeCategoryBadge != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI Filter: $activeCategoryBadge",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearCategoryFilter) {
                            Text("Clear")
                        }
                    }
                }
            }

            // Quick-Tap Mode Tip
            if (state.quickTapDeleteMode) {
                Text(
                    text = "Tap any item to instantly mark or unmark it for deletion.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No ${state.activeMediaType.label.lowercase()} found in this view.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val handleTap: (MediaItem) -> Unit = { item ->
                    when {
                        state.quickTapDeleteMode -> {
                            if (settings.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggleMarkDelete(item.id)
                        }
                        state.multiSelectMode -> onToggleSelectItem(item.id)
                        else -> previewItem = item
                    }
                }
                val handleLongPress: (MediaItem) -> Unit = { item ->
                    if (!state.quickTapDeleteMode) {
                        onToggleSelectItem(item.id)
                    }
                }

                when {
                    state.activeMediaType == MediaType.DOCUMENT || settings.gridLayoutMode == GridLayoutMode.LIST -> {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                MediaListRow(
                                    item = item,
                                    isMarkedDelete = item.id in state.markedForDeleteIds,
                                    isSelected = item.id in state.selectedIds,
                                    onTap = { handleTap(item) },
                                    onLongPress = { handleLongPress(item) }
                                )
                            }
                        }
                    }

                    settings.gridLayoutMode == GridLayoutMode.STAGGERED -> {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(settings.gridColumns.coerceIn(2, 5)),
                            contentPadding = PaddingValues(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalItemSpacing = 6.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                val aspect = if (item.width > 0 && item.height > 0) {
                                    (item.width.toFloat() / item.height.toFloat()).coerceIn(0.65f, 1.5f)
                                } else 1f
                                MediaGridTile(
                                    item = item,
                                    aspectRatio = aspect,
                                    showSizeOverlay = settings.showFileSizeOverlay,
                                    isMarkedDelete = item.id in state.markedForDeleteIds,
                                    isSelected = item.id in state.selectedIds,
                                    onTap = { handleTap(item) },
                                    onLongPress = { handleLongPress(item) }
                                )
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(settings.gridColumns.coerceIn(2, 5)),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                MediaGridTile(
                                    item = item,
                                    aspectRatio = 1f,
                                    showSizeOverlay = settings.showFileSizeOverlay,
                                    isMarkedDelete = item.id in state.markedForDeleteIds,
                                    isSelected = item.id in state.selectedIds,
                                    onTap = { handleTap(item) },
                                    onLongPress = { handleLongPress(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = "Select ${state.activeMediaType.label} Folder",
            folders = activeFolders,
            selectedFolderId = state.selectedFolderId,
            onSelect = onSelectFolder,
            onDismiss = { showFolderPicker = false }
        )
    }

    if (showMoveDialog) {
        MoveToFolderDialog(
            itemCount = selectedItems.size,
            existingFolders = activeFolders,
            onConfirm = { targetName, removeOriginals ->
                onMoveItems(selectedItems, targetName, removeOriginals)
            },
            onDismiss = { showMoveDialog = false }
        )
    }

    previewItem?.let { item ->
        MediaDetailDialog(
            item = item,
            onMove = {
                onToggleSelectItem(item.id)
                showMoveDialog = true
            },
            onCompress = { onCompressItems(listOf(item)) },
            onDelete = { onDeleteItems(listOf(item)) },
            onDismiss = { previewItem = null }
        )
    }

    if (showLayoutSheet) {
        ModalBottomSheet(onDismissRequest = { showLayoutSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Customize View Layout", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GridLayoutMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.gridLayoutMode == mode,
                            onClick = { onUpdateLayout(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                if (settings.gridLayoutMode != GridLayoutMode.LIST) {
                    Text(
                        text = "Grid Columns: ${settings.gridColumns}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Slider(
                        value = settings.gridColumns.toFloat(),
                        onValueChange = { onUpdateColumns(it.toInt()) },
                        valueRange = 2f..5f,
                        steps = 2
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text("Sort By") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SortOption.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (settings.sortOption == option) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    onUpdateSort(option)
                                    showSortDialog = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(option.label, modifier = Modifier.weight(1f))
                            if (settings.sortOption == option) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) { Text("Done") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridTile(
    item: MediaItem,
    aspectRatio: Float,
    showSizeOverlay: Boolean,
    isMarkedDelete: Boolean,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val borderColor = when {
        isMarkedDelete -> MaterialTheme.colorScheme.error
        isSelected -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (isMarkedDelete || isSelected) 3.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (isMarkedDelete) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88D32F2F)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Delete, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        } else if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            )
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
            )
        }

        if (item.mediaType == MediaType.VIDEO) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Videocam, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = formatDuration(item.durationMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (showSizeOverlay) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
            ) {
                Text(
                    text = formatFileSize(item.sizeBytes),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaListRow(
    item: MediaItem,
    isMarkedDelete: Boolean,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val bgColor = when {
        isMarkedDelete -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.mediaType == MediaType.DOCUMENT) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Description, null, tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.bucketName} • ${formatDate(item.dateAddedSec)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatFileSize(item.sizeBytes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (isMarkedDelete) {
                    Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                } else if (isSelected) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
