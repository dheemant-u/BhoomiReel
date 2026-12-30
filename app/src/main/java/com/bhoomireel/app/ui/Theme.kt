package com.bhoomireel.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Brand colours. When the final logo arrives, change these and res/values/colors.xml.
val Blueprint = Color(0xFF1D3BC1)
val Marker = Color(0xFFFF7A3D) // survey-marker orange, used only for boundaries and the play mark
val Night = Color(0xFF0B1022)

private val Light = lightColorScheme(
    primary = Blueprint, onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE3FF), onPrimaryContainer = Color(0xFF0A1B66),
    secondary = Color(0xFF46507A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E6F7), onSecondaryContainer = Color(0xFF1B2547),
    tertiary = Color(0xFF9A3A0B), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0D1), onTertiaryContainer = Color(0xFF5A1E00),
    background = Color(0xFFF4F6FB), onBackground = Color(0xFF12182E),
    surface = Color(0xFFF4F6FB), onSurface = Color(0xFF12182E),
    surfaceVariant = Color(0xFFE4E8F3), onSurfaceVariant = Color(0xFF4A5270),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFECEFF8), surfaceContainerHigh = Color(0xFFE7EBF5), surfaceContainerHighest = Color(0xFFE0E5F1),
    outline = Color(0xFF747C99), outlineVariant = Color(0xFFCBD1E2),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB4C1FF), onPrimary = Color(0xFF0A1B66),
    primaryContainer = Color(0xFF2A44B8), onPrimaryContainer = Color(0xFFE4E8FF),
    secondary = Color(0xFFBFC7E8), onSecondary = Color(0xFF1B2547),
    secondaryContainer = Color(0xFF2B3458), onSecondaryContainer = Color(0xFFE2E6F7),
    tertiary = Color(0xFFFFB693), onTertiary = Color(0xFF5A1E00),
    tertiaryContainer = Color(0xFF6B2A08), onTertiaryContainer = Color(0xFFFFE0D1),
    background = Night, onBackground = Color(0xFFE6E9F5),
    surface = Night, onSurface = Color(0xFFE6E9F5),
    surfaceVariant = Color(0xFF262E4C), onSurfaceVariant = Color(0xFFB9C0D8),
    surfaceContainerLowest = Color(0xFF070B19), surfaceContainerLow = Color(0xFF141A33),
    surfaceContainer = Color(0xFF181F3A), surfaceContainerHigh = Color(0xFF1F2744), surfaceContainerHighest = Color(0xFF28304F),
    outline = Color(0xFF8D95B0), outlineVariant = Color(0xFF343C5B),
)

private val base = Typography()
private val Type = Typography(
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

/** Measurements read like a survey sheet. */
val Measure = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 13.sp)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Type,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
        ),
        content = content,
    )
}
