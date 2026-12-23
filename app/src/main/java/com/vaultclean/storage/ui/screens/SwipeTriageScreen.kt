package com.vaultclean.storage.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vaultclean.storage.data.model.AppSettings
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.data.model.MediaType
import com.vaultclean.storage.data.model.SwipeDirectionMode
import com.vaultclean.storage.ui.components.FolderPickerDialog
import com.vaultclean.storage.ui.components.MoveToFolderDialog
import com.vaultclean.storage.ui.components.formatDate
import com.vaultclean.storage.ui.components.formatDuration
import com.vaultclean.storage.ui.components.formatFileSize
import com.vaultclean.storage.ui.viewmodel.VaultUiState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeTriageScreen(
    state: VaultUiState,
    settings: AppSettings,
    onChangeScope: (MediaType, String?) -> Unit,
    onSwipeDecision: (markForDelete: Boolean) -> Unit,
    onUndo: () -> Unit,
    onRemoveFromTrashQueue: (Long) -> Unit,
    onConfirmDeleteQueue: (List<MediaItem>) -> Unit,
    onMoveSingleItem: (MediaItem, String, Boolean) -> Unit,
    onCompressSingleItem: (MediaItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var showFolderPicker by remember { mutableStateOf(false) }
    var showTrashReviewSheet by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }

    val rightIsKeep = settings.swipeDirectionMode == SwipeDirectionMode.RIGHT_KEEP_LEFT_DELETE
    val activeFolders = when (state.swipeMediaType) {
        MediaType.PHOTO -> state.photoFolders
        MediaType.VIDEO -> state.videoFolders
        MediaType.DOCUMENT -> state.documentFolders
    }
    val folderLabel = activeFolders.find { it.bucketId == state.swipeScopeFolderId }?.name ?: "All Storage"
    val topItem = state.swipeQueue.firstOrNull()
    val nextItem = state.swipeQueue.getOrNull(1)

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    LaunchedEffect(topItem?.id) {
        offsetX.snapTo(0f)
        offsetY.snapTo(0f)
    }

    fun triggerDecision(markDelete: Boolean) {
        if (topItem == null) return
        if (settings.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val swipeRight = if (rightIsKeep) !markDelete else markDelete
        val targetX = if (swipeRight) 1200f else -1200f
        scope.launch {
            offsetX.animateTo(targetX, animationSpec = tween(220))
            onSwipeDecision(markDelete)
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Swipe Triage", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${state.swipeQueue.size} remaining • Kept ${state.swipeKeptCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        enabled = state.swipeHistory.isNotEmpty(),
                        onClick = onUndo
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, "Undo")
                    }
                    IconButton(onClick = { showTrashReviewSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (state.swipeMarkedDelete.isNotEmpty()) {
                                    Badge { Text("${state.swipeMarkedDelete.size}") }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Delete, "Review delete queue")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Scope Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaType.entries.forEach { type ->
                    FilterChip(
                        selected = state.swipeMediaType == type,
                        onClick = { onChangeScope(type, null) },
                        label = { Text(type.label) }
                    )
                }
                AssistChip(
                    onClick = { showFolderPicker = true },
                    label = { Text(folderLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Direction Hint Banner
            Text(
                text = if (rightIsKeep) "← Swipe Left to Delete   •   Swipe Right to Keep →"
                else "← Swipe Left to Keep   •   Swipe Right to Delete →",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Card Stack
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (topItem == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.DoneAll,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Text("All caught up!", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Kept ${state.swipeKeptCount} • Marked ${state.swipeMarkedDelete.size} (${formatFileSize(state.swipeMarkedDelete.sumOf { it.sizeBytes })})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.swipeMarkedDelete.isNotEmpty()) {
                            Button(
                                onClick = { showTrashReviewSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Rounded.Delete, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Review & Delete ${state.swipeMarkedDelete.size} Items")
                            }
                        }
                    }
                } else {
                    // Background preview of next card
                    if (nextItem != null) {
                        SwipeMediaCard(
                            item = nextItem,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .alpha(0.55f)
                        )
                    }

                    // Active draggable top card
                    val dragFraction = (offsetX.value / 320f).coerceIn(-1f, 1f)
                    val isSwipingRight = dragFraction > 0.08f
                    val isSwipingLeft = dragFraction < -0.08f
                    val showingKeep = (isSwipingRight && rightIsKeep) || (isSwipingLeft && !rightIsKeep)
                    val showingDelete = (isSwipingLeft && rightIsKeep) || (isSwipingRight && !rightIsKeep)
                    val overlayAlpha = abs(dragFraction).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(offsetX.value.roundToInt(), (offsetY.value * 0.25f).roundToInt()) }
                            .rotate(dragFraction * 12f)
                            .pointerInput(topItem.id, rightIsKeep) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val threshold = 240f
                                        when {
                                            offsetX.value > threshold -> triggerDecision(markDelete = !rightIsKeep)
                                            offsetX.value < -threshold -> triggerDecision(markDelete = rightIsKeep)
                                            else -> {
                                                scope.launch {
                                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                    offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            offsetX.animateTo(0f, spring())
                                            offsetY.animateTo(0f, spring())
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            offsetX.snapTo(offsetX.value + dragAmount.x)
                                            offsetY.snapTo(offsetY.value + dragAmount.y)
                                        }
                                    }
                                )
                            }
                    ) {
                        SwipeMediaCard(item = topItem, modifier = Modifier.fillMaxSize())

                        if (showingKeep) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(24.dp)
                                    .alpha(overlayAlpha)
                                    .border(3.dp, Color(0xFF4CAF50), RoundedCornerShape(12.dp))
                                    .background(Color(0x991B5E20), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "KEEP",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }

                        if (showingDelete) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(24.dp)
                                    .alpha(overlayAlpha)
                                    .border(3.dp, Color(0xFFFF5252), RoundedCornerShape(12.dp))
                                    .background(Color(0x99B71C1C), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "DELETE",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    enabled = topItem != null,
                    onClick = { showMoveDialog = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, "Move to folder")
                }

                // Delete button
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(64.dp),
                    onClick = { triggerDecision(markDelete = true) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, "Delete", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }

                // Keep button
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF2E7D32),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(64.dp),
                    onClick = { triggerDecision(markDelete = false) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, "Keep", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }

                FilledTonalIconButton(
                    enabled = topItem != null && topItem.mediaType != MediaType.DOCUMENT,
                    onClick = { topItem?.let(onCompressSingleItem) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Compress, "Compress this item")
                }
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = "Choose Swipe Scope",
            folders = activeFolders,
            selectedFolderId = state.swipeScopeFolderId,
            onSelect = { folderId -> onChangeScope(state.swipeMediaType, folderId) },
            onDismiss = { showFolderPicker = false }
        )
    }

    if (showMoveDialog && topItem != null) {
        MoveToFolderDialog(
            itemCount = 1,
            existingFolders = activeFolders,
            onConfirm = { targetName, removeOriginals ->
                onMoveSingleItem(topItem, targetName, removeOriginals)
                onSwipeDecision(markForDelete = false)
            },
            onDismiss = { showMoveDialog = false }
        )
    }

    if (showTrashReviewSheet) {
        ModalBottomSheet(onDismissRequest = { showTrashReviewSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val totalBytes = state.swipeMarkedDelete.sumOf { it.sizeBytes }
                Text(
                    text = "Marked for Deletion (${state.swipeMarkedDelete.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Reclaimable space: ${formatFileSize(totalBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                if (state.swipeMarkedDelete.isEmpty()) {
                    Text(
                        text = "No items marked yet. Swipe items to delete to queue them here safely.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.swipeMarkedDelete, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        formatFileSize(item.sizeBytes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onRemoveFromTrashQueue(item.id) }) {
                                    Icon(Icons.Rounded.Close, "Keep instead")
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            showTrashReviewSheet = false
                            onConfirmDeleteQueue(state.swipeMarkedDelete)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (settings.useTrashInsteadOfDelete) "Move ${state.swipeMarkedDelete.size} Items to Trash"
                            else "Permanently Delete ${state.swipeMarkedDelete.size} Items"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SwipeMediaCard(
    item: MediaItem,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF10131A))) {
            if (item.mediaType == MediaType.DOCUMENT) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(92.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = item.extension.uppercase().ifBlank { "DOCUMENT" },
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            } else {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom gradient info overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xDD000000))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.mediaType == MediaType.VIDEO) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xCCEF5350)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Videocam, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(formatDuration(item.durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = formatFileSize(item.sizeBytes),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = item.displayName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.bucketName} • ${formatDate(item.dateAddedSec)}",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
