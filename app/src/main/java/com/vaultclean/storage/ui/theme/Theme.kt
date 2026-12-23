package com.vaultclean.storage.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.vaultclean.storage.data.model.AccentTheme
import com.vaultclean.storage.data.model.ThemeMode

private fun accentPalette(accent: AccentTheme): Triple<Color, Color, Color> = when (accent) {
    AccentTheme.INDIGO -> Triple(Color(0xFF3F51B5), Color(0xFF5C6BC0), Color(0xFF00BFA5))
    AccentTheme.EMERALD -> Triple(Color(0xFF00897B), Color(0xFF26A69A), Color(0xFFFF7043))
    AccentTheme.CORAL -> Triple(Color(0xFFD84315), Color(0xFFFF7043), Color(0xFF00897B))
    AccentTheme.OCEAN -> Triple(Color(0xFF0277BD), Color(0xFF29B6F6), Color(0xFF26A69A))
    AccentTheme.VIOLET -> Triple(Color(0xFF6A1B9A), Color(0xFFAB47BC), Color(0xFF00ACC1))
}

@Composable
fun VaultCleanTheme(
    themeMode: ThemeMode,
    accentTheme: AccentTheme,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == ThemeMode.AMOLED
    val (primary, darkPrimary, secondary) = accentPalette(accentTheme)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.28f),
            onPrimaryContainer = Color(0xFFE8EAF6),
            secondary = secondary,
            onSecondary = Color.Black,
            background = if (isAmoled) Color.Black else Color(0xFF0E1117),
            surface = if (isAmoled) Color(0xFF08090C) else Color(0xFF151A23),
            surfaceVariant = if (isAmoled) Color(0xFF14171F) else Color(0xFF1F2633),
            onBackground = Color(0xFFF2F5FA),
            onSurface = Color(0xFFF2F5FA),
            onSurfaceVariant = Color(0xFF9BA6B8),
            error = Color(0xFFFF5252),
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.13f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            background = Color(0xFFF6F8FC),
            surface = Color.White,
            surfaceVariant = Color(0xFFECEFF6),
            onBackground = Color(0xFF111827),
            onSurface = Color(0xFF111827),
            onSurfaceVariant = Color(0xFF5B6475),
            error = Color(0xFFD32F2F),
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VaultTypography,
        content = content
    )
}
