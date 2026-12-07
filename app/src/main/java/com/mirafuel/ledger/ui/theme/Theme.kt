package com.mirafuel.ledger.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AutomotiveColorScheme = darkColorScheme(
    primary = Color(0xFF00D4AA),
    onPrimary = Color(0xFF00201A),
    primaryContainer = Color(0xFF005142),
    onPrimaryContainer = Color(0xFF7CF8DB),
    secondary = Color(0xFF4FC3F7),
    onSecondary = Color(0xFF001F2A),
    secondaryContainer = Color(0xFF004C69),
    onSecondaryContainer = Color(0xFFBDE9FF),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFF2B1700),
    background = Color(0xFF0B1014),
    onBackground = Color(0xFFE4EAEE),
    surface = Color(0xFF121A21),
    onSurface = Color(0xFFE4EAEE),
    surfaceVariant = Color(0xFF1C2730),
    onSurfaceVariant = Color(0xFF9FB0BD),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2D0000)
)

@Composable
fun MiraFuelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AutomotiveColorScheme,
        content = content
    )
}
