package com.fctools.matchdaysiu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1F6F4A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EFDE),
    onPrimaryContainer = Color(0xFF0B2B1B),
    secondary = Color(0xFF4E6B5A),
    onSecondary = Color.White,
    background = Color(0xFFEEF3E8),
    onBackground = Color(0xFF1B2A20),
    surface = Color(0xFFF7FAF2),
    onSurface = Color(0xFF1B2A20),
    surfaceVariant = Color(0xFFE2EBE0),
    onSurfaceVariant = Color(0xFF475A4E),
    outline = Color(0xFFB7C6BA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8ED9A9),
    onPrimary = Color(0xFF083420),
    primaryContainer = Color(0xFF1C4D35),
    onPrimaryContainer = Color(0xFFC4F2D4),
    secondary = Color(0xFFB3CCBD),
    onSecondary = Color(0xFF1F3528),
    background = Color(0xFF0E1712),
    onBackground = Color(0xFFE2EDE5),
    surface = Color(0xFF15221B),
    onSurface = Color(0xFFE2EDE5),
    surfaceVariant = Color(0xFF24362C),
    onSurfaceVariant = Color(0xFFC0D1C5),
    outline = Color(0xFF4C6154),
)

@Composable
fun MatchdaySiuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
