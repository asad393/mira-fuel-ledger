package com.mirafuel.ledger.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Brand + semantic colours shared by every screen. */
object MiraColors {
    val Teal = Color(0xFF00D4AA)
    val Sky = Color(0xFF4FC3F7)
    val Amber = Color(0xFFFFB74D)
    val Red = Color(0xFFFF6B6B)
    val Violet = Color(0xFFB39DDB)

    val Background = Color(0xFF0B1014)
    val Surface = Color(0xFF121A21)
    val SurfaceHigh = Color(0xFF1A242D)
    val Outline = Color(0xFF2A3A46)

    // Trip categories
    val CarPool = Teal
    val OfficeSelf = Amber
    val Personal = Sky

    // Health states
    val Healthy = Teal
    val Watch = Amber
    val Warning = Red
    val NoData = Color(0xFF7D8E9B)
}

private val AutomotiveColorScheme = darkColorScheme(
    primary = MiraColors.Teal,
    onPrimary = Color(0xFF00201A),
    primaryContainer = Color(0xFF00382E),
    onPrimaryContainer = Color(0xFF7CF8DB),
    secondary = MiraColors.Sky,
    onSecondary = Color(0xFF001F2A),
    secondaryContainer = Color(0xFF0B3446),
    onSecondaryContainer = Color(0xFFBDE9FF),
    tertiary = MiraColors.Amber,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = Color(0xFF3D2A0C),
    onTertiaryContainer = Color(0xFFFFDDB3),
    background = MiraColors.Background,
    onBackground = Color(0xFFE4EAEE),
    surface = MiraColors.Surface,
    onSurface = Color(0xFFE4EAEE),
    surfaceVariant = MiraColors.SurfaceHigh,
    onSurfaceVariant = Color(0xFF9FB0BD),
    surfaceContainer = MiraColors.Surface,
    surfaceContainerHigh = MiraColors.SurfaceHigh,
    surfaceContainerHighest = Color(0xFF22303B),
    outline = MiraColors.Outline,
    outlineVariant = Color(0xFF1F2B34),
    error = MiraColors.Red,
    onError = Color(0xFF2D0000),
    errorContainer = Color(0xFF3B1214),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val base = Typography()

private val MiraTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(letterSpacing = 0.4.sp)
)

/** Number style for big read-outs (tabular-looking, tight). */
val NumberStyle = TextStyle(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)

@Composable
fun MiraFuelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AutomotiveColorScheme,
        typography = MiraTypography,
        content = content
    )
}
