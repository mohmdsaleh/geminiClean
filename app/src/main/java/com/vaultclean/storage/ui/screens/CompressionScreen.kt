package com.vaultclean.storage.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vaultclean.storage.data.model.AppSettings
import com.vaultclean.storage.data.model.CompressionConfig
import com.vaultclean.storage.data.model.ImageCompressFormat
import com.vaultclean.storage.data.model.MediaItem
import com.vaultclean.storage.ui.components.formatFileSize
import com.vaultclean.storage.ui.viewmodel.VaultUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompressionScreen(
    state: VaultUiState,
    settings: AppSettings,
    onBack: () -> Unit,
    onQueueItems: (List<MediaItem>) -> Unit,
    onRemoveFromQueue: (Long) -> Unit,
    onStartCompression: (CompressionConfig) -> Unit
) {
    val compState = state.compression
    var imageQuality by remember(settings.defaultImageQuality) { mutableIntStateOf(settings.defaultImageQuality) }
    var imageMaxDim by remember(settings.defaultImageMaxDimension) { mutableIntStateOf(settings.defaultImageMaxDimension) }
    var imageFormat by remember(settings.defaultImageFormat) { mutableStateOf(settings.defaultImageFormat) }
    var videoHeight by remember(settings.defaultVideoTargetHeight) { mutableIntStateOf(settings.defaultVideoTargetHeight) }
    var replaceOriginal by remember(settings.replaceOriginalOnCompress) { mutableStateOf(settings.replaceOriginalOnCompress) }

    val queueTotalBytes = compState.queue.sumOf { it.sizeBytes }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                title = {
                    Column {
                        Text("Media Compressor", fontWeight = FontWeight.Bold)
                        Text(
                            "${compState.queue.size} queued • ${formatFileSize(queueTotalBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quick Presets to Populate Queue
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Quick Fill Queue", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val largePhotos = state.photos.filter { it.sizeBytes >= 2L * 1024L * 1024L }.take(30)
                                    onQueueItems(largePhotos)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photos >2 MB")
                            }
                            OutlinedButton(
                                onClick = {
                                    val largeVideos = state.videos.filter { it.sizeBytes >= 20L * 1024L * 1024L }.take(15)
                                    onQueueItems(largeVideos)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Videos >20 MB")
                            }
                        }
                    }
                }
            }

            // Photo Compression Controls
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Photo Settings", style = MaterialTheme.typography.titleMedium)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageCompressFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = imageFormat == fmt,
                                    onClick = { imageFormat = fmt },
                                    label = { Text(fmt.name) }
                                )
                            }
                        }

                        Text("Quality: $imageQuality%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = imageQuality.toFloat(),
                            onValueChange = { imageQuality = it.toInt() },
                            valueRange = 25f..95f
                        )

                        Text("Max Resolution", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "Original", 2160 to "4K", 1440 to "1440p", 1080 to "1080p", 720 to "720p").forEach { (dim, label) ->
                                FilterChip(
                                    selected = imageMaxDim == dim,
                                    onClick = { imageMaxDim = dim },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Video Compression Controls
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Video Settings (H.264 / AAC)", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1080 to "1080p HD", 720 to "720p Balanced", 480 to "480p Compact").forEach { (h, label) ->
                                FilterChip(
                                    selected = videoHeight == h,
                                    onClick = { videoHeight = h },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Replace original files", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Prompt to trash originals after compressed files are saved",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = replaceOriginal, onCheckedChange = { replaceOriginal = it })
                        }
                    }
                }
            }

            // Progress or Summary Banner
            if (compState.isCompressing) {
                item {
                    val progress = if (compState.total > 0) compState.processed.toFloat() / compState.total else 0f
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Compressing ${compState.processed} / ${compState.total}...",
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                compState.currentFileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            compState.lastSummary?.let { summary ->
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20).copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Saved ${formatFileSize(summary.savedBytes)} (${summary.savedPercent}%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF2E7D32)
                                )
                                Text(
                                    "${summary.processedCount} compressed (${formatFileSize(summary.originalTotalBytes)} → ${formatFileSize(summary.compressedTotalBytes)})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Start Compression CTA
            item {
                Button(
                    enabled = compState.queue.isNotEmpty() && !compState.isCompressing,
                    onClick = {
                        onStartCompression(
                            CompressionConfig(
                                imageQuality = imageQuality,
                                imageMaxDimension = imageMaxDim,
                                imageFormat = imageFormat,
                                videoTargetHeight = videoHeight,
                                replaceOriginal = replaceOriginal
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Compress, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compress ${compState.queue.size} Item(s)")
                }
            }

            // Queued Items List
            if (compState.queue.isNotEmpty()) {
                item {
                    Text("Queued Media", style = MaterialTheme.typography.titleMedium)
                }
                items(compState.queue, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.uri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                Text(
                                    "${item.mediaType.label} • ${formatFileSize(item.sizeBytes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveFromQueue(item.id) }) {
                                Icon(Icons.Rounded.Close, "Remove")
                            }
                        }
                    }
                }
            }
        }
    }
}
