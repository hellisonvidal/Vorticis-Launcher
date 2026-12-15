package com.vorticis.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VorticisDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38E8FF),
    onPrimary = Color(0xFF041322),
    primaryContainer = Color(0xFF0E4A7B),
    onPrimaryContainer = Color(0xFFD7F8FF),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF1A0E36),
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFEDE9FE),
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
