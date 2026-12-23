package com.vaultclean.storage.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vaultclean.storage.data.model.AccentTheme
import com.vaultclean.storage.data.model.AppSettings
import com.vaultclean.storage.data.model.GridLayoutMode
import com.vaultclean.storage.data.model.ImageCompressFormat
import com.vaultclean.storage.data.model.SortOption
import com.vaultclean.storage.data.model.SwipeDirectionMode
import com.vaultclean.storage.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vaultclean_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val GRID_LAYOUT = stringPreferencesKey("grid_layout")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SWIPE_DIRECTION = stringPreferencesKey("swipe_direction")
        val SHOW_SIZE_OVERLAY = booleanPreferencesKey("show_size_overlay")
        val USE_TRASH = booleanPreferencesKey("use_trash")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val IMAGE_QUALITY = intPreferencesKey("image_quality")
        val IMAGE_MAX_DIM = intPreferencesKey("image_max_dim")
        val IMAGE_FORMAT = stringPreferencesKey("image_format")
        val VIDEO_HEIGHT = intPreferencesKey("video_height")
        val REPLACE_ORIGINAL = booleanPreferencesKey("replace_original")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            accentTheme = prefs[Keys.ACCENT_THEME]?.let { runCatching { AccentTheme.valueOf(it) }.getOrNull() }
                ?: AccentTheme.INDIGO,
            gridLayoutMode = prefs[Keys.GRID_LAYOUT]?.let { runCatching { GridLayoutMode.valueOf(it) }.getOrNull() }
                ?: GridLayoutMode.GRID,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 5),
            sortOption = prefs[Keys.SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() }
                ?: SortOption.DATE_DESC,
            swipeDirectionMode = prefs[Keys.SWIPE_DIRECTION]?.let { runCatching { SwipeDirectionMode.valueOf(it) }.getOrNull() }
                ?: SwipeDirectionMode.RIGHT_KEEP_LEFT_DELETE,
            showFileSizeOverlay = prefs[Keys.SHOW_SIZE_OVERLAY] ?: true,
            useTrashInsteadOfDelete = prefs[Keys.USE_TRASH] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            defaultImageQuality = (prefs[Keys.IMAGE_QUALITY] ?: 70).coerceIn(25, 95),
            defaultImageMaxDimension = prefs[Keys.IMAGE_MAX_DIM] ?: 1440,
            defaultImageFormat = prefs[Keys.IMAGE_FORMAT]?.let { runCatching { ImageCompressFormat.valueOf(it) }.getOrNull() }
                ?: ImageCompressFormat.JPEG,
            defaultVideoTargetHeight = prefs[Keys.VIDEO_HEIGHT] ?: 720,
            replaceOriginalOnCompress = prefs[Keys.REPLACE_ORIGINAL] ?: false
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = AppSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                accentTheme = prefs[Keys.ACCENT_THEME]?.let { runCatching { AccentTheme.valueOf(it) }.getOrNull() } ?: AccentTheme.INDIGO,
                gridLayoutMode = prefs[Keys.GRID_LAYOUT]?.let { runCatching { GridLayoutMode.valueOf(it) }.getOrNull() } ?: GridLayoutMode.GRID,
                gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 5),
                sortOption = prefs[Keys.SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() } ?: SortOption.DATE_DESC,
                swipeDirectionMode = prefs[Keys.SWIPE_DIRECTION]?.let { runCatching { SwipeDirectionMode.valueOf(it) }.getOrNull() } ?: SwipeDirectionMode.RIGHT_KEEP_LEFT_DELETE,
                showFileSizeOverlay = prefs[Keys.SHOW_SIZE_OVERLAY] ?: true,
                useTrashInsteadOfDelete = prefs[Keys.USE_TRASH] ?: true,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                defaultImageQuality = (prefs[Keys.IMAGE_QUALITY] ?: 70).coerceIn(25, 95),
                defaultImageMaxDimension = prefs[Keys.IMAGE_MAX_DIM] ?: 1440,
                defaultImageFormat = prefs[Keys.IMAGE_FORMAT]?.let { runCatching { ImageCompressFormat.valueOf(it) }.getOrNull() } ?: ImageCompressFormat.JPEG,
                defaultVideoTargetHeight = prefs[Keys.VIDEO_HEIGHT] ?: 720,
                replaceOriginalOnCompress = prefs[Keys.REPLACE_ORIGINAL] ?: false
            )
            val updated = transform(current)
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.ACCENT_THEME] = updated.accentTheme.name
            prefs[Keys.GRID_LAYOUT] = updated.gridLayoutMode.name
            prefs[Keys.GRID_COLUMNS] = updated.gridColumns.coerceIn(2, 5)
            prefs[Keys.SORT_OPTION] = updated.sortOption.name
            prefs[Keys.SWIPE_DIRECTION] = updated.swipeDirectionMode.name
            prefs[Keys.SHOW_SIZE_OVERLAY] = updated.showFileSizeOverlay
            prefs[Keys.USE_TRASH] = updated.useTrashInsteadOfDelete
            prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedbackEnabled
            prefs[Keys.IMAGE_QUALITY] = updated.defaultImageQuality
            prefs[Keys.IMAGE_MAX_DIM] = updated.defaultImageMaxDimension
            prefs[Keys.IMAGE_FORMAT] = updated.defaultImageFormat.name
            prefs[Keys.VIDEO_HEIGHT] = updated.defaultVideoTargetHeight
            prefs[Keys.REPLACE_ORIGINAL] = updated.replaceOriginalOnCompress
        }
    }
}
