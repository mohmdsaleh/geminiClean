package com.vaultclean.storage.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vaultclean.storage.data.model.FolderInfo
import com.vaultclean.storage.data.model.MediaType
import com.vaultclean.storage.ui.components.StorageRingChart
import com.vaultclean.storage.ui.components.formatFileSize
import com.vaultclean.storage.ui.viewmodel.VaultUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: VaultUiState,
    onRefresh: () -> Unit,
    onOpenSwipe: () -> Unit,
    onOpenAiSort: () -> Unit,
    onOpenQuickTapClean: () -> Unit,
    onOpenCompression: () -> Unit,
    onOpenMediaType: (MediaType) -> Unit,
    onOpenFolder: (FolderInfo) -> Unit
) {
    val overview = state.storageOverview

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("VaultClean", fontWeight = FontWeight.Bold)
                        Text(
                            "Smart Storage Manager",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh storage")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.isLoading) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)))
                }
            }

            // Storage Overview Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StorageRingChart(
                            usedFraction = overview.usedFraction,
                            usedLabel = formatFileSize(overview.usedBytes),
                            freeLabel = formatFileSize(overview.freeBytes)
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Device Storage",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${formatFileSize(overview.usedBytes)} of ${formatFileSize(overview.totalBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StorageStatRow("Photos", overview.photosCount, overview.photosBytes, Color(0xFF5C6BC0))
                            StorageStatRow("Videos", overview.videosCount, overview.videosBytes, Color(0xFFEF5350))
                            StorageStatRow("Docs", overview.documentsCount, overview.documentsBytes, Color(0xFF26A69A))
                        }
                    }
                }
            }

            // Quick Actions Grid (2x2)
            item {
                Text("Smart Tools", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionCard(
                            title = "Swipe Triage",
                            subtitle = "Swipe right/left to clean",
                            icon = Icons.Rounded.Swipe,
                            accent = Color(0xFF5C6BC0),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSwipe
                        )
                        QuickActionCard(
                            title = "AI Smart Sort",
                            subtitle = "Faces, cars, docs, food",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = Color(0xFFAB47BC),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenAiSort
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionCard(
                            title = "Quick-Tap Delete",
                            subtitle = "Rapid grid cleanup",
                            icon = Icons.Rounded.TouchApp,
                            accent = Color(0xFFEF5350),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenQuickTapClean
                        )
                        QuickActionCard(
                            title = "Compress Media",
                            subtitle = "Shrink photos & videos",
                            icon = Icons.Rounded.Compress,
                            accent = Color(0xFF00897B),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCompression
                        )
                    }
                }
            }

            // Media Categories Strip
            item {
                Text("Browse by Type", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MediaCategoryPill(
                        title = "Photos",
                        meta = "${overview.photosCount} • ${formatFileSize(overview.photosBytes)}",
                        icon = Icons.Rounded.Image,
                        color = Color(0xFF5C6BC0),
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenMediaType(MediaType.PHOTO) }
                    )
                    MediaCategoryPill(
                        title = "Videos",
                        meta = "${overview.videosCount} • ${formatFileSize(overview.videosBytes)}",
                        icon = Icons.Rounded.Videocam,
                        color = Color(0xFFEF5350),
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenMediaType(MediaType.VIDEO) }
                    )
                    MediaCategoryPill(
                        title = "Docs",
                        meta = "${overview.documentsCount} • ${formatFileSize(overview.documentsBytes)}",
                        icon = Icons.Rounded.Description,
                        color = Color(0xFF26A69A),
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenMediaType(MediaType.DOCUMENT) }
                    )
                }
            }

            // Insights Banner (Screenshots & Large Files)
            if (overview.screenshotsCount > 0 || overview.largeFilesCount > 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Screenshot,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cleanup Opportunities",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${overview.screenshotsCount} screenshots (${formatFileSize(overview.screenshotsBytes)}) • ${overview.largeFilesCount} large files >25 MB (${formatFileSize(overview.largeFilesBytes)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Top Photo Folders
            if (state.photoFolders.isNotEmpty()) {
                item {
                    Text("Top Photo Folders", style = MaterialTheme.typography.titleMedium)
                }
                items(state.photoFolders.take(8), key = { it.bucketId }) { folder ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (folder.coverUri != null) {
                                AsyncImage(
                                    model = folder.coverUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, null)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${folder.itemCount} photos",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = formatFileSize(folder.totalSizeBytes),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageStatRow(label: String, count: Int, bytes: Long, dotColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$label ($count)",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatFileSize(bytes),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MediaCategoryPill(
    title: String,
    meta: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
