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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.vaultclean.storage.data.model.DocumentCategory
import com.vaultclean.storage.data.model.SmartCategory
import com.vaultclean.storage.data.model.VideoCategory
import com.vaultclean.storage.ui.components.FolderPickerDialog
import com.vaultclean.storage.ui.components.formatFileSize
import com.vaultclean.storage.ui.viewmodel.VaultUiState

private fun smartCategoryIcon(cat: SmartCategory): ImageVector = when (cat) {
    SmartCategory.PEOPLE_FACES -> Icons.Rounded.Face
    SmartCategory.DOCUMENTS_TEXT -> Icons.Rounded.Description
    SmartCategory.CARS_VEHICLES -> Icons.Rounded.DirectionsCar
    SmartCategory.BUILDINGS_ARCHITECTURE -> Icons.Rounded.Apartment
    SmartCategory.FOOD_DRINK -> Icons.Rounded.Restaurant
    SmartCategory.NATURE_LANDSCAPE -> Icons.Rounded.Landscape
    SmartCategory.ANIMALS_PETS -> Icons.Rounded.Pets
    SmartCategory.SCREENSHOTS -> Icons.Rounded.Screenshot
    SmartCategory.OTHER -> Icons.Rounded.Category
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiOrganizerScreen(
    state: VaultUiState,
    onSelectAiFolder: (String?) -> Unit,
    onRunAiScan: () -> Unit,
    onOpenPhotoCategory: (SmartCategory) -> Unit,
    onOpenVideoCategory: (VideoCategory) -> Unit,
    onOpenDocumentCategory: (DocumentCategory) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showFolderPicker by remember { mutableStateOf(false) }

    val aiState = state.aiScan
    val folderName = state.photoFolders.find { it.bucketId == aiState.selectedFolderId }?.name ?: "All Photos"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Smart Organizer", fontWeight = FontWeight.Bold)
                        Text(
                            "100% On-Device ML Kit Classification",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("AI Photos") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Smart Videos") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Documents") })
            }

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Folder Selector + Scan Trigger Card
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Scan Scope", style = MaterialTheme.typography.titleMedium)
                                    AssistChip(
                                        onClick = { showFolderPicker = true },
                                        label = { Text(folderName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) }
                                    )
                                }

                                if (aiState.isScanning) {
                                    val progress = if (aiState.total > 0) aiState.processed.toFloat() / aiState.total else 0f
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                    )
                                    Text(
                                        text = "Analyzing ${aiState.processed} / ${aiState.total}: ${aiState.currentFileName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Button(
                                        onClick = onRunAiScan,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (aiState.hasScannedPhotos) "Re-Scan "$folderName" with AI"
                                            else "Analyze "$folderName" with On-Device AI"
                                        )
                                    }
                                }
                            }
                        }

                        if (aiState.photoCategories.isEmpty() && !aiState.isScanning) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Group Photos Automatically",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Pick any folder or All Photos above and tap Analyze. VaultClean detects People & Faces, Documents, Cars, Buildings, Food, Nature, Pets, and Screenshots locally on your phone.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                val entries = aiState.photoCategories.entries.toList()
                                items(entries, key = { it.key.name }) { (category, items) ->
                                    val accent = Color(category.colorHex)
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenPhotoCategory(category) }
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                                    .background(accent.copy(alpha = 0.16f))
                                            ) {
                                                items.firstOrNull()?.let { cover ->
                                                    AsyncImage(
                                                        model = cover.uri,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = accent,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = smartCategoryIcon(category),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.padding(6.dp).size(18.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = category.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${items.size} photos • ${formatFileSize(items.sumOf { it.sizeBytes })}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val entries = aiState.videoCategories.entries.toList()
                        if (entries.isEmpty()) {
                            item {
                                Text(
                                    "No videos found on device.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(entries, key = { it.key.name }) { (cat, items) ->
                                SmartGroupRowCard(
                                    title = cat.title,
                                    countLabel = "${items.size} videos",
                                    sizeLabel = formatFileSize(items.sumOf { it.sizeBytes }),
                                    icon = Icons.Rounded.Videocam,
                                    accent = Color(cat.colorHex),
                                    onClick = { onOpenVideoCategory(cat) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val entries = aiState.documentCategories.entries.toList()
                        if (entries.isEmpty()) {
                            item {
                                Text(
                                    "No documents found. Enable All Files Access in Settings if your device restricts document indexing.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(entries, key = { it.key.name }) { (cat, items) ->
                                SmartGroupRowCard(
                                    title = cat.title,
                                    countLabel = "${items.size} files",
                                    sizeLabel = formatFileSize(items.sumOf { it.sizeBytes }),
                                    icon = Icons.Rounded.Description,
                                    accent = Color(cat.colorHex),
                                    onClick = { onOpenDocumentCategory(cat) }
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
            title = "Select Folder for AI Analysis",
            folders = state.photoFolders,
            selectedFolderId = aiState.selectedFolderId,
            onSelect = onSelectAiFolder,
            onDismiss = { showFolderPicker = false }
        )
    }
}

@Composable
private fun SmartGroupRowCard(
    title: String,
    countLabel: String,
    sizeLabel: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    countLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = sizeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
