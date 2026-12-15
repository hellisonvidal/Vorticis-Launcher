package com.vorticis.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VorticisDarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),            // Azul Vorticis
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1D4ED8),   // Azul Royal Vorticis
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFF97316),          // Laranja Vorticis
    onSecondary = Color(0xFF270E02),
    secondaryContainer = Color(0xFF9A3412),
    onSecondaryContainer = Color(0xFFFFEDD5),
    background = Color.Transparent,
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1)
)

@Composable
fun VorticisLauncherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VorticisDarkColorScheme,
        content = content
    )
}
