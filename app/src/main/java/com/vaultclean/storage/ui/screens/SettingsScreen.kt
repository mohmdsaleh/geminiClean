package com.vaultclean.storage.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vaultclean.storage.data.model.AccentTheme
import com.vaultclean.storage.data.model.AppSettings
import com.vaultclean.storage.data.model.GridLayoutMode
import com.vaultclean.storage.data.model.SwipeDirectionMode
import com.vaultclean.storage.data.model.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAllFilesAccess: () -> Unit,
    onClearAiCache: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Customization", fontWeight = FontWeight.Bold) }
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
            // Appearance
            item {
                SettingsSectionCard(title = "Appearance & Theme") {
                    Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label.substringBefore(" ")) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        AccentTheme.entries.forEach { accent ->
                            val selected = settings.accentTheme == accent
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(accent.seedHex))
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateSettings { it.copy(accentTheme = accent) } }
                            )
                        }
                    }
                }
            }

            // Grid & Display
            item {
                SettingsSectionCard(title = "Gallery & Grid Layout") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GridLayoutMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.gridLayoutMode == mode,
                                onClick = { onUpdateSettings { it.copy(gridLayoutMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text("Default Columns: ${settings.gridColumns}", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.gridColumns.toFloat(),
                        onValueChange = { cols -> onUpdateSettings { it.copy(gridColumns = cols.toInt()) } },
                        valueRange = 2f..5f,
                        steps = 2
                    )
                    SettingsToggleRow(
                        title = "Show file size badges",
                        subtitle = "Display MB/KB size labels on media thumbnails",
                        checked = settings.showFileSizeOverlay,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showFileSizeOverlay = v) } }
                    )
                }
            }

            // Swipe & Safety
            item {
                SettingsSectionCard(title = "Swipe Triage & Deletion Safety") {
                    SettingsToggleRow(
                        title = "Move to Trash instead of permanent delete",
                        subtitle = "Android 11+ safe Trash bin (recoverable for 30 days)",
                        checked = settings.useTrashInsteadOfDelete,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(useTrashInsteadOfDelete = v) } }
                    )
                    SettingsToggleRow(
                        title = "Swap swipe directions",
                        subtitle = settings.swipeDirectionMode.label,
                        checked = settings.swipeDirectionMode == SwipeDirectionMode.LEFT_KEEP_RIGHT_DELETE,
                        onCheckedChange = { swapped ->
                            val mode = if (swapped) SwipeDirectionMode.LEFT_KEEP_RIGHT_DELETE
                            else SwipeDirectionMode.RIGHT_KEEP_LEFT_DELETE
                            onUpdateSettings { it.copy(swipeDirectionMode = mode) }
                        }
                    )
                    SettingsToggleRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration on swipe and quick-tap delete",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedbackEnabled = v) } }
                    )
                }
            }

            // Compression Defaults
            item {
                SettingsSectionCard(title = "Default Compression Quality") {
                    Text("Default Photo Quality: ${settings.defaultImageQuality}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.defaultImageQuality.toFloat(),
                        onValueChange = { q -> onUpdateSettings { it.copy(defaultImageQuality = q.toInt()) } },
                        valueRange = 25f..95f
                    )
                    SettingsToggleRow(
                        title = "Replace originals by default",
                        subtitle = "Ask to remove original files right after compressing",
                        checked = settings.replaceOriginalOnCompress,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(replaceOriginalOnCompress = v) } }
                    )
                }
            }

            // System & AI Maintenance
            item {
                SettingsSectionCard(title = "Permissions & AI Data") {
                    OutlinedButton(
                        onClick = onOpenAllFilesAccess,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Manage All Files Access Permission")
                    }
                    OutlinedButton(
                        onClick = onClearAiCache,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear On-Device AI Classification Cache")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
