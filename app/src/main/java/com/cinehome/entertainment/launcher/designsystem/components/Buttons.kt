package com.cinehome.entertainment.launcher.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cinehome.entertainment.launcher.designsystem.theme.CineAccent
import com.cinehome.entertainment.launcher.designsystem.theme.CineAccentSecondary
import com.cinehome.entertainment.launcher.designsystem.theme.CineCard
import com.cinehome.entertainment.launcher.designsystem.theme.CineTextPrimary
import com.cinehome.entertainment.launcher.designsystem.theme.CineTextSecondary

private val ButtonShape = RoundedCornerShape(14.dp)
private val ButtonHeight = 54.dp

/** Coral gradient button: 54dp high, 14dp corners. Callers add the 20dp side margins. */
@Composable
fun CinePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val fill: Brush = if (enabled) {
        Brush.horizontalGradient(listOf(CineAccent, CineAccentSecondary))
    } else {
        SolidColor(CineCard)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .clip(ButtonShape)
            .background(fill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) CineTextPrimary else CineTextSecondary
        )
    }
}

/** Outlined companion button for secondary actions. */
@Composable
fun CineSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .clip(ButtonShape)
            .border(1.dp, CineTextSecondary.copy(alpha = 0.4f), ButtonShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = CineTextPrimary
        )
    }
}
