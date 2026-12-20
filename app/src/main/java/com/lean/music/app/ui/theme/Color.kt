package com.lean.music.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Calm slate-blue palette used when dynamic colour is unavailable.

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF34618E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E4F8),
    onPrimaryContainer = Color(0xFF001D34),
    secondary = Color(0xFF546179),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E4F8),
    onSecondaryContainer = Color(0xFF111D33),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF1A1C21),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF1A1C21),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF44474E),
    surfaceContainerLow = Color(0xFFF3F3FA),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6CF),
    error = Color(0xFFBA1A1A),
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA9C7EA),
    onPrimary = Color(0xFF003257),
    primaryContainer = Color(0xFF1B4975),
    onPrimaryContainer = Color(0xFFD6E4F8),
    secondary = Color(0xFFBCC7DC),
    onSecondary = Color(0xFF263247),
    secondaryContainer = Color(0xFF3C495E),
    onSecondaryContainer = Color(0xFFD8E4F8),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E7),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E7),
    surfaceVariant = Color(0xFF44474E),
    onSurfaceVariant = Color(0xFFC4C6CF),
    surfaceContainerLow = Color(0xFF1D2025),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF44474E),
    error = Color(0xFFFFB4AB),
)
