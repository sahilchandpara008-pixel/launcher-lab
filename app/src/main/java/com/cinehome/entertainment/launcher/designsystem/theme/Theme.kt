package com.cinehome.entertainment.launcher.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CineColorScheme = darkColorScheme(
    primary = CineAccent,
    onPrimary = Color.White,
    secondary = CineAccentSecondary,
    onSecondary = Color.White,
    background = CineBackground,
    onBackground = CineTextPrimary,
    surface = CineSurface,
    onSurface = CineTextPrimary,
    surfaceVariant = CineCard,
    onSurfaceVariant = CineTextSecondary,
    outline = CineSelectedBorder
)

private val CineShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun CineHomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CineColorScheme,
        typography = CineTypography,
        shapes = CineShapes,
        content = content
    )
}
