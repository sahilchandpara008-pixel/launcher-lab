package com.reelhome.app.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CineColorScheme = darkColorScheme(
    primary = CineAccent,
    onPrimary = CineBackground,
    primaryContainer = Color(0xFF46232E),
    onPrimaryContainer = CineTextPrimary,
    secondary = CineAccentSecondary,
    onSecondary = CineBackground,
    secondaryContainer = Color(0xFF392632),
    onSecondaryContainer = CineTextPrimary,
    surfaceContainer = CineSurface,
    surfaceContainerHigh = CineCard,
    surfaceContainerHighest = CineCard,
    surfaceTint = CineAccent,
    background = CineBackground,
    onBackground = CineTextPrimary,
    surface = CineSurface,
    onSurface = CineTextPrimary,
    surfaceVariant = CineCard,
    onSurfaceVariant = CineTextSecondary,
    outline = CineTextSecondary,
    outlineVariant = CineOutline
)

private val CineShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun ReelHomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CineColorScheme,
        typography = CineTypography,
        shapes = CineShapes,
        content = content
    )
}
